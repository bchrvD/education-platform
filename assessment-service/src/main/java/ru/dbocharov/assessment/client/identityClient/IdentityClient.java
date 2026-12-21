package ru.dbocharov.assessment.client.identityClient;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import ru.dbocharov.assessment.client.dto.ServiceAuthRequest;
import ru.dbocharov.assessment.client.dto.ServiceAuthResponse;
import ru.dbocharov.assessment.exception.UnexpectedBehaviourExternalService;

@Component
public class IdentityClient {
    private final RestClient identityRestClient;

    private final static String IDENTITY_GET_ACCESS_TOKEN_PATH = "/internal/v1/auth/service-token";

    public ServiceAuthResponse getServiceToken(ServiceAuthRequest request){
        try {
            return identityRestClient.post()
                    .uri(IDENTITY_GET_ACCESS_TOKEN_PATH)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(ServiceAuthResponse.class);
        } catch (RestClientException ex) {
            throw new UnexpectedBehaviourExternalService("Не удалось получить служебный токен Identity", ex);
        }


    }
    public IdentityClient( @Qualifier("identityRestClient") RestClient identityRestClient){
        this.identityRestClient = identityRestClient;
    }
}
