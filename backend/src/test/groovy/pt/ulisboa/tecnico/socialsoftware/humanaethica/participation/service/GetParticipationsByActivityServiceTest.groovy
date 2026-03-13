package pt.ulisboa.tecnico.socialsoftware.humanaethica.participation.service

import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest
import org.springframework.boot.test.context.TestConfiguration
import pt.ulisboa.tecnico.socialsoftware.humanaethica.BeanConfiguration
import pt.ulisboa.tecnico.socialsoftware.humanaethica.SpockTest
import pt.ulisboa.tecnico.socialsoftware.humanaethica.activity.domain.Activity
import pt.ulisboa.tecnico.socialsoftware.humanaethica.auth.domain.AuthUser
import pt.ulisboa.tecnico.socialsoftware.humanaethica.enrollment.domain.Enrollment
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.HEException
import pt.ulisboa.tecnico.socialsoftware.humanaethica.participation.dto.ParticipationDto
import pt.ulisboa.tecnico.socialsoftware.humanaethica.user.domain.User
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.domain.Shift;

@DataJpaTest
class GetParticipationsByActivityServiceTest extends SpockTest {
    def activity
    def otherActivity
    def participationDto1
    def participationDto2
    def shift
    def shift2


    def setup() {
        def institution = institutionService.getDemoInstitution()

        def activityDto = createActivityDto(ACTIVITY_NAME_1,ACTIVITY_REGION_1,3,ACTIVITY_DESCRIPTION_1,
                TWO_DAYS_AGO, ONE_DAY_AGO, NOW,null)

        activity = new Activity(activityDto, institution, new ArrayList<>())
        activityRepository.save(activity)

        activityDto.name = ACTIVITY_NAME_2
        otherActivity = new Activity(activityDto, institution, new ArrayList<>())
        activityRepository.save(otherActivity)

        def shiftDto = createShiftDto(ONE_DAY_AGO, NOW, SHIFT_LOCATION_1, 3)
        def shiftResult = shiftService.createShift(activity.id, shiftDto)
        shift = shiftRepository.findById(shiftResult.id).orElse(null)

        def shiftDto2 = createShiftDto(ONE_DAY_AGO, NOW, SHIFT_LOCATION_1, 3)
        def shiftResult2 = shiftService.createShift(otherActivity.id, shiftDto2)
        shift2 = shiftRepository.findById(shiftResult2.id).orElse(null)

        participationDto1 = new ParticipationDto()
        participationDto1.memberRating = 1
        participationDto1.memberReview = MEMBER_REVIEW
        participationDto2 = new ParticipationDto()
        participationDto2.memberRating = 2
        participationDto2.memberReview  = MEMBER_REVIEW


    }

    def "get two participations of the same activity"() {
        given:
        def volunteerOne = createVolunteer(USER_1_NAME, USER_1_USERNAME, USER_1_EMAIL, AuthUser.Type.NORMAL, User.State.APPROVED)
        def volunteerTwo = createVolunteer(USER_2_NAME, USER_2_USERNAME, USER_2_EMAIL, AuthUser.Type.NORMAL, User.State.APPROVED)
        def enrollmentOne = new Enrollment()
        enrollmentOne.setVolunteer(volunteerOne)
        enrollmentOne.setMotivation(ENROLLMENT_MOTIVATION_1)
        enrollmentOne.setEnrollmentDateTime(TWO_DAYS_AGO)
        enrollmentOne.addShift(shift)
        enrollmentRepository.save(enrollmentOne)

        def enrollmentTwo = new Enrollment()
        enrollmentTwo.setVolunteer(volunteerTwo)
        enrollmentTwo.setMotivation(ENROLLMENT_MOTIVATION_2)
        enrollmentTwo.setEnrollmentDateTime(TWO_DAYS_AGO)
        enrollmentTwo.addShift(shift)
        enrollmentRepository.save(enrollmentTwo)
        and:
        createParticipation(shift, enrollmentOne, volunteerOne, participationDto1)
        createParticipation(shift, enrollmentTwo, volunteerTwo, participationDto2)

        when:
        def participations = participationService.getParticipationsByActivity(activity.id)

        then:
        participations.size() == 2
        participations.get(0).memberRating == 1
        participations.get(1).memberRating == 2
    }

    def "get one participation of an activity"() {
        given:
        def volunteer = createVolunteer(USER_1_NAME, USER_1_USERNAME, USER_1_EMAIL, AuthUser.Type.NORMAL, User.State.APPROVED)
        def enrollmentInActivity = new Enrollment()
        enrollmentInActivity.setVolunteer(volunteer)
        enrollmentInActivity.setMotivation(ENROLLMENT_MOTIVATION_1)
        enrollmentInActivity.setEnrollmentDateTime(TWO_DAYS_AGO)
        enrollmentInActivity.addShift(shift)
        enrollmentRepository.save(enrollmentInActivity)

        def enrollmentInOtherActivity = new Enrollment()
        enrollmentInOtherActivity.setVolunteer(volunteer)
        enrollmentInOtherActivity.setMotivation(ENROLLMENT_MOTIVATION_2)
        enrollmentInOtherActivity.setEnrollmentDateTime(TWO_DAYS_AGO)
        enrollmentInOtherActivity.addShift(shift2)
        enrollmentRepository.save(enrollmentInOtherActivity)
        and:
        createParticipation(shift, enrollmentInActivity, volunteer, participationDto1)
        createParticipation(shift2, enrollmentInOtherActivity, volunteer, participationDto1)

        when:
        def participations = participationService.getParticipationsByActivity(activity.id)

        then:
        participations.size() == 1
        participations.get(0).memberRating == 1
    }

    def "activity does not exist or is null: activityId=#activityId"() {
        when:
        participationService.getParticipationsByActivity(activityId)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == errorMessage

        where:
        activityId || errorMessage
        null       || ErrorMessage.ACTIVITY_NOT_FOUND
        222        || ErrorMessage.ACTIVITY_NOT_FOUND
    }



    @TestConfiguration
    static class LocalBeanConfiguration extends BeanConfiguration {}
}
