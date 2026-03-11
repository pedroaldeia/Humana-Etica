package pt.ulisboa.tecnico.socialsoftware.humanaethica.enrollment.domain

import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest
import org.springframework.boot.test.context.TestConfiguration
import pt.ulisboa.tecnico.socialsoftware.humanaethica.BeanConfiguration
import pt.ulisboa.tecnico.socialsoftware.humanaethica.SpockTest
import pt.ulisboa.tecnico.socialsoftware.humanaethica.participation.domain.Participation
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.HEException
import pt.ulisboa.tecnico.socialsoftware.humanaethica.activity.domain.Activity
import pt.ulisboa.tecnico.socialsoftware.humanaethica.enrollment.dto.EnrollmentDto
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.domain.Shift
import pt.ulisboa.tecnico.socialsoftware.humanaethica.user.domain.Volunteer
import spock.lang.Unroll

import java.time.LocalDateTime

@DataJpaTest
class CreateEnrollmentMethodTest extends SpockTest {
    Activity activity = Mock()
    Volunteer volunteer = Mock()
    Volunteer otherVolunteer = Mock()
    Enrollment otherEnrollment = Mock()
    def enrolmentDto

    def setup() {
        given: "enrolment info"
        enrolmentDto = new EnrollmentDto()
        enrolmentDto.motivation = ENROLLMENT_MOTIVATION_1
    }

    def "create enrollment"() {
        given:
        activity.getEnrollments() >> [otherEnrollment]
        activity.getApplicationDeadline() >> IN_ONE_DAY
        otherEnrollment.getVolunteer() >> otherVolunteer
        def shift = Stub(Shift)

        when:
        def result = new Enrollment(activity, volunteer, enrolmentDto, [shift])

        then: "checks results"
        result.motivation == ENROLLMENT_MOTIVATION_1
        result.enrollmentDateTime.isBefore(LocalDateTime.now())
        result.activity == activity
        result.volunteer == volunteer
        result.shifts == [shift]
        and: "check that it is added"
        1 * activity.addEnrollment(_)
        1 * volunteer.addEnrollment(_)
    }

    def "create enrollment with three argument constructor"() {
        given:
        activity.getEnrollments() >> [otherEnrollment]
        activity.getApplicationDeadline() >> IN_ONE_DAY
        otherEnrollment.getVolunteer() >> otherVolunteer

        when:
        def result = new Enrollment(activity, volunteer, enrolmentDto)

        then:
        result.motivation == ENROLLMENT_MOTIVATION_1
        result.enrollmentDateTime.isBefore(LocalDateTime.now())
        result.activity == activity
        result.volunteer == volunteer
        result.shifts.isEmpty()
        1 * activity.addEnrollment(_)
        1 * volunteer.addEnrollment(_)
    }

    def "add shift to enrollment"() {
        given:
        activity.getEnrollments() >> [otherEnrollment]
        activity.getApplicationDeadline() >> IN_ONE_DAY
        otherEnrollment.getVolunteer() >> otherVolunteer
        def firstShift = Mock(Shift)
        def secondShift = Mock(Shift)

        when:
        def result = new Enrollment(activity, volunteer, enrolmentDto, [firstShift])
        result.addShift(secondShift)

        then:
        result.shifts == [firstShift, secondShift]
        1 * activity.addEnrollment(_)
        1 * volunteer.addEnrollment(_)
        1 * firstShift.addEnrollment(_ as Enrollment)
        1 * secondShift.addEnrollment(_ as Enrollment)
    }

    def "set shifts on enrollment"() {
        given:
        activity.getEnrollments() >> [otherEnrollment]
        activity.getApplicationDeadline() >> IN_ONE_DAY
        otherEnrollment.getVolunteer() >> otherVolunteer
        def firstShift = Stub(Shift)
        def replacementShift = Stub(Shift)

        when:
        def result = new Enrollment(activity, volunteer, enrolmentDto, [firstShift])
        result.setShifts([replacementShift])

        then:
        result.getShifts() == [replacementShift]
        1 * activity.addEnrollment(_)
        1 * volunteer.addEnrollment(_)
    }

    def "create dto copies shift ids from enrollment"() {
        given:
        def activity = Mock(Activity)
        def volunteer = Mock(Volunteer)
        def participation = Mock(Participation)
        def shiftOne = Mock(Shift)
        def shiftTwo = Mock(Shift)
        def enrollment = Mock(Enrollment)
        def enrollmentDateTime = LocalDateTime.now().withNano(0)

        and:
        enrollment.getId() >> 1
        enrollment.getActivity() >> activity
        enrollment.getVolunteer() >> volunteer
        enrollment.getMotivation() >> 'valid motivation'
        enrollment.getEnrollmentDateTime() >> enrollmentDateTime
        enrollment.getShifts() >> [shiftOne, shiftTwo]

        activity.getId() >> 10
        activity.getParticipations() >> [participation]

        volunteer.getId() >> 20
        volunteer.getName() >> 'Volunteer Name'

        participation.getVolunteer() >> volunteer

        shiftOne.getId() >> 30
        shiftTwo.getId() >> 40

        when:
        def result = new EnrollmentDto(enrollment)

        then:
        result.id == 1
        result.activityId == 10
        result.volunteerId == 20
        result.volunteerName == 'Volunteer Name'
        result.motivation == 'valid motivation'
        result.shiftIds == [30, 40]
        result.participating
    }

    def "set and get shift ids on dto"() {
        given:
        def enrollmentDto = new EnrollmentDto()

        when:
        enrollmentDto.setShiftIds([1, 2, 3])

        then:
        enrollmentDto.getShiftIds() == [1, 2, 3]
    }

    @Unroll
    def "create enrollment and violate motivation is required invariant: motivation=#motivation"() {
        given:
        activity.getEnrollments() >> [otherEnrollment]
        activity.getApplicationDeadline() >> IN_ONE_DAY
        otherEnrollment.getVolunteer() >> otherVolunteer
        and:
        enrolmentDto.motivation = motivation

        when:
        new Enrollment(activity, volunteer, enrolmentDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == errorMessage

        where:
        motivation || errorMessage
        null       || ErrorMessage.ENROLLMENT_REQUIRES_MOTIVATION
        "   "      || ErrorMessage.ENROLLMENT_REQUIRES_MOTIVATION
        "< 10"     || ErrorMessage.ENROLLMENT_REQUIRES_MOTIVATION
    }

    def "create enrollment and violate enrollment before deadline invariant"() {
        given:
        activity.getEnrollments() >> [otherEnrollment]
        activity.getApplicationDeadline() >> ONE_DAY_AGO
        otherEnrollment.getVolunteer() >> otherVolunteer
        and:
        enrolmentDto.motivation = ENROLLMENT_MOTIVATION_1

        when:
        new Enrollment(activity, volunteer, enrolmentDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.ENROLLMENT_AFTER_DEADLINE
    }

    def "create enrollment and violate enroll once invariant"() {
        given:
        activity.getEnrollments() >> [otherEnrollment]
        activity.getApplicationDeadline() >> IN_ONE_DAY
        otherEnrollment.getVolunteer() >> volunteer
        and:
        enrolmentDto.motivation = ENROLLMENT_MOTIVATION_1

        when:
        new Enrollment(activity, volunteer, enrolmentDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.ENROLLMENT_VOLUNTEER_IS_ALREADY_ENROLLED
    }

    @TestConfiguration
    static class LocalBeanConfiguration extends BeanConfiguration {}
}