package pt.ulisboa.tecnico.socialsoftware.humanaethica.participation.service

import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest
import org.springframework.boot.test.context.TestConfiguration
import pt.ulisboa.tecnico.socialsoftware.humanaethica.BeanConfiguration
import pt.ulisboa.tecnico.socialsoftware.humanaethica.SpockTest
import pt.ulisboa.tecnico.socialsoftware.humanaethica.activity.domain.Activity
import pt.ulisboa.tecnico.socialsoftware.humanaethica.auth.domain.AuthUser
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.HEException
import pt.ulisboa.tecnico.socialsoftware.humanaethica.enrollment.domain.Enrollment
import pt.ulisboa.tecnico.socialsoftware.humanaethica.enrollment.dto.EnrollmentDto
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.domain.Shift;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.participation.dto.ParticipationDto
import pt.ulisboa.tecnico.socialsoftware.humanaethica.user.domain.User
import spock.lang.Unroll


@DataJpaTest
class DeleteParticipationServiceTest extends SpockTest {
    public static final String FIRST_PARTICIPATION = 'first'
    public static final String SECOND_PARTICIPATION = 'second'
    public static final Integer FIRST_PARTICIPATION_RATING = 5
    public static final Integer SECOND_PARTICIPATION_RATING = 2
    def activity
    def participation
    def firstParticipation
    def volunteer
    def shift
    def enrollment
    def secondParticipation

    def setup() {
        def institution = institutionService.getDemoInstitution()
        def activityDto = createActivityDto(ACTIVITY_NAME_1, ACTIVITY_REGION_1, 3, ACTIVITY_DESCRIPTION_1,
                TWO_DAYS_AGO, ONE_DAY_AGO, NOW, null)
        activity = new Activity(activityDto, institution, new ArrayList<>())
        activityRepository.save(activity)
        volunteer = createVolunteer(USER_1_NAME, USER_1_PASSWORD, USER_1_EMAIL, AuthUser.Type.NORMAL, User.State.APPROVED)

        def shiftDto = createShiftDto(ONE_DAY_AGO, NOW, SHIFT_LOCATION_1, 3)
        def shiftResult = shiftService.createShift(activity.id, shiftDto)
        shift = shiftRepository.findById(shiftResult.id).orElse(null)

        def enrollment = new Enrollment()
        enrollment.setVolunteer(volunteer)
        enrollment.setMotivation(ENROLLMENT_MOTIVATION_1)
        enrollment.setEnrollmentDateTime(TWO_DAYS_AGO)
        enrollment.addShift(shift)
        enrollmentRepository.save(enrollment)

        def participationDto = new ParticipationDto()
        participationDto.volunteerRating = 5
        participationDto.volunteerReview = VOLUNTEER_REVIEW
        participationDto.volunteerId = volunteer.id

        participation = createParticipation(shift, enrollment, volunteer, participationDto)

    }

    def 'delete participation'() {
        given:
        firstParticipation = participationRepository.findAll().get(0)

        when:
        participationService.deleteParticipation(firstParticipation.id)

        then: "the participation was deleted"
        participationRepository.findAll().size() == 0
    }

    @Unroll
    def 'two participations exist and one is deleted: participationId=#participationId | deletedRating=#deletedRating | remainingRating=#remainingRating '() {
        given:
        def volunteer2 = createVolunteer(USER_2_NAME, USER_2_PASSWORD, USER_2_EMAIL, AuthUser.Type.NORMAL, User.State.APPROVED)
        def enrollment2 = new Enrollment()
        enrollment2.setVolunteer(volunteer2)
        enrollment2.setMotivation(ENROLLMENT_MOTIVATION_2)
        enrollment2.setEnrollmentDateTime(TWO_DAYS_AGO)
        enrollment2.addShift(shift)
        enrollmentRepository.save(enrollment2)
        def participationDto2 = new ParticipationDto()
        participationDto2.volunteerRating = 2
        participationDto2.volunteerReview = VOLUNTEER_REVIEW
        participationDto2.volunteerId = volunteer2.id
        createParticipation(shift, enrollment2, volunteer2, participationDto2)
        firstParticipation = participationRepository.findAll().get(0)
        secondParticipation = participationRepository.findAll().get(1)

        when:
        def result = participationService.deleteParticipation(getFirstOrSecondParticipation(participationId))

        then: "the participation was deleted"
        participationRepository.findAll().size() == 1
        result.volunteerRating == deletedRating
        def remainingParticipation = participationRepository.findAll().get(0)
        remainingParticipation.volunteerRating == remainingRating

        where: "deletes the selected participation and checks the rating of the deleted participation and the remaining one"
        participationId                 || deletedRating                    || remainingRating
        FIRST_PARTICIPATION             || FIRST_PARTICIPATION_RATING       || SECOND_PARTICIPATION_RATING
        SECOND_PARTICIPATION            || SECOND_PARTICIPATION_RATING      || FIRST_PARTICIPATION_RATING
    }

    def getFirstOrSecondParticipation(participationId){
        if (participationId == FIRST_PARTICIPATION)
            return firstParticipation.id
        else if (participationId == SECOND_PARTICIPATION)
            return secondParticipation.id
        return null
    }

    def 'two participation exist and are both deleted'() {
        given:
        def volunteer2 = createVolunteer(USER_2_NAME, USER_2_PASSWORD, USER_2_EMAIL, AuthUser.Type.NORMAL, User.State.APPROVED)
        def enrollment2 = new Enrollment()
        enrollment2.setVolunteer(volunteer2)
        enrollment2.setMotivation(ENROLLMENT_MOTIVATION_2)
        enrollment2.setEnrollmentDateTime(TWO_DAYS_AGO)
        enrollment2.addShift(shift)
        enrollmentRepository.save(enrollment2)
        def participationDto2 = new ParticipationDto()
        participationDto2.volunteerRating = 2
        participationDto2.volunteerReview = VOLUNTEER_REVIEW
        participationDto2.volunteerId = volunteer2.id
        createParticipation(shift, enrollment2, volunteer2, participationDto2 )
        firstParticipation = participationRepository.findAll().get(0)
        secondParticipation = participationRepository.findAll().get(1)

        when:
        participationService.deleteParticipation(firstParticipation.id)
        participationService.deleteParticipation(secondParticipation.id)

        then: "are the participation were deleted"
        participationRepository.findAll().size() == 0
    }

    @Unroll
    def 'invalid arguments: participationId:#participationId'() {

        when:
        participationService.deleteParticipation(participationId)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == errorMessage
        and: "the participation is in the database"
        participationRepository.findAll().size() == 1

        where:
        participationId     ||      errorMessage
                null        ||     ErrorMessage.PARTICIPATION_NOT_FOUND
                222         ||     ErrorMessage.PARTICIPATION_NOT_FOUND
    }

    @TestConfiguration
    static class LocalBeanConfiguration extends BeanConfiguration {}
}