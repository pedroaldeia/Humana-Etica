package pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.webservice

import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.web.reactive.function.client.WebClient
import org.springframework.web.reactive.function.client.WebClientResponseException
import pt.ulisboa.tecnico.socialsoftware.humanaethica.SpockTest
import pt.ulisboa.tecnico.socialsoftware.humanaethica.activity.domain.Activity
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.dto.ShiftDto
import pt.ulisboa.tecnico.socialsoftware.humanaethica.utils.DateHandler

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class GetShiftsByActivityIdWebServiceIT extends SpockTest {
    @LocalServerPort
    private int port

    def activity

    def setup() {
        deleteAll()

        webClient = WebClient.create("http://localhost:" + port)
        headers = new HttpHeaders()
        headers.setContentType(MediaType.APPLICATION_JSON)

        def institution = institutionService.getDemoInstitution()

        def activityDto = createActivityDto(ACTIVITY_NAME_1, ACTIVITY_REGION_1, 3, ACTIVITY_DESCRIPTION_1,
                IN_ONE_DAY, IN_TWO_DAYS, IN_THREE_DAYS, null)

        activity = new Activity(activityDto, institution, new ArrayList<>())
        activityRepository.save(activity)
    }

    def "get shifts for activity with no shifts"() {
        when:
        def response = webClient.get()
                .uri('/activities/' + activity.id + '/shifts')
                .headers(httpHeaders -> httpHeaders.putAll(headers))
                .retrieve()
                .bodyToFlux(ShiftDto.class)
                .collectList()
                .block()

        then: "response is empty"
        response.size() == 0

        cleanup:
        deleteAll()
    }

    def "get shifts for activity with shifts"() {
        given: 'two shifts saved'
        def shift1 = shiftRepository.save(new pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.domain.Shift(activity,
                createShiftDto(IN_TWO_DAYS, IN_THREE_DAYS, SHIFT_LOCATION_1, 2)))
        activity.addShift(shift1)
        def shift2 = shiftRepository.save(new pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.domain.Shift(activity,
                createShiftDto(IN_TWO_DAYS.plusHours(1), IN_THREE_DAYS, SHIFT_LOCATION_1 + " second", 1)))
        activity.addShift(shift2)

        when:
        def response = webClient.get()
                .uri('/activities/' + activity.id + '/shifts')
                .headers(httpHeaders -> httpHeaders.putAll(headers))
                .retrieve()
                .bodyToFlux(ShiftDto.class)
                .collectList()
                .block()

        then: "check response data (sorted by startTime)"
        response.size() == 2
        response.get(0).startTime == DateHandler.toISOString(IN_TWO_DAYS)
        response.get(0).endTime == DateHandler.toISOString(IN_THREE_DAYS)
        response.get(0).location == SHIFT_LOCATION_1
        response.get(0).participantsNumberLimit == 2
        response.get(1).startTime == DateHandler.toISOString(IN_TWO_DAYS.plusHours(1))
        response.get(1).location == SHIFT_LOCATION_1 + " second"
        response.get(1).participantsNumberLimit == 1

        cleanup:
        deleteAll()
    }

    def "get shifts for non-existing activity"() {
        given: 'a non-existing activity id'
        def nonExistingActivityId = activity.id + 1000

        when:
        webClient.get()
                .uri('/activities/' + nonExistingActivityId + '/shifts')
                .headers(httpHeaders -> httpHeaders.putAll(headers))
                .retrieve()
                .bodyToFlux(ShiftDto.class)
                .collectList()
                .block()

        then: "an error is returned"
        def error = thrown(WebClientResponseException)
        error.statusCode == HttpStatus.BAD_REQUEST

        cleanup:
        deleteAll()
    }
}
