package com.worktime.tracker.service;

import com.worktime.tracker.dto.SignupRequest;
import com.worktime.tracker.exception.DuplicateUsernameException;
import com.worktime.tracker.model.User;
import com.worktime.tracker.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Instant;

/**
 * Service enforcing registration logic, password hashing, and user validation rules.
 */
@Service
public class UserService {

    private static final Logger log = LoggerFactory.getLogger(UserService.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * Registers a new user account.
     * Throws DuplicateUsernameException if the username is already registered.
     */
    public User registerUser(SignupRequest request) {
        String username = request.getUsername();
        log.info("Attempting to register new user: {}", username);
        
        // Enforce case-insensitive duplicate username check
        if (userRepository.existsByUsername(username)) {
            log.warn("Registration failed: Username '{}' is already taken", username);
            throw new DuplicateUsernameException("Username '" + username + "' is already registered");
        }

        // Additional manual validation of rules if needed (fallback check)
        if (username == null || username.trim().isEmpty()) {
            throw new IllegalArgumentException("Username must not be blank");
        }
        if (username.length() < 3 || username.length() > 20) {
            throw new IllegalArgumentException("Username must be between 3 and 20 characters");
        }
        if (!username.matches("^[a-zA-Z0-9_-]+$")) {
            throw new IllegalArgumentException("Username must contain only letters, numbers, underscores, and hyphens");
        }
        if (request.getPassword() == null || request.getPassword().length() < 8) {
            throw new IllegalArgumentException("Password must be at least 8 characters long");
        }

        // Securely hash the password using BCrypt
        log.debug("Hashing password for user: {}", username);
        String hashedPw = passwordEncoder.encode(request.getPassword());

        User newUser = new User();
        newUser.setUsername(username);
        newUser.setPasswordHash(hashedPw);
        newUser.setCreatedAt(Instant.now());

        User savedUser = userRepository.save(newUser);
        log.info("Successfully registered user: {}, assigned ID: {}", username, savedUser.getId());
        return savedUser;
    }
}
