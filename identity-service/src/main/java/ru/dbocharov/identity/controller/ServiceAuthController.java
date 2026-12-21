package ru.dbocharov.identity.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import ru.dbocharov.identity.api.ServiceAuthApi;
import ru.dbocharov.identity.dto.ServiceAuthRequest;
import ru.dbocharov.identity.dto.ServiceAuthResponse;
import ru.dbocharov.identity.security.ServiceTokenProvider;

@RestController
@RequiredArgsConstructor
public class ServiceAuthController implements ServiceAuthApi {
    private final ServiceTokenProvider serviceTokenProvider;

    @Override
    public ResponseEntity<ServiceAuthResponse> issueServiceToken(ServiceAuthRequest serviceAuthRequest) {
        return ResponseEntity.ok(serviceTokenProvider.auth(serviceAuthRequest));
    }
}
