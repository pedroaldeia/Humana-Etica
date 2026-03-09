package pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.service

import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest
import org.springframework.boot.test.context.TestConfiguration
import pt.ulisboa.tecnico.socialsoftware.humanaethica.BeanConfiguration
import pt.ulisboa.tecnico.socialsoftware.humanaethica.SpockTest
import pt.ulisboa.tecnico.socialsoftware.humanaethica.activity.domain.Activity
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.dto.ShiftDto
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.HEException
import spock.lang.Unroll
import pt.ulisboa.tecnico.socialsoftware.humanaethica.utils.DateHandler

import org.springframework.beans.factory.annotation.Autowired;

@DataJpaTest
class CreateShiftServiceTest extends SpockTest {
    public static final String EXIST = "exist"
    public static final String NO_EXIST = "noExist"
    def activity   
    def shiftDto

    def setup() {
        def institution = institutionService.getDemoInstitution()

        def activityDto = createActivityDto(ACTIVITY_NAME_1,ACTIVITY_REGION_1,3,ACTIVITY_DESCRIPTION_1,
                IN_ONE_DAY, IN_TWO_DAYS,IN_THREE_DAYS,null)

        activity = new Activity(activityDto, institution, new ArrayList<>())
        activityRepository.save(activity)
    }
    
    def 'create shift' () {
        given: 
        shiftDto = new ShiftDto()
        shiftDto.setLocation(SHIFT_LOCATION_1)
        shiftDto.setParticipantsNumberLimit(2)
        shiftDto.setStartTime(DateHandler.toISOString(IN_TWO_DAYS))
        shiftDto.setEndTime(DateHandler.toISOString(IN_THREE_DAYS))

        when:
        def result = shiftService.createShift(activity.id, shiftDto)

        then:
        shiftRepository.findAll().size() == 1
        def storedShift = shiftRepository.findAll().get(0)
        storedShift.activity.id == activity.id
    }

    @Unroll
    def 'invalid arguments: activityId=#activityId'() {
        given: "a shift dto"
        shiftDto = new ShiftDto()
        shiftDto.setLocation(SHIFT_LOCATION_1)
        shiftDto.setParticipantsNumberLimit(2)
        shiftDto.setStartTime(DateHandler.toISOString(IN_TWO_DAYS))
        shiftDto.setEndTime(DateHandler.toISOString(IN_THREE_DAYS))

        when:
        shiftService.createShift(getActivityId(activityId), shiftDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == errorMessage
        and: "no shift is stored in the database"
        shiftRepository.findAll().size() == 0

        where:
        activityId || errorMessage
        null       || ErrorMessage.ACTIVITY_NOT_FOUND
        NO_EXIST   || ErrorMessage.ACTIVITY_NOT_FOUND
  }

    @Unroll
    def 'invalid shiftDto arguments: location=#location | participantsLimit=#participantsLimit | startTime=#startLabel | endTime=#endLabel'() {
        given: "a shift dto with invalid arguments"
        shiftDto = new ShiftDto()
        shiftDto.setLocation(location)
        shiftDto.setParticipantsNumberLimit(participantsLimit)
        if (startTime != null) {
            shiftDto.setStartTime(DateHandler.toISOString(startTime))
        }
        if (endTime != null) {
            shiftDto.setEndTime(DateHandler.toISOString(endTime))
        }

        when:
        shiftService.createShift(activity.id, shiftDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == errorMessage
        and: "no shift is stored in the database"
        shiftRepository.findAll().size() == 0

        where:
        location         | participantsLimit | startTime    | endTime      | startLabel     | endLabel        || errorMessage
        null             | 2                 | IN_TWO_DAYS  | IN_THREE_DAYS| "IN_TWO_DAYS"  | "IN_THREE_DAYS" || ErrorMessage.SHIFT_LOCATION_INVALID
        "   "            | 2                 | IN_TWO_DAYS  | IN_THREE_DAYS| "IN_TWO_DAYS"  | "IN_THREE_DAYS" || ErrorMessage.SHIFT_LOCATION_INVALID
        "short"          | 2                 | IN_TWO_DAYS  | IN_THREE_DAYS| "IN_TWO_DAYS"  | "IN_THREE_DAYS" || ErrorMessage.SHIFT_LOCATION_INVALID
        "a" * 201        | 2                 | IN_TWO_DAYS  | IN_THREE_DAYS| "IN_TWO_DAYS"  | "IN_THREE_DAYS" || ErrorMessage.SHIFT_LOCATION_INVALID
        SHIFT_LOCATION_1 | null              | IN_TWO_DAYS  | IN_THREE_DAYS| "IN_TWO_DAYS"  | "IN_THREE_DAYS" || ErrorMessage.SHIFT_PARTICIPANTS_LIMIT_SHOULD_BE_DEFINED
        SHIFT_LOCATION_1 | 0                 | IN_TWO_DAYS  | IN_THREE_DAYS| "IN_TWO_DAYS"  | "IN_THREE_DAYS" || ErrorMessage.SHIFT_PARTICIPANTS_GREATER_THAN_ZERO
        SHIFT_LOCATION_1 | -1                | IN_TWO_DAYS  | IN_THREE_DAYS| "IN_TWO_DAYS"  | "IN_THREE_DAYS" || ErrorMessage.SHIFT_PARTICIPANTS_GREATER_THAN_ZERO
        SHIFT_LOCATION_1 | 2                 | IN_THREE_DAYS| IN_TWO_DAYS  | "IN_THREE_DAYS"| "IN_TWO_DAYS"   || ErrorMessage.SHIFT_START_AFTER_END
        SHIFT_LOCATION_1 | 2                 | IN_ONE_DAY   | IN_THREE_DAYS| "IN_ONE_DAY"   | "IN_THREE_DAYS" || ErrorMessage.SHIFT_SHOULD_BE_COMPRISED_WITHIN_ACTIVITY_DATES
        SHIFT_LOCATION_1 | 2                 | IN_TWO_DAYS  | IN_FOUR_DAYS | "IN_TWO_DAYS"  | "IN_FOUR_DAYS"  || ErrorMessage.SHIFT_SHOULD_BE_COMPRISED_WITHIN_ACTIVITY_DATES
        SHIFT_LOCATION_1 | 4                 | IN_TWO_DAYS  | IN_THREE_DAYS| "IN_TWO_DAYS"  | "IN_THREE_DAYS" || ErrorMessage.SHIFT_EXCEEDS_CAPACITY
    }

    def getActivityId(activityId) {
        if (activityId == EXIST)
            return activity.id
        else if (activityId == NO_EXIST)
            return 222
        else
            return null
    }

    @TestConfiguration
    static class LocalBeanConfiguration extends BeanConfiguration {}
}