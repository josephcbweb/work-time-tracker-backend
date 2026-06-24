package com.worktime.tracker.service;

import com.worktime.tracker.dto.SignupRequest;
import com.worktime.tracker.exception.DuplicateUsernameException;
import com.worktime.tracker.model.User;
import com.worktime.tracker.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit tests for UserService registration logic and constraints.
 */
public class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService userService;

    @BeforeEach
    public void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    public void testRegisterUser_Success() {
        SignupRequest request = new SignupRequest("alice", "securepassword123");
        
        when(userRepository.existsByUsername("alice")).thenReturn(false);
        when(passwordEncoder.encode("securepassword123")).thenReturn("$2a$10$hashedPasswordMock");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User u = invocation.getArgument(0);
            u.setId(1L);
            return u;
        });

        User result = userService.registerUser(request);

        assertNotNull(result);
        assertEquals(1L, result.getId());
        assertEquals("alice", result.getUsername());
        assertEquals("$2a$10$hashedPasswordMock", result.getPasswordHash());
        assertNotNull(result.getCreatedAt());
        verify(userRepository, times(1)).save(any(User.class));
    }

    @Test
    public void testRegisterUser_DuplicateUsername_ThrowsDuplicateUsernameException() {
        SignupRequest request = new SignupRequest("alice", "securepassword123");
        
        when(userRepository.existsByUsername("alice")).thenReturn(true);

        DuplicateUsernameException exception = assertThrows(DuplicateUsernameException.class, () -> {
            userService.registerUser(request);
        });

        assertEquals("Username 'alice' is already registered", exception.getMessage());
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    public void testRegisterUser_WeakPassword_ThrowsException() {
        SignupRequest request = new SignupRequest("alice", "abc");

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            userService.registerUser(request);
        });

        assertEquals("Password must be at least 8 characters long", exception.getMessage());
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    public void testRegisterUser_InvalidUsernameFormat_ThrowsException() {
        SignupRequest request = new SignupRequest("alice space", "securepassword123");

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            userService.registerUser(request);
        });

        assertEquals("Username must contain only letters, numbers, underscores, and hyphens", exception.getMessage());
        verify(userRepository, never()).save(any(User.class));
    }
}
