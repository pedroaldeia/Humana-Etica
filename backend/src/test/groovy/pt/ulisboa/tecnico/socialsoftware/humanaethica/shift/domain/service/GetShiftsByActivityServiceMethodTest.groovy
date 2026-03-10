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
class GetShiftsByActivityServiceMethodTest extends SpockTest {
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

    def 'search shift by activity' () {
        given: "a shift dto"
        shiftDto = new ShiftDto()
        shiftDto.setLocation(SHIFT_LOCATION_1)
        shiftDto.setParticipantsNumberLimit(2)
        shiftDto.setStartTime(DateHandler.toISOString(IN_TWO_DAYS))
        shiftDto.setEndTime(DateHandler.toISOString(IN_THREE_DAYS))
        and: "a shift created for an activity"
        def createdShift = shiftService.createShift(activity.id, shiftDto)

        when:
        def result = shiftService.getShiftsByActivity(activity.id)

        then:
        result.size() == 1
        def retrievedShift = result.get(0)
        retrievedShift.id == createdShift.id
        retrievedShift.location == createdShift.location
        retrievedShift.participantsNumberLimit == createdShift.participantsNumberLimit
        retrievedShift.startTime == createdShift.startTime
        retrievedShift.endTime == createdShift.endTime
    }

    def 'invalid arguments: activityId=#activityId'() {
        when:
        shiftService.getShiftsByActivity(getActivityId(activityId))

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.ACTIVITY_NOT_FOUND

        where:
        activityId <<  [null, NO_EXIST]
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