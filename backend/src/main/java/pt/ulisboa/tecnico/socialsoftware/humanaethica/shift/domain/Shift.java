package pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.domain;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.activity.domain.Activity;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.enrollment.domain.Enrollment;
import static pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage.ACTIVITY_NOT_APPROVED;
import static pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage.SHIFT_EXCEEDS_CAPACITY;
import static pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage.SHIFT_INVALID_TIME;
import static pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage.SHIFT_LOCATION_INVALID;
import static pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage.SHIFT_PARTICIPANTS_GREATER_THAN_ZERO;
import static pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage.SHIFT_PARTICIPANTS_LIMIT_SHOULD_BE_DEFINED;
import static pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage.SHIFT_SHOULD_BE_COMPRISED_WITHIN_ACTIVITY_DATES;
import static pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage.SHIFT_START_AFTER_END;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.HEException;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.participation.domain.Participation;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.dto.ShiftDto;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.utils.DateHandler;

@Entity
@Table(name = "shift")
public class Shift {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Integer participantsLimit;
    private String location;

    @ManyToOne
    private Activity activity;

    @ManyToMany(mappedBy = "shifts")
    private List<Enrollment> enrollments = new ArrayList<>();
    
    @OneToMany(mappedBy = "shift")
    private List<Participation> participations = new ArrayList<>();

    public Shift() {
    }

    public Shift(Activity activity, ShiftDto shiftDto) {
        setActivity(activity);
        setStartTime(DateHandler.toLocalDateTime(shiftDto.getStartTime()));
        setEndTime(DateHandler.toLocalDateTime(shiftDto.getEndTime()));
        setParticipantsLimit(shiftDto.getParticipantsNumberLimit());
        setLocation(shiftDto.getLocation());

        invariantsCheck();
    }

    public Integer getId() {
        return id;
    }

    public Integer getParticipantsLimit() {
        return participantsLimit;
    }

    public void setParticipantsLimit(Integer participantsLimit) {
        this.participantsLimit = participantsLimit;
    }

    public Integer getNumberOfParticipatingVolunteers() {
        return this.participations.size();
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public LocalDateTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalDateTime startTime) {
        this.startTime = startTime;
    }

    public LocalDateTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalDateTime endTime) {
        this.endTime = endTime;
    }

    public void setActivity(Activity activity) {
        this.activity = activity;
    }

    public Activity getActivity() {
        return activity;
    }

    public List<Enrollment> getEnrollments() {
        return enrollments;
    }

    public void setEnrollments(List<Enrollment> enrollments) {
        this.enrollments = enrollments;
    }

    public void addEnrollment(Enrollment enrollment) {
        this.enrollments.add(enrollment);
    }

    public void removeEnrollment(Enrollment enrollment) {
        this.enrollments.remove(enrollment);
    }
    
    public List<Participation> getParticipations() {
        return participations;
    }

    public void setParticipations(List<Participation> participations) {
        this.participations = participations;
    }

    public void addParticipation(Participation participation) {
        this.participations.add(participation);
    }

    public void removeParticipation(Participation participation) {
        this.participations.remove(participation);
    }
    
    private void startBeforeEnd() {
        if (!this.getStartTime().isBefore(this.endTime)) {
            throw new HEException(SHIFT_START_AFTER_END);
        }
    }

    public void startingDateIsRequired() {
        if (this.getStartTime() == null){
            throw new HEException(SHIFT_INVALID_TIME, "startingDate");
        }
    }

    public void endingDateIsRequired() {
        if (this.getEndTime() == null){
            throw new HEException(SHIFT_INVALID_TIME, "endingDate");
        }
    }

    public void locationIsRequired() {
        if (this.getLocation() == null || this.getLocation().isBlank()){
            throw new HEException(SHIFT_LOCATION_INVALID, this.getLocation());
        }
    }
    
    public void participantsLimitIsRequired() {
        if (this.getParticipantsLimit() == null){
            throw new HEException(SHIFT_PARTICIPANTS_LIMIT_SHOULD_BE_DEFINED);
        }
    }
    
    public void locationLengthIsValid() {
        if (this.getLocation().trim().length() > 200 || this.getLocation().trim().length() < 20){
            throw new HEException(SHIFT_LOCATION_INVALID, this.getLocation());
        }
    }

    private void participantsLimitGreaterThanZero() {
        if (this.getParticipantsLimit() <= 0) {
            throw new HEException(SHIFT_PARTICIPANTS_GREATER_THAN_ZERO);
        }
    }
    
    private void datesComprisedWithinActivityDates() {
        if (getStartTime().isBefore(getActivity().getStartingDate()) || getEndTime().isAfter(getActivity().getEndingDate())) {
            throw new HEException(SHIFT_SHOULD_BE_COMPRISED_WITHIN_ACTIVITY_DATES);
        }
    }
    
    private void notApproved() {
        if (this.activity.getState() != Activity.State.APPROVED){
            throw new HEException(ACTIVITY_NOT_APPROVED, this.activity.getName());
        }
    }


    private void verifyActivityParticipantsLimit() {
        int activityParticipantsLimit = activity.getParticipantsNumberLimit();
        if ( this.participantsLimit > activityParticipantsLimit) {
            throw new HEException(SHIFT_EXCEEDS_CAPACITY);
        }
        int totalActivityShiftParticipantsLimit = activity.getShifts().stream()
                .mapToInt(Shift::getParticipantsLimit)
                .sum() + this.participantsLimit;
        if (totalActivityShiftParticipantsLimit > activityParticipantsLimit) {
            throw new HEException(SHIFT_EXCEEDS_CAPACITY);
        }
    }
    
    public void invariantsCheck() {
        startingDateIsRequired();
        endingDateIsRequired();
        locationIsRequired();
        participantsLimitIsRequired();
        locationLengthIsValid();
        startBeforeEnd();
        participantsLimitGreaterThanZero();
        datesComprisedWithinActivityDates();
        notApproved();
        verifyActivityParticipantsLimit();
    }
}
