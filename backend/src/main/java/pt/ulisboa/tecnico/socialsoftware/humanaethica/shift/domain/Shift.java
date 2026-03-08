package pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.domain;

import jakarta.persistence.*;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.dto.ShiftDto;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.activity.domain.Activity;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.utils.DateHandler;

import static pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage.*;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.HEException;

import java.time.LocalDateTime;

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

    public void invariantsCheck() {
        startingDateIsRequired();
        endingDateIsRequired();
        locationIsRequired();
        participantsLimitIsRequired();
        locationLengthIsValid();
        startBeforeEnd();
        participantsLimitGreaterThanZero();
    }
}
