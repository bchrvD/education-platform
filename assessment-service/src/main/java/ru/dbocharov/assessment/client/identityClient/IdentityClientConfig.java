package ru.dbocharov.assessment.client.identityClient;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;

@Configuration
@RequiredArgsConstructor
@EnableConfigurationProperties(IdentityClientProperties.class)
public class IdentityClientConfig {

    private final IdentityClientProperties identityClientProperties;

    @Bean
    public RestClient identityRestClient(RestClient.Builder builder){
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(identityClientProperties.connectTimeout())
                .build();
        JdkClientHttpRequestFactory requestFactory =
                new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(identityClientProperties.readTimeout());

        return builder
                .baseUrl(identityClientProperties.url())
                .requestFactory(requestFactory)
                .build();
    }
}
