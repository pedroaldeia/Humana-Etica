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
    Shift shift = Stub(Shift)
    def enrolmentDto

    def setup() {
        given: "enrolment info"
        enrolmentDto = new EnrollmentDto()
        enrolmentDto.motivation = ENROLLMENT_MOTIVATION_1
        activity.getEnrollments() >> [otherEnrollment]
        activity.getApplicationDeadline() >> IN_ONE_DAY
        activity.getId() >> 1
        otherEnrollment.getVolunteer() >> otherVolunteer
        shift.getActivity() >> activity
        def shift = Stub(Shift) {
            getStartTime() >> IN_TWO_DAYS.minusHours(2)
            getEndTime() >> IN_TWO_DAYS
        }
    }

    def "create enrollment"() {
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

    def "violate enrollment must have shifts: shifts=#shifts"() {
        when:
        new Enrollment(activity, volunteer, enrolmentDto, shifts)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.ENROLLMENT_MUST_HAVE_SHIFTS

        where:
        shifts << [[], null]
    }

    def "add shift to enrollment"() {
        given:
        def firstShift = Mock(Shift)
        def secondShift = Mock(Shift)
        firstShift.getStartTime() >> IN_TWO_DAYS
        firstShift.getEndTime() >> IN_TWO_DAYS.plusHours(2)
        firstShift.getActivity() >> activity
        secondShift.getStartTime() >> IN_TWO_DAYS.plusHours(2)
        secondShift.getEndTime() >> IN_TWO_DAYS.plusHours(4)
        secondShift.getActivity() >> activity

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

    def "add previous non overlapping shift to enrollment"() {
        given:
        def laterShift = Mock(Shift)
        def earlierShift = Mock(Shift)
        laterShift.getStartTime() >> IN_TWO_DAYS.plusHours(2)
        laterShift.getEndTime() >> IN_TWO_DAYS.plusHours(4)
        laterShift.getActivity() >> activity
        earlierShift.getStartTime() >> IN_TWO_DAYS
        earlierShift.getEndTime() >> IN_TWO_DAYS.plusHours(2)
        earlierShift.getActivity() >> activity

        when:
        def result = new Enrollment(activity, volunteer, enrolmentDto, [laterShift])
        result.addShift(earlierShift)

        then:
        result.shifts == [laterShift, earlierShift]
        1 * activity.addEnrollment(_)
        1 * volunteer.addEnrollment(_)
        1 * laterShift.addEnrollment(_ as Enrollment)
        1 * earlierShift.addEnrollment(_ as Enrollment)
    }

    def "add overlapping shift to enrollment"() {
        given:
        def firstShift = Mock(Shift)
        def overlappingShift = Mock(Shift)
        firstShift.getStartTime() >> IN_TWO_DAYS
        firstShift.getEndTime() >> IN_THREE_DAYS
        firstShift.getActivity() >> activity
        overlappingShift.getStartTime() >> IN_TWO_DAYS.plusHours(1)
        overlappingShift.getEndTime() >> IN_THREE_DAYS.minusHours(1)
        overlappingShift.getActivity() >> activity

        when:
        def result = new Enrollment(activity, volunteer, enrolmentDto, [firstShift])
        result.addShift(overlappingShift)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.ENROLLMENT_SHIFTS_OVERLAP
        result.shifts == [firstShift]
        1 * activity.addEnrollment(_)
        1 * volunteer.addEnrollment(_)
        1 * firstShift.addEnrollment(_ as Enrollment)
        0 * overlappingShift.addEnrollment(_)
    }

    def "set shifts on enrollment"() {
        given:
        otherEnrollment.getVolunteer() >> otherVolunteer
        def firstShift = Stub(Shift) {
            getStartTime() >> IN_TWO_DAYS
            getEndTime() >> IN_TWO_DAYS.plusHours(2)
        }
        def secondShift = Stub(Shift) {
            getStartTime() >> IN_TWO_DAYS.plusHours(2)
            getEndTime() >> IN_TWO_DAYS.plusHours(4)
        }

        when:
        def result = new Enrollment(activity, volunteer, enrolmentDto, [shift])
        result.setShifts([firstShift, secondShift])

        then:
        result.getShifts() == [firstShift, secondShift]
        1 * activity.addEnrollment(_)
        1 * volunteer.addEnrollment(_)
    }

    def "set null shifts on enrollment"() {
        given:
        activity.getEnrollments() >> [otherEnrollment]
        activity.getApplicationDeadline() >> IN_ONE_DAY
        otherEnrollment.getVolunteer() >> otherVolunteer

        when:
        def result = new Enrollment(activity, volunteer, enrolmentDto, [shift])
        result.setShifts(null)

        then:
        result.getShifts().isEmpty()
        1 * activity.addEnrollment(_)
        1 * volunteer.addEnrollment(_)
    }

    def "set one shift on enrollment"() {
        given:
        activity.getEnrollments() >> [otherEnrollment]
        activity.getApplicationDeadline() >> IN_ONE_DAY
        otherEnrollment.getVolunteer() >> otherVolunteer
        def shift = Stub(Shift) {
            getStartTime() >> IN_TWO_DAYS
            getEndTime() >> IN_TWO_DAYS.plusHours(2)
        }

        when:
        def result = new Enrollment(activity, volunteer, enrolmentDto, [shift])
        result.setShifts([shift])

        then:
        result.getShifts() == [shift]
        1 * activity.addEnrollment(_)
        1 * volunteer.addEnrollment(_)
    }

    def "set overlapping shifts on enrollment"() {
        given:
        activity.getEnrollments() >> [otherEnrollment]
        activity.getApplicationDeadline() >> IN_ONE_DAY
        otherEnrollment.getVolunteer() >> otherVolunteer
        def firstShift = Stub(Shift) {
            getStartTime() >> IN_TWO_DAYS
            getEndTime() >> IN_THREE_DAYS
        }
        def overlappingShift = Stub(Shift) {
            getStartTime() >> IN_TWO_DAYS.plusHours(1)
            getEndTime() >> IN_THREE_DAYS.minusHours(1)
        }

        when:
        def result = new Enrollment(activity, volunteer, enrolmentDto, [shift])
        result.setShifts([firstShift, overlappingShift])

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.ENROLLMENT_SHIFTS_OVERLAP
        result.getShifts() == [shift]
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
        new Enrollment(activity, volunteer, enrolmentDto, [shift])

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
        def pastActivity = Mock(Activity)
        def pastEnrollment = Mock(Enrollment)
        pastActivity.getEnrollments() >> [pastEnrollment]
        pastActivity.getApplicationDeadline() >> ONE_DAY_AGO
        pastActivity.getId() >> 1
        pastEnrollment.getVolunteer() >> otherVolunteer
        and:
        enrolmentDto.motivation = ENROLLMENT_MOTIVATION_1

        when:
        new Enrollment(pastActivity, volunteer, enrolmentDto, [shift])

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.ENROLLMENT_AFTER_DEADLINE
    }

    def "create enrollment and violate enroll once invariant"() {
        given:
        def dupActivity = Mock(Activity)
        def dupEnrollment = Mock(Enrollment)
        dupActivity.getEnrollments() >> [dupEnrollment]
        dupActivity.getApplicationDeadline() >> IN_ONE_DAY
        dupActivity.getId() >> 1
        dupEnrollment.getVolunteer() >> volunteer
        and:
        enrolmentDto.motivation = ENROLLMENT_MOTIVATION_1

        when:
        new Enrollment(dupActivity, volunteer, enrolmentDto, [shift])

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.ENROLLMENT_VOLUNTEER_IS_ALREADY_ENROLLED
    }

    def "create enrollment and violate shifts belong to same activity invariant"() {
        given:
        def otherActivity = Mock(Activity)
        def otherShift = Stub(Shift)
        otherShift.getActivity() >> otherActivity
        otherActivity.getId() >> 2
        and:
        enrolmentDto.motivation = ENROLLMENT_MOTIVATION_1

        when:
        new Enrollment(activity, volunteer, enrolmentDto, [shift, otherShift])

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.ENROLLMENT_SHIFTS_NOT_IN_ACTIVITY
    }

    @TestConfiguration
    static class LocalBeanConfiguration extends BeanConfiguration {}

    
}