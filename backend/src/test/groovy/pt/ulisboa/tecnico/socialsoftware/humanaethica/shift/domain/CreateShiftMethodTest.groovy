package pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.domain

import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest
import org.springframework.boot.test.context.TestConfiguration
import pt.ulisboa.tecnico.socialsoftware.humanaethica.BeanConfiguration
import pt.ulisboa.tecnico.socialsoftware.humanaethica.SpockTest
import pt.ulisboa.tecnico.socialsoftware.humanaethica.enrollment.domain.Enrollment
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.HEException
import pt.ulisboa.tecnico.socialsoftware.humanaethica.participation.domain.Participation
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.domain.Shift
import pt.ulisboa.tecnico.socialsoftware.humanaethica.activity.domain.Activity
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.dto.ShiftDto
import pt.ulisboa.tecnico.socialsoftware.humanaethica.utils.DateHandler
import spock.lang.Unroll

import java.time.LocalDateTime

@DataJpaTest
class CreateShiftMethodTest extends SpockTest {
    Activity activity = Mock()
    Shift otherShift = Mock()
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
        given: "an activity"
        activity.getStartingDate() >> IN_ONE_DAY
        activity.getEndingDate() >> IN_THREE_DAYS
        activity.getState() >> Activity.State.APPROVED
        activity.getParticipantsNumberLimit() >> 10
        activity.getShifts() >> []

        when:
        def result = new Shift(activity, shiftDto)

