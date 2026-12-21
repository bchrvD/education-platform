package ru.dbocharov.assessment.client.courseClient;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import ru.dbocharov.assessment.client.identityClient.ServiceTokenProvider;
import ru.dbocharov.assessment.exception.UnexpectedBehaviourExternalService;

import java.util.UUID;

@Component
public class CourseClient {

    private final RestClient courseRestClient;
    private final ServiceTokenProvider serviceTokenProvider;

    private final static String COURSE_GET_ACCESS_PATH = "/internal/v1/courses/{id}/access";

    public CourseAccessResponse getAccess(UUID courseId, UUID userId){
        try {
            var response = courseRestClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path(COURSE_GET_ACCESS_PATH)
                            .queryParam("userId", userId)
                            .build(courseId))
                    .headers(headers -> headers.setBearerAuth(serviceTokenProvider.getToken()))
                    .retrieve()
                    .body(CourseAccessResponse.class);
            if (response == null) throw new UnexpectedBehaviourExternalService("Неожидаемый ответ от course-service");
            return response;
        } catch (RestClientException ex) {
            throw new UnexpectedBehaviourExternalService("Не удалось проверить доступ через Course", ex);
        }
    }

    public CourseClient (@Qualifier("courseRestClient") RestClient courseRestClient,
                         ServiceTokenProvider serviceTokenProvider){
        this.courseRestClient = courseRestClient;
        this.serviceTokenProvider = serviceTokenProvider;
    }

}
