package ru.dbocharov.assessment.client.identityClient;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import ru.dbocharov.assessment.client.dto.ServiceAuthRequest;
import ru.dbocharov.assessment.exception.UnexpectedBehaviourExternalService;

import java.time.Instant;

@Component
@RequiredArgsConstructor
public class ServiceTokenProvider {
    private final IdentityClient identityClient;
    private final IdentityClientProperties identityClientProperties;

    private String accessToken;
    private Instant refreshAt;

    public synchronized String getToken() {
        if (accessToken != null && refreshAt.isAfter(Instant.now())) return accessToken;
        ServiceAuthRequest serviceAuthRequest = new ServiceAuthRequest(
                identityClientProperties.clientId(),
                identityClientProperties.clientSecret()
        );

        Instant beginCallingIdentity = Instant.now();
        var response = identityClient.getServiceToken(serviceAuthRequest);
        if (response == null || response.accessToken() == null || response.accessToken().isBlank() || response.expiresIn() <= 0)
            throw new UnexpectedBehaviourExternalService("Identity-service вернул неожидаемый ответ");
        Instant newRefreshedAt= beginCallingIdentity.plusSeconds(response.expiresIn()).minusSeconds(30);
        if (!newRefreshedAt.isAfter(Instant.now())) throw new UnexpectedBehaviourExternalService(
                "Время обновления внутреннего токена не может быть в прошлом");
        accessToken = response.accessToken();
        refreshAt = newRefreshedAt;
        return accessToken;
    }
}
