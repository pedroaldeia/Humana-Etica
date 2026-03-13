package pt.ulisboa.tecnico.socialsoftware.humanaethica.participation.service

import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest
import org.springframework.boot.test.context.TestConfiguration
import pt.ulisboa.tecnico.socialsoftware.humanaethica.BeanConfiguration
import pt.ulisboa.tecnico.socialsoftware.humanaethica.SpockTest
import pt.ulisboa.tecnico.socialsoftware.humanaethica.activity.domain.Activity
import pt.ulisboa.tecnico.socialsoftware.humanaethica.enrollment.domain.Enrollment
import pt.ulisboa.tecnico.socialsoftware.humanaethica.participation.dto.ParticipationDto
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.domain.Shift;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.HEException
import pt.ulisboa.tecnico.socialsoftware.humanaethica.user.domain.Volunteer
import spock.lang.Unroll

import java.time.LocalDateTime

@DataJpaTest
class CreateParticipationServiceTest extends SpockTest {
    public static final String EXIST = 'exist'
    public static final String NO_EXIST = 'noExist'
    def volunteer
    def member
    def activity
    def shift
    def enrollment
    def otherActivity
    def otherShift



    def setup() {
        def institution = institutionService.getDemoInstitution()
        def volunteerAuthDto = authUserService.loginDemoVolunteerAuth().getUser()
        volunteer = (Volunteer) userRepository.findById(volunteerAuthDto.id).orElse(null)
        member = authUserService.loginDemoMemberAuth().getUser()

        def activityDto = createActivityDto(ACTIVITY_NAME_1,ACTIVITY_REGION_1,3,ACTIVITY_DESCRIPTION_1,
                TWO_DAYS_AGO, ONE_DAY_AGO, NOW,null)

        activity = new Activity(activityDto, institution, new ArrayList<>())
        activityRepository.save(activity)

        def shiftDto = createShiftDto(ONE_DAY_AGO, NOW, SHIFT_LOCATION_1, 3)
        def shiftResult = shiftService.createShift(activity.id, shiftDto)
        shift = shiftRepository.findById(shiftResult.id).orElse(null)

        enrollment = new Enrollment()
        enrollment.setVolunteer(volunteer)
        enrollment.setMotivation(ENROLLMENT_MOTIVATION_1)
        enrollment.setEnrollmentDateTime(TWO_DAYS_AGO)
        enrollment.addShift(shift)
        enrollmentRepository.save(enrollment)

        activityDto.name = ACTIVITY_NAME_2
        otherActivity = new Activity(activityDto, institution, new ArrayList<>())
        activityRepository.save(otherActivity)
        def otherShiftDto = createShiftDto(otherActivity.getStartingDate(), otherActivity.getEndingDate(), SHIFT_LOCATION_1, 1)
        otherShift = shiftService.createShift(otherActivity.id, otherShiftDto)
    }

    def 'create participation as member' () {
        given:
        def participationDto = new ParticipationDto()
        participationDto.memberRating = 5
        participationDto.memberReview = MEMBER_REVIEW
        participationDto.volunteerId = volunteer.id
        participationDto.shiftId = shift.id

        when:
        def result = participationService.createParticipation(shift.id, enrollment.id, participationDto)

        then:
        result.memberRating == 5
        result.memberReview == MEMBER_REVIEW
        result.shiftId == shift.id
        and:
        participationRepository.findAll().size() == 1
        def storedParticipation = participationRepository.findAll().get(0)
        storedParticipation.memberRating == 5
        storedParticipation.memberReview == MEMBER_REVIEW
        storedParticipation.acceptanceDate.isBefore(LocalDateTime.now())
        storedParticipation.activity.id == activity.id
        storedParticipation.volunteer.id == volunteer.id
        storedParticipation.shift.id == shift.id
    }