        then: "check result"
        result.getActivity() == activity
        result.getLocation() == SHIFT_LOCATION_1
        result.getParticipantsLimit() == 2
        result.getStartTime() == IN_TWO_DAYS
        result.getEndTime() == IN_THREE_DAYS
    }

    def "add enrollment to shift"() {
        given:
        activity.getStartingDate() >> IN_ONE_DAY
        activity.getEndingDate() >> IN_THREE_DAYS
        activity.getState() >> Activity.State.APPROVED
        activity.getParticipantsNumberLimit() >> 10
        activity.getShifts() >> []
        def enrollment = Mock(Enrollment)

        when:
        def result = new Shift(activity, shiftDto)
        result.addEnrollment(enrollment)

        then:
        result.getEnrollments() == [enrollment]
    }

    def "add participation to shift"() {
        given:
        activity.getStartingDate() >> IN_ONE_DAY
        activity.getEndingDate() >> IN_THREE_DAYS
        activity.getState() >> Activity.State.APPROVED
        activity.getParticipantsNumberLimit() >> 10
        activity.getShifts() >> []
        def participation = Mock(Participation)

        when:
        def result = new Shift(activity, shiftDto)
        result.addParticipation(participation)

        then:
        result.getParticipations() == [participation]
    }

    def "set enrollments on shift"() {
        given:
        activity.getStartingDate() >> IN_ONE_DAY
        activity.getEndingDate() >> IN_THREE_DAYS
        activity.getState() >> Activity.State.APPROVED
        activity.getParticipantsNumberLimit() >> 10
        activity.getShifts() >> []
        def firstEnrollment = Mock(Enrollment)
        def replacementEnrollment = Mock(Enrollment)

        when:
        def result = new Shift(activity, shiftDto)
        result.setEnrollments([firstEnrollment])
        result.setEnrollments([replacementEnrollment])

        then:
        result.getEnrollments() == [replacementEnrollment]
    }

    def "create shift violate date precedence invariants : start=#start | end=#end"() {
        given:
        activity.getName() >> ACTIVITY_NAME_2
        
        and: "a shift dto"
        shiftDto = new ShiftDto()
        shiftDto.setLocation(SHIFT_LOCATION_1)
        shiftDto.setParticipantsNumberLimit(1)
        shiftDto.setStartTime(start instanceof LocalDateTime ? DateHandler.toISOString(start) : start as String)
        shiftDto.setEndTime(end instanceof LocalDateTime ? DateHandler.toISOString(end) : end as String)

        when:
        new Shift(activity, shiftDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == errorMessage

        where:
        start       | end         || errorMessage
        IN_TWO_DAYS | NOW         || ErrorMessage.SHIFT_START_AFTER_END
        IN_TWO_DAYS | IN_TWO_DAYS || ErrorMessage.SHIFT_START_AFTER_END
    }

    def "create ShiftDto from Shift domain object"() {
        given: "an activity"
        activity.getStartingDate() >> IN_ONE_DAY
        activity.getEndingDate() >> IN_THREE_DAYS
        activity.getState() >> Activity.State.APPROVED
        and: "a shift domain object"
        activity.getParticipantsNumberLimit() >> 10
        activity.getShifts() >> []
        def shift = new Shift(activity, shiftDto)

        when:
        def resultDto = new ShiftDto(shift)

        then:
        resultDto.getStartTime() == shiftDto.startTime
        resultDto.getEndTime() == shiftDto.endTime
        resultDto.getLocation() == shiftDto.location
        resultDto.getParticipantsNumberLimit() == shiftDto.participantsNumberLimit
    }

    def "create shift with participants limit exceeding activity limit"() {
        given:
        activity.getStartingDate() >> IN_ONE_DAY
        activity.getEndingDate() >> IN_THREE_DAYS
        activity.getState() >> Activity.State.APPROVED
        activity.getParticipantsNumberLimit() >> 1
        activity.getShifts() >> []
        
        when:
        new Shift(activity, shiftDto)
        
        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.SHIFT_EXCEEDS_CAPACITY
    }

    def "create shift with participants limit exceeding activity remaining capacity"() {
        given:
        activity.getStartingDate() >> IN_ONE_DAY
        activity.getEndingDate() >> IN_THREE_DAYS
        activity.getState() >> Activity.State.APPROVED
        activity.getParticipantsNumberLimit() >> 3
        def otherShift = Mock(Shift)
        otherShift.getParticipantsLimit() >> 2
        activity.getShifts() >> [otherShift]
        
        when:
        new Shift(activity, shiftDto)
        
        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.SHIFT_EXCEEDS_CAPACITY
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

    @Unroll
    def "create shift and violate invariants location should be defined and have 20 to 200 characters: location=#location"() {
        given:
        activity.getName() >> ACTIVITY_NAME_1
        and: "a shift dto"
        shiftDto = new ShiftDto()
        shiftDto.setLocation(location)
        shiftDto.setParticipantsNumberLimit(1)
        shiftDto.setStartTime(DateHandler.toISOString(IN_TWO_DAYS))
        shiftDto.setEndTime(DateHandler.toISOString(IN_THREE_DAYS))

        when:
        new Shift(activity, shiftDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.SHIFT_LOCATION_INVALID

        where:
        location << ["a"*201, "a"*19, null, " "*20]
    }

    @Unroll
    def "create shift and violate invariants participantsLimit should be defined: limit=#limit"() {
        given:
        activity.getName() >> ACTIVITY_NAME_1
        and: "a shift dto"
        shiftDto = new ShiftDto()
        shiftDto.setLocation(SHIFT_LOCATION_1)
        shiftDto.setParticipantsNumberLimit(limit)
        shiftDto.setStartTime(DateHandler.toISOString(IN_TWO_DAYS))
        shiftDto.setEndTime(DateHandler.toISOString(IN_THREE_DAYS))

        when:
        new Shift(activity, shiftDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.SHIFT_PARTICIPANTS_LIMIT_SHOULD_BE_DEFINED

        where:
        limit << [null]
    }

    @Unroll
    def "create shift and violate invariants participantsLimit should be greater than zero: limit=#limit"() {
        given:
        activity.getName() >> ACTIVITY_NAME_1
        and: "a shift dto"
        shiftDto = new ShiftDto()
        shiftDto.setLocation(SHIFT_LOCATION_1)
        shiftDto.setParticipantsNumberLimit(limit)
        shiftDto.setStartTime(DateHandler.toISOString(IN_TWO_DAYS))
        shiftDto.setEndTime(DateHandler.toISOString(IN_THREE_DAYS))

        when:
        new Shift(activity, shiftDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.SHIFT_PARTICIPANTS_GREATER_THAN_ZERO

        where:
        limit << [0, -1, -10]
    }

    @Unroll
    def "create shift and violate invariants start and end times should be valid: start=#start | end=#end"() {
        given: "a shift dto with invalid date field"
        shiftDto = new ShiftDto()
        shiftDto.setLocation(SHIFT_LOCATION_1)
        shiftDto.setParticipantsNumberLimit(1)
        shiftDto.setStartTime(start)
        shiftDto.setEndTime(end)

        when:
        new Shift(activity, shiftDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.SHIFT_INVALID_TIME

        where:
        invalidField | start                                      | end
        'start'      | null                                       | DateHandler.toISOString(IN_THREE_DAYS)
        'start'      | 'invalid-start-time'                       | DateHandler.toISOString(IN_THREE_DAYS)
        'end'        | DateHandler.toISOString(IN_TWO_DAYS)       | null
        'end'        | DateHandler.toISOString(IN_TWO_DAYS)       | 'invalid-end-time'
    }

    def "create shift and violate shift times comprised within activity period invariant: start=#start | end=#end"() {
        given:
        activity.getStartingDate() >> IN_TWO_DAYS
        activity.getEndingDate() >> IN_THREE_DAYS
        and:
        shiftDto.setStartTime(start)
        shiftDto.setEndTime(end)
        when:
        new Shift(activity, shiftDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.SHIFT_SHOULD_BE_COMPRISED_WITHIN_ACTIVITY_DATES

        where:
        start                                  | end
        DateHandler.toISOString(ONE_DAY_AGO)    | DateHandler.toISOString(IN_TWO_DAYS)
        DateHandler.toISOString(IN_TWO_DAYS)   | DateHandler.toISOString(IN_FOUR_DAYS)
        DateHandler.toISOString(IN_ONE_DAY)    | DateHandler.toISOString(IN_FOUR_DAYS)
    }

    def "cannot create shift when activity is not approved: state=#state"() {
        given: "an activity that is not approved"
        activity.getState() >> state
        activity.getStartingDate() >> IN_ONE_DAY
        activity.getEndingDate() >> IN_THREE_DAYS
        and: "a shift dto"
        shiftDto = new ShiftDto()
        shiftDto.setStartTime(DateHandler.toISOString(IN_ONE_DAY))
        shiftDto.setEndTime(DateHandler.toISOString(IN_TWO_DAYS))
        shiftDto.setParticipantsNumberLimit(1)
        shiftDto.setLocation(SHIFT_LOCATION_1)

        when:
        new Shift(activity, shiftDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.ACTIVITY_NOT_APPROVED
        
        where:
        state << [Activity.State.REPORTED, Activity.State.SUSPENDED]
    }

    @TestConfiguration
    static class LocalBeanConfiguration extends BeanConfiguration {}
}