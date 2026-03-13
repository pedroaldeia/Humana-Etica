package pt.ulisboa.tecnico.socialsoftware.humanaethica.enrollment.domain;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.activity.domain.Activity;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.enrollment.dto.EnrollmentDto;
import static pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage.ENROLLMENT_AFTER_DEADLINE;
import static pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage.ENROLLMENT_MUST_HAVE_SHIFTS;
import static pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage.ENROLLMENT_REQUIRES_MOTIVATION;
import static pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage.ENROLLMENT_SHIFTS_NOT_IN_ACTIVITY;
import static pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage.ENROLLMENT_SHIFTS_OVERLAP;
import static pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage.ENROLLMENT_VOLUNTEER_IS_ALREADY_ENROLLED;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.HEException;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.participation.domain.Participation;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.domain.Shift;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.user.domain.Volunteer;

@Entity
public class Enrollment {
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE)
    @Column(name = "id", nullable = false)
    private Integer id;
    private String motivation;
    private LocalDateTime enrollmentDateTime;
    @ManyToOne
    private Volunteer volunteer;
    @ManyToMany
    @JoinTable(name = "shift_enrollments")
    private List<Shift> shifts = new ArrayList<>();
    @OneToOne(mappedBy = "enrollment", cascade = CascadeType.ALL, orphanRemoval = true)
    private Participation participation;

    public Enrollment() {}
    
    public Enrollment(Volunteer volunteer, List<Shift> shifts, EnrollmentDto enrollmentDto) {
        setVolunteer(volunteer);
        setMotivation(enrollmentDto.getMotivation());
        setEnrollmentDateTime(LocalDateTime.now());

        if (shifts != null) {
            for (Shift shift : shifts) {
                addShift(shift);
            }
        }

        verifyInvariants();
    }

    public void update(EnrollmentDto enrollmentDto) {  
        setMotivation(enrollmentDto.getMotivation());

        editOrDeleteEnrollmentBeforeDeadline();
        verifyInvariants();
    }

    public void delete(){
        volunteer.removeEnrollment(this);
        for (Shift shift : this.shifts) shift.removeEnrollment(this);

        editOrDeleteEnrollmentBeforeDeadline();
        verifyInvariants();
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getMotivation() {
        return motivation;
    }

    public void setMotivation(String motivation) {
        this.motivation = motivation;
    }

    public LocalDateTime getEnrollmentDateTime() {
        return enrollmentDateTime;
    }

    public void setEnrollmentDateTime(LocalDateTime enrollmentDateTime) {
        this.enrollmentDateTime = enrollmentDateTime;
    }

    
    public List<Shift> getShifts() {
        return shifts;
    }
    
    public void setShifts(List<Shift> shifts) {
        shiftsDoNotOverlap(shifts);
        this.shifts = shifts == null ? new ArrayList<>() : shifts;
    }
    
    public void addShift(Shift shift) {
        shiftDoesNotOverlap(shift);
        this.shifts.add(shift);
        shift.addEnrollment(this);
    }
    
    public Activity getActivity() {
        return getShifts().getFirst().getActivity();
    }

    public Volunteer getVolunteer() {
        return volunteer;
    }
    
    public void setVolunteer(Volunteer volunteer) {
        this.volunteer = volunteer;
        this.volunteer.addEnrollment(this);
    }

    public Participation getParticipation() {
        return this.participation;
    }

    public void removeParticipation() {
        this.participation = null;
    }

    public void setParticipation(Participation participation) {
        this.participation = participation;
    }  

    private void verifyInvariants() {
        motivationIsRequired();
        shiftsInActivity();
        enrollOnce();
        enrollBeforeDeadline();
        shiftsDoNotOverlap(this.shifts);
    }

    private void motivationIsRequired() {
        if (this.motivation == null || this.motivation.trim().length() < 10) {
            throw new HEException(ENROLLMENT_REQUIRES_MOTIVATION);
        }
    }

    private void enrollOnce() {
        for (Shift shift : this.getShifts()){
            if (shift.getEnrollments().stream()
                    .anyMatch(enrollment -> enrollment != this && enrollment.getVolunteer() == this.volunteer)) {
                throw new HEException(ENROLLMENT_VOLUNTEER_IS_ALREADY_ENROLLED);
            }
        }
    }

    private void enrollBeforeDeadline() {
        if (this.enrollmentDateTime.isAfter(this.getActivity().getApplicationDeadline())) {
            throw new HEException(ENROLLMENT_AFTER_DEADLINE);
        }
    }

    private void shiftsInActivity() {
        if (this.shifts.isEmpty()) throw new HEException(ENROLLMENT_MUST_HAVE_SHIFTS);

        Activity firstActivity = shifts.getFirst().getActivity();
        if (this.shifts.stream().anyMatch(shift -> shift.getActivity().getId() != firstActivity.getId())) {
            throw new HEException(ENROLLMENT_SHIFTS_NOT_IN_ACTIVITY);
        }
    }

    private void editOrDeleteEnrollmentBeforeDeadline() {
        if (LocalDateTime.now().isAfter(this.getActivity().getApplicationDeadline())) {
            throw new HEException(ENROLLMENT_AFTER_DEADLINE);
        }
    }

    private void shiftDoesNotOverlap(Shift candidateShift) {
        if (this.shifts.stream().anyMatch(shift -> executionPeriodsOverlap(shift, candidateShift))) {
            throw new HEException(ENROLLMENT_SHIFTS_OVERLAP);
        }
    }

    private void shiftsDoNotOverlap(List<Shift> shifts) {
        if (shifts == null ) return;
        if (shifts.size() <= 1) return;

        List<Shift> sortedShifts = shifts.stream()
                .sorted(Comparator.comparing(Shift::getStartTime))
                .toList();

        for (int i = 0; i < sortedShifts.size() - 1; i++) {
            Shift current = sortedShifts.get(i);
            Shift next = sortedShifts.get(i + 1);
            // If current ends after the next one starts, they overlap
            if (current.getEndTime().isAfter(next.getStartTime())) {
                throw new HEException(ENROLLMENT_SHIFTS_OVERLAP);
            }
        }
    }

    private boolean executionPeriodsOverlap(Shift firstShift, Shift secondShift) {
        return firstShift.getStartTime().isBefore(secondShift.getEndTime())
                && secondShift.getStartTime().isBefore(firstShift.getEndTime());
    }
}
