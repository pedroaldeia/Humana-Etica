package pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.domain

import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest
import org.springframework.boot.test.context.TestConfiguration
import pt.ulisboa.tecnico.socialsoftware.humanaethica.BeanConfiguration
import pt.ulisboa.tecnico.socialsoftware.humanaethica.SpockTest
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.HEException
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.domain.Shift
import pt.ulisboa.tecnico.socialsoftware.humanaethica.activity.domain.Activity
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.dto.ShiftDto
import pt.ulisboa.tecnico.socialsoftware.humanaethica.utils.DateHandler
import spock.lang.Unroll

import java.time.LocalDateTime

@DataJpaTest
class CreateShiftMethodTest extends SpockTest {
    Activity activity = Mock()
    def shiftDto

    def setup() {
        given: "shift info"
        shiftDto = new ShiftDto()
        shiftDto.location = SHIFT_LOCATION_1
        shiftDto.participantsNumberLimit = 2
        shiftDto.startTime = DateHandler.toISOString(IN_TWO_DAYS)
        shiftDto.endTime = DateHandler.toISOString(IN_THREE_DAYS)
    }

    def "create shift with valid data"() {
        when:
        def result = new Shift(activity, shiftDto)

        then: "check result"
        result.getActivity() == activity
        result.getLocation() == SHIFT_LOCATION_1
        result.getParticipantsLimit() == 2
        result.getStartTime() == IN_TWO_DAYS
        result.getEndTime() == IN_THREE_DAYS
    }

    def "create ShiftDto from Shift domain object"() {
        given: "a shift domain object"
        def shift = new Shift(activity, shiftDto)

        when:
        def resultDto = new ShiftDto(shift)

        then:
        resultDto.getStartTime() == shiftDto.startTime
        resultDto.getEndTime() == shiftDto.endTime
        resultDto.getLocation() == shiftDto.location
        resultDto.getParticipantsNumberLimit() == shiftDto.participantsNumberLimit
    }

    def "test ShiftDto setters and getters"() {
        given:
        def dto = new ShiftDto()

        when:
        dto.setId(99)
        dto.setStartTime(DateHandler.toISOString(IN_ONE_DAY))
        dto.setEndTime(DateHandler.toISOString(IN_TWO_DAYS))
        dto.setLocation("Test Location")
        dto.setParticipantsNumberLimit(5)

        then:
        dto.getId() == 99
        dto.getStartTime() == DateHandler.toISOString(IN_ONE_DAY)
        dto.getEndTime() == DateHandler.toISOString(IN_TWO_DAYS)
        dto.getLocation() == "Test Location"
        dto.getParticipantsNumberLimit() == 5
    }

    def "test ShiftDto toString method"() {
        given:
        def dto = new ShiftDto()
        dto.setId(1)
        dto.setStartTime(DateHandler.toISOString(IN_ONE_DAY))
        dto.setEndTime(DateHandler.toISOString(IN_TWO_DAYS))
        dto.setLocation("Test Location")
        dto.setParticipantsNumberLimit(3)

        when:
        def result = dto.toString()

        then:
        result.contains("ActivityDto{")
        result.contains("id=1")
        result.contains("startTime='" + DateHandler.toISOString(IN_ONE_DAY) + "'")
        result.contains("endTime='" + DateHandler.toISOString(IN_TWO_DAYS) + "'")
        result.contains("participantsNumberLimit=3")
        result.contains("location=Test Location")
    }

    def "test ShiftDto toString with null values"() {
        given:
        def dto = new ShiftDto()

        when:
        def result = dto.toString()

        then:
        result.contains("ActivityDto{")
        result.contains("id=null")
        result.contains("startTime='null'")
        result.contains("endTime='null'")
        result.contains("participantsNumberLimit=null")
        result.contains("location=null")
    }

    @TestConfiguration
    static class LocalBeanConfiguration extends BeanConfiguration {}
}