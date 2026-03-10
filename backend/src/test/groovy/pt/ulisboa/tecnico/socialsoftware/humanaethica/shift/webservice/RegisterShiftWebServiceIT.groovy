package pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.webservice

import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.web.reactive.function.client.WebClient
import org.springframework.web.reactive.function.client.WebClientResponseException
import org.springframework.http.HttpStatus
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.web.server.LocalServerPort
import pt.ulisboa.tecnico.socialsoftware.humanaethica.SpockTest
import pt.ulisboa.tecnico.socialsoftware.humanaethica.activity.domain.Activity
import pt.ulisboa.tecnico.socialsoftware.humanaethica.auth.domain.AuthUser
import pt.ulisboa.tecnico.socialsoftware.humanaethica.institution.domain.Institution
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.dto.ShiftDto
import pt.ulisboa.tecnico.socialsoftware.humanaethica.user.domain.User
import pt.ulisboa.tecnico.socialsoftware.humanaethica.utils.DateHandler


@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class RegisterShiftWebServiceIT extends SpockTest {
    @LocalServerPort
    private int port

    def activity
    def shiftDto

    def setup() {
        deleteAll()

        webClient = WebClient.create("http://localhost:" + port)
        headers = new HttpHeaders()
        headers.setContentType(MediaType.APPLICATION_JSON)

        def institution = institutionService.getDemoInstitution()

        def activityDto = createActivityDto(ACTIVITY_NAME_1, ACTIVITY_REGION_1, 2, ACTIVITY_DESCRIPTION_1,
                IN_ONE_DAY, IN_TWO_DAYS, IN_THREE_DAYS, null)

        activity = new Activity(activityDto, institution, new ArrayList<>())
        activityRepository.save(activity)

        shiftDto = createShiftDto(IN_TWO_DAYS, IN_THREE_DAYS, SHIFT_LOCATION_1, 2)
    }

    def "login as member, and create a shift"() {
        given:
        demoMemberLogin()

        when:
        def response = webClient.post()
                .uri('/activities/' + activity.id + '/shift')
                .headers(httpHeaders -> httpHeaders.putAll(headers))
                .bodyValue(shiftDto)
                .retrieve()
                .bodyToMono(ShiftDto.class)
                .block()

        then: "check response data"
        response.startTime == DateHandler.toISOString(IN_TWO_DAYS)
        response.endTime == DateHandler.toISOString(IN_THREE_DAYS)
        response.location == SHIFT_LOCATION_1
        response.participantsNumberLimit == 2
        and: 'check database data'
        shiftRepository.count() == 1
        def shift = shiftRepository.findAll().get(0)
        shift.getStartTime().withNano(0) == IN_TWO_DAYS.withNano(0)
        shift.getEndTime().withNano(0) == IN_THREE_DAYS.withNano(0)
        shift.getLocation() == SHIFT_LOCATION_1
        shift.getParticipantsLimit() == 2

        cleanup:
        deleteAll()
    }

    def "login as member, and create a shift with error"() {
        given: 'a member'
        demoMemberLogin()
        and: 'an invalid location'
        shiftDto.location = "short"

        when: 'the member registers the shift'
        webClient.post()
                .uri('/activities/' + activity.id + '/shift')
                .headers(httpHeaders -> httpHeaders.putAll(headers))
                .bodyValue(shiftDto)
                .retrieve()
                .bodyToMono(ShiftDto.class)
                .block()

        then: "check response status"
        def error = thrown(WebClientResponseException)
        error.statusCode == HttpStatus.BAD_REQUEST
        shiftRepository.count() == 0

        cleanup:
        deleteAll()
    }

    def "login as volunteer, and create a shift"() {
        given: 'a volunteer'
        demoVolunteerLogin()

        when: 'the volunteer registers the shift'
        webClient.post()
                .uri('/activities/' + activity.id + '/shift')
                .headers(httpHeaders -> httpHeaders.putAll(headers))
                .bodyValue(shiftDto)
                .retrieve()
                .bodyToMono(ShiftDto.class)
                .block()

        then: "an error is returned"
        def error = thrown(WebClientResponseException)
        error.statusCode == HttpStatus.FORBIDDEN
        shiftRepository.count() == 0

        cleanup:
        deleteAll()
    }

    def "login as admin, and create a shift"() {
        given: 'a demo'
        demoAdminLogin()

        when: 'the admin registers the shift'
        webClient.post()
                .uri('/activities/' + activity.id + '/shift')
                .headers(httpHeaders -> httpHeaders.putAll(headers))
                .bodyValue(shiftDto)
                .retrieve()
                .bodyToMono(ShiftDto.class)
                .block()

        then: "an error is returned"
        def error = thrown(WebClientResponseException)
        error.statusCode == HttpStatus.FORBIDDEN
        shiftRepository.count() == 0

        cleanup:
        deleteAll()
    }

    def "login as member of another institution without permission, and create a shift"() {
        given: 'a member from a different institution'
        def otherInstitution = new Institution(INSTITUTION_1_NAME, INSTITUTION_1_EMAIL, INSTITUTION_1_NIF)
        institutionRepository.save(otherInstitution)
        createMember(USER_1_NAME, USER_1_USERNAME, USER_1_PASSWORD, USER_1_EMAIL, AuthUser.Type.NORMAL, otherInstitution, User.State.APPROVED)
        normalUserLogin(USER_1_USERNAME, USER_1_PASSWORD)

        when: 'the member registers the shift'
        webClient.post()
                .uri('/activities/' + activity.id + '/shift')
                .headers(httpHeaders -> httpHeaders.putAll(headers))
                .bodyValue(shiftDto)
                .retrieve()
                .bodyToMono(ShiftDto.class)
                .block()

        then: "an error is returned"
        def error = thrown(WebClientResponseException)
        error.statusCode == HttpStatus.FORBIDDEN
        shiftRepository.count() == 0

        cleanup:
        deleteAll()
    }

    def "unauthenticated user cannot create a shift"() {
        given: 'no login'

        when: 'an unauthenticated request is made'
        webClient.post()
                .uri('/activities/' + activity.id + '/shift')
                .headers(httpHeaders -> httpHeaders.putAll(headers))
                .bodyValue(shiftDto)
                .retrieve()
                .bodyToMono(ShiftDto.class)
                .block()

        then: "an error is returned"
        def error = thrown(WebClientResponseException)
        error.statusCode == HttpStatus.FORBIDDEN
        shiftRepository.count() == 0

        cleanup:
        deleteAll()
    }

    def "login as member, and create a shift for a non-existing activity"() {
        given: 'a member'
        demoMemberLogin()
        and: 'a non-existing activity id'
        def nonExistingActivityId = activity.id + 1000

        when: 'the member registers the shift'
        webClient.post()
                .uri('/activities/' + nonExistingActivityId + '/shift')
                .headers(httpHeaders -> httpHeaders.putAll(headers))
                .bodyValue(shiftDto)
                .retrieve()
                .bodyToMono(ShiftDto.class)
                .block()

        then: "an error is returned"
        def error = thrown(WebClientResponseException)
        error.statusCode == HttpStatus.FORBIDDEN
        shiftRepository.count() == 0

        cleanup:
        deleteAll()
    }

}
