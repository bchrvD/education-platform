package ru.dbocharov.identity.service;

import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.dbocharov.identity.dto.ChangeEnabledRequest;
import ru.dbocharov.identity.dto.ChangePasswordRequest;
import ru.dbocharov.identity.dto.RegisterRequest;
import ru.dbocharov.identity.dto.UserResponse;
import ru.dbocharov.identity.entity.RefreshSession;
import ru.dbocharov.identity.entity.Role;
import ru.dbocharov.identity.entity.User;
import ru.dbocharov.identity.exception.EmailAlreadyTakenException;
import ru.dbocharov.identity.exception.InvalidPasswordException;
import ru.dbocharov.identity.exception.UserNotActiveException;
import ru.dbocharov.identity.mapper.Mapper;
import ru.dbocharov.identity.repository.RefreshSessionRepository;
import ru.dbocharov.identity.repository.UserRepository;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserService {
    private final UserRepository userRepository;
    private final RefreshSessionRepository refreshSessionRepository;

    private final PasswordEncoder passwordEncoder;
    private final Mapper<User, UserResponse> mapper;

    @Transactional
    public UserResponse createTeacher(RegisterRequest request) {
        String normalizedEmail = request.email().strip().toLowerCase(Locale.ROOT);
        int passwordBytesSize = request.password().getBytes(StandardCharsets.UTF_8).length;
        if (passwordBytesSize > 72) throw new InvalidPasswordException("Пароль должен занимать не более 72 байт в UTF-8");
        if (userRepository.getByEmail(normalizedEmail).isPresent())
            throw new EmailAlreadyTakenException("Данный email уже занят");
        User user = new User(normalizedEmail, passwordEncoder.encode(request.password()), Role.TEACHER, request.displayName());
        User savedUser = userRepository.saveAndFlush(user);
        return mapper.map(savedUser);
    }

    public List<UserResponse> getAllUsers(Pageable pageable) {
        return userRepository.findAll(pageable).stream().map(mapper::map).toList();
    }

    @Transactional
    public UserResponse changeUserEnabledById(UUID id, ChangeEnabledRequest changeEnabledRequest) {
        User user = userRepository.findById(id).orElseThrow(() ->
                new EntityNotFoundException("user %s does not exist".formatted(id.toString())));
        user.setEnabled(changeEnabledRequest.enabled());
        if (!user.isEnabled()) {
            List<RefreshSession> sessions = refreshSessionRepository.findByUser(user);
            Instant now = Instant.now();
            for (RefreshSession s : sessions) {
                s.revoke(now);
            }
        }
        return mapper.map(userRepository.save(user));
    }

    @Transactional
    public void changePassword(UUID uuid, ChangePasswordRequest request) {
        User user = userRepository.findById(uuid).orElseThrow(() -> new EntityNotFoundException("Пользователь не найден"));
        if (!user.isEnabled()) throw new UserNotActiveException("Пользователь заблокирован");
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash()))
            throw new InvalidPasswordException("Неверный пароль");
        int passwordBytesSize = request.newPassword().getBytes(StandardCharsets.UTF_8).length;
        if (passwordBytesSize > 72) throw new InvalidPasswordException("Пароль должен занимать не более 72 байт в UTF-8");
        String newPasswordHash = passwordEncoder.encode(request.newPassword());
        user.setPasswordHash(newPasswordHash);
        Instant now = Instant.now();
        for (RefreshSession session : refreshSessionRepository.findByUser(user)){
            session.revoke(now);
        }
        userRepository.save(user);
    }
}