    def 'invalid shift argument: shift does not exist'() {
        given:
        def participationDto = new ParticipationDto()
        participationDto.memberRating = 5
        participationDto.memberReview = MEMBER_REVIEW
        participationDto.volunteerId = volunteer.id
        participationDto.shiftId = 222

        when:
        participationService.createParticipation(222, enrollment.id, participationDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.SHIFT_NOT_FOUND
        participationRepository.findAll().isEmpty()
    }

    def 'invalid shift argument: shift is required'() {
        given:
        def participationDto = new ParticipationDto()
        participationDto.memberRating = 5
        participationDto.memberReview = MEMBER_REVIEW
        participationDto.volunteerId = volunteer.id

        when:
        participationService.createParticipation(null, enrollment.id, participationDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.SHIFT_NOT_FOUND
        participationRepository.findAll().isEmpty()
    }

    def 'invalid shift argument: path shift does not exist even if dto shift exists'() {
        given:
        def participationDto = new ParticipationDto()
        participationDto.memberRating = 5
        participationDto.memberReview = MEMBER_REVIEW
        participationDto.volunteerId = volunteer.id
        participationDto.shiftId = shift.id

        when:
        participationService.createParticipation(222, enrollment.id, participationDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.SHIFT_NOT_FOUND
        participationRepository.findAll().isEmpty()
    }

    def 'invalid enrollment invariant: enrollment does not include participation shift'() {
        given:
        def participationDto = new ParticipationDto()
        participationDto.memberRating = 5
        participationDto.memberReview = MEMBER_REVIEW
        participationDto.volunteerId = volunteer.id
        participationDto.shiftId = otherShift.id

        when:
        participationService.createParticipation(otherShift.id, enrollment.id, participationDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.PARTICIPATION_ENROLLMENT_MUST_INCLUDE_SHIFT
        participationRepository.findAll().isEmpty()
    }


    @Unroll
    def 'invalid arguments: volunteerId=#volunteerId | shiftId=#shiftId | enrollmentId=#enrollmentId'() {
        given:
        def participationDto = new ParticipationDto()
        participationDto.memberRating = 5
        participationDto.memberReview = MEMBER_REVIEW
        participationDto.volunteerId = getVolunteerId(volunteerId)

        when:
        participationService.createParticipation(getShiftId(shiftId), getEnrollmentId(enrollmentId), getParticipationDto(participationValue, participationDto))

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == errorMessage
        and:
        participationRepository.findAll().size() == 0

        where:
        volunteerId | shiftId  | enrollmentId | participationValue || errorMessage
        null        | EXIST    | EXIST        | EXIST              || ErrorMessage.USER_NOT_FOUND
        NO_EXIST    | EXIST    | EXIST        | EXIST              || ErrorMessage.USER_NOT_FOUND
        EXIST       | null     | EXIST        | EXIST              || ErrorMessage.SHIFT_NOT_FOUND
        EXIST       | NO_EXIST | EXIST        | EXIST              || ErrorMessage.SHIFT_NOT_FOUND
        EXIST       | EXIST    | null         | EXIST              || ErrorMessage.ENROLLMENT_NOT_FOUND
        EXIST       | EXIST    | NO_EXIST     | EXIST              || ErrorMessage.ENROLLMENT_NOT_FOUND
        EXIST       | EXIST    | EXIST        | null               || ErrorMessage.PARTICIPATION_REQUIRES_INFORMATION
    }

    @Unroll
    def 'invalid arguments: rating=#rating | review=#review'() {
        given:
        def participationDto = new ParticipationDto()
        participationDto.volunteerReview = review
        participationDto.volunteerRating = rating
        participationDto.volunteerId = volunteer.id
        participationDto.shiftId = shift.id

        when:
        participationService.createParticipation(shift.id, enrollment.id, participationDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == errorMessage
        and:
        participationRepository.findAll().size() == 0

        where:
        review                              | rating || errorMessage
        "A".repeat(MAX_REVIEW_LENGTH + 1)   | 5      || ErrorMessage.PARTICIPATION_REVIEW_LENGTH_INVALID
        ""                                  | 5      || ErrorMessage.PARTICIPATION_REVIEW_LENGTH_INVALID
        VOLUNTEER_REVIEW                    | -1     || ErrorMessage.PARTICIPATION_RATING_BETWEEN_ONE_AND_FIVE
        VOLUNTEER_REVIEW                    | 10     || ErrorMessage.PARTICIPATION_RATING_BETWEEN_ONE_AND_FIVE
    }

    def getVolunteerId(volunteerId) {
        if (volunteerId == EXIST)
            return volunteer.id
        else if (volunteerId == NO_EXIST)
            return 222
        else
            return null
    }

    def getShiftId(shiftId) {
        if (shiftId == EXIST)
            return shift.id
        else if (shiftId == NO_EXIST)
            return 222
        else
            return null
    }

    def getEnrollmentId(enrollmentId) {
        if (enrollmentId == EXIST)
            return enrollment.id
        else if (enrollmentId == NO_EXIST)
            return 222
        else
            return null
    }

    def getParticipationDto(value, participationDto) {
        if (value == EXIST) {
            participationDto.shiftId = shift.id
            return participationDto
        }
        return null
    }

    @TestConfiguration
    static class LocalBeanConfiguration extends BeanConfiguration {}
}
