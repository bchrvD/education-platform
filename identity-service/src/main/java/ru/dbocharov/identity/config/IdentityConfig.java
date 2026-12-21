package ru.dbocharov.identity.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import ru.dbocharov.identity.security.ServiceAuthProperties;

@Configuration
@EnableConfigurationProperties({
        AdminBootstrapProperties.class,
        ServiceAuthProperties.class
})
public class IdentityConfig {

    @Bean
    public PasswordEncoder passwordEncoder(){
        return new BCryptPasswordEncoder();
    }

}
