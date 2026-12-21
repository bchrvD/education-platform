package ru.dbocharov.assessment.client.courseClient;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;

@Configuration
@RequiredArgsConstructor
@EnableConfigurationProperties({CourseClientProperties.class})
public class CourseClientConfig {

    private final CourseClientProperties courseClientProperties;

    @Bean
    public RestClient courseRestClient(RestClient.Builder builder){
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(courseClientProperties.connectTimeout())
                .build();
        JdkClientHttpRequestFactory requestFactory =
                new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(courseClientProperties.readTimeout());

        return builder
                .baseUrl(courseClientProperties.url())
                .requestFactory(requestFactory)
                .build();
    }
}
