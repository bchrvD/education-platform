package ru.dbocharov.identity.bootstrap;

import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import ru.dbocharov.identity.config.AdminBootstrapProperties;
import ru.dbocharov.identity.dto.RegisterRequest;
import ru.dbocharov.identity.entity.Role;
import ru.dbocharov.identity.entity.User;
import ru.dbocharov.identity.repository.UserRepository;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Optional;

@Component
@RequiredArgsConstructor
@ConditionalOnProperty(
        prefix = "bootstrap.admin",
        name = "enabled",
        havingValue = "true")
public class AdminBootstrap implements ApplicationRunner {
    private final AdminBootstrapProperties properties;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final Validator validator;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        String email = properties.email().strip().toLowerCase(Locale.ROOT);
        String name = properties.displayName().strip();
        RegisterRequest registerRequest = new RegisterRequest(email, properties.password(), name);
        if (!validator.validate(registerRequest).isEmpty()) throw new IllegalStateException("Некорректные настройки bootstrap ADMIN");
        if (registerRequest.password().getBytes(StandardCharsets.UTF_8).length > 72) throw new IllegalStateException("Пароль должен занимать не более 72 байт в UTF-8");
        Optional<User> optionalUser = userRepository.findByEmail(email);
        if (optionalUser.isPresent()){
            if (optionalUser.get().getRole().equals(Role.ADMIN)) return;
            else throw new IllegalStateException("email bootstrap занят другим пользователем");
        } else {
            User newUser = new User(email, passwordEncoder.encode(properties.password()), Role.ADMIN, name);
            userRepository.save(newUser);
        }
    }
}
