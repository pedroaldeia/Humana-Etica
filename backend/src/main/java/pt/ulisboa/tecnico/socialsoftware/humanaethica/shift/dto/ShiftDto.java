package pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.dto;

import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.domain.Shift;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.utils.DateHandler;

public class ShiftDto {
    private Integer id;
    private String startTime;
    private String endTime;
    private String location;
    private Integer participantsNumberLimit;

    public ShiftDto(){
    }

    public ShiftDto(Shift shift){
        setId(shift.getId());
        setStartTime(DateHandler.toISOString(shift.getStartTime()));
        setEndTime(DateHandler.toISOString(shift.getEndTime()));
        setLocation(shift.getLocation());
        setParticipantsNumberLimit(shift.getParticipantsLimit());
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getStartTime() {
        return startTime;
    }

    public void setStartTime(String startTime) {
        this.startTime = startTime;
    }

    public String getEndTime() {
        return endTime;
    }

    public void setEndTime(String endTime) {
        this.endTime = endTime;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public Integer getParticipantsNumberLimit() {
        return participantsNumberLimit;
    }

    public void setParticipantsNumberLimit(Integer participantsNumberLimit) {
        this.participantsNumberLimit = participantsNumberLimit;
    }

    

    @Override
    public String toString() {
        return "ActivityDto{" +
                "id=" + id +
                ", startTime='" + startTime + '\'' +
                ", endTime='" + endTime + '\'' +
                "participantsNumberLimit=" + participantsNumberLimit +
                ", location=" + location +
                '}';
    }
}
