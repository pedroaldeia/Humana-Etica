package pt.ulisboa.tecnico.socialsoftware.humanaethica.participation.domain;

import java.time.LocalDateTime;
import java.util.List;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.activity.domain.Activity;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.enrollment.domain.Enrollment;
import static pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage.PARTICIPATION_ACCEPTANCE_BEFORE_DEADLINE;
import static pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage.PARTICIPATION_ENROLLMENT_ALREADY_ASSOCIATED;
import static pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage.PARTICIPATION_ENROLLMENT_MUST_INCLUDE_SHIFT;
import static pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage.PARTICIPATION_IS_FULL;
import static pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage.PARTICIPATION_MUST_HAVE_ENROLLMENT;
import static pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage.PARTICIPATION_RATING_BEFORE_END;
import static pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage.PARTICIPATION_RATING_BETWEEN_ONE_AND_FIVE;
import static pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage.PARTICIPATION_REQUIRES_INFORMATION;
import static pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage.PARTICIPATION_REVIEW_LENGTH_INVALID;
import static pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage.PARTICIPATION_VOLUNTEER_IS_ALREADY_PARTICIPATING;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.HEException;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.participation.dto.ParticipationDto;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.domain.Shift;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.user.domain.Volunteer;

@Entity
public class Participation {
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE)
    @Column(name = "id", nullable = false)
    private Integer id;
    private LocalDateTime acceptanceDate;
    private Integer volunteerRating;
    private Integer memberRating;
    private String volunteerReview;
    private String memberReview;

    @ManyToOne
    private Shift shift;
    @OneToOne(optional=false)
    private Enrollment enrollment;

    public Participation() {}
    
    public Participation(Enrollment enrollment, Shift shift, ParticipationDto participationDto) {
        setShift(shift);
        setAcceptanceDate(LocalDateTime.now());
        setMemberRating(participationDto.getMemberRating());
        setMemberReview(participationDto.getMemberReview());
        setVolunteerRating(participationDto.getVolunteerRating());
        setVolunteerReview(participationDto.getVolunteerReview());
        setEnrollment(enrollment);
        
        verifyInvariants();
    }

    public void memberRating(ParticipationDto participationDto){
        setMemberRating(participationDto.getMemberRating());
        setMemberReview(participationDto.getMemberReview());
        verifyInvariants();
    }

    public void volunteerRating(ParticipationDto participationDto){
        setVolunteerRating(participationDto.getVolunteerRating());
        setVolunteerReview(participationDto.getVolunteerReview());
        verifyInvariants();
    }

    public void delete(){
        shift.removeParticipation(this);
        if (this.enrollment != null && this.enrollment.getParticipation() == this) {
            this.enrollment.removeParticipation();
        }
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public LocalDateTime getAcceptanceDate() {
        return acceptanceDate;
    }

    public void setAcceptanceDate(LocalDateTime acceptanceDate) {
        this.acceptanceDate = acceptanceDate;
    }

    public Integer getVolunteerRating() {
        return volunteerRating;
    }

    public void setVolunteerRating(Integer rating) {
        this.volunteerRating = rating;
    }

    public Integer getMemberRating() {
        return memberRating;
    }

    public void setMemberRating(Integer rating) {
        this.memberRating = rating;
    }

    public String getVolunteerReview() {
        return volunteerReview;
    }

    public void setVolunteerReview(String volunteerReview) {
        this.volunteerReview = volunteerReview;
    }

    public String getMemberReview() {
        return memberReview;
    }

    public void setMemberReview(String memberReview) {
        this.memberReview = memberReview;
    }

    public Activity getActivity() {
        return shift.getActivity();
    }

    public Shift getShift() {
        return shift;
    }

    public void setShift(Shift shift) {
        if (shift == null) {
            throw new HEException(PARTICIPATION_REQUIRES_INFORMATION);
        }
        this.shift = shift;
    }

    public Enrollment getEnrollment() {
        return this.enrollment;
    }

    public void setEnrollment(Enrollment enrollment) {
        if (enrollment == null) {
            throw new HEException(PARTICIPATION_MUST_HAVE_ENROLLMENT);
        }
        this.enrollment = enrollment;
    }

    public Volunteer getVolunteer() {
        return this.getEnrollment().getVolunteer();
    }

    private void verifyInvariants() {
        hasEnrollment();
        enrollmentHasParticipationShift();
        enrollmentParticipationIsUnique();
        participateOnce();
        numberOfParticipantsLessOrEqualLimit();
        acceptanceAfterDeadline();
        ratingAfterEnd();
        ratingBetweenOneAndFive();
        reviewSizeIsCorrect();
    }

    private void hasEnrollment() {
        if (this.getEnrollment() == null) throw new HEException(PARTICIPATION_MUST_HAVE_ENROLLMENT);
    }

    private void enrollmentHasParticipationShift() {
        boolean hasShift = this.enrollment.getShifts().stream()
                .anyMatch(enrollmentShift -> enrollmentShift.getId() != null && enrollmentShift.getId().equals(this.shift.getId())
                        || enrollmentShift == this.shift);

        if (!hasShift) {
            throw new HEException(PARTICIPATION_ENROLLMENT_MUST_INCLUDE_SHIFT);
        }
    }

    private void enrollmentParticipationIsUnique() {
        if (this.enrollment.getParticipation() != null && this.enrollment.getParticipation() != this) {
            throw new HEException(PARTICIPATION_ENROLLMENT_ALREADY_ASSOCIATED);
        }
    }

    private void participateOnce() {
        List<Participation> shiftParticipations = getShift().getParticipations();
        if (shiftParticipations == null) {
            return;
        }

        if (shiftParticipations.stream()
                .anyMatch(participation -> participation != this && participation.getVolunteer() == this.getVolunteer())) {
            throw new HEException(PARTICIPATION_VOLUNTEER_IS_ALREADY_PARTICIPATING);
        }
    }

    private void numberOfParticipantsLessOrEqualLimit() {
        if (this.shift.getNumberOfParticipatingVolunteers() > this.shift.getParticipantsLimit()) {
            throw new HEException(PARTICIPATION_IS_FULL);
        }
    }

    private void acceptanceAfterDeadline() {
        if (this.acceptanceDate.isBefore(getActivity().getApplicationDeadline())) {
            throw new HEException(PARTICIPATION_ACCEPTANCE_BEFORE_DEADLINE);
        }
    }

    private void ratingAfterEnd() {
        if ((volunteerRating != null || memberRating != null) && LocalDateTime.now().isBefore(getActivity().getEndingDate())) {
            throw new HEException(PARTICIPATION_RATING_BEFORE_END);
        }
    }


    private void ratingBetweenOneAndFive() {
        if (volunteerRating != null && (volunteerRating < 1 || volunteerRating > 5)) {
            throw new HEException(PARTICIPATION_RATING_BETWEEN_ONE_AND_FIVE, volunteerRating);
        }

        if (memberRating != null && (memberRating < 1 || memberRating > 5)) {
            throw new HEException(PARTICIPATION_RATING_BETWEEN_ONE_AND_FIVE, memberRating);
        }
    }

    private void reviewSizeIsCorrect() {
        if (volunteerReview != null && (volunteerReview.length() < 10 || volunteerReview.length() > 100)) {
            throw new HEException(PARTICIPATION_REVIEW_LENGTH_INVALID, volunteerReview.length());
        }

        if (memberReview != null && (memberReview.length() < 10 || memberReview.length() > 100)) {
            throw new HEException(PARTICIPATION_REVIEW_LENGTH_INVALID, memberReview.length());
        }
    }
}


