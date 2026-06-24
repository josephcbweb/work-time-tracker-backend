package com.worktime.tracker.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.worktime.tracker.dto.SignupRequest;
import com.worktime.tracker.exception.DuplicateUsernameException;
import com.worktime.tracker.model.User;
import com.worktime.tracker.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Controller-level integration tests for AuthController sign-up HTTP requests and error handling.
 */
@WebMvcTest(AuthController.class)
@AutoConfigureMockMvc(addFilters = false) // Disable security filters to isolate endpoint test logic
public class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private UserService userService;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    public void testSignup_Success() throws Exception {
        SignupRequest request = new SignupRequest("alice", "securepassword123");
        User mockUser = new User(1L, "alice", "$2a$10$hashedPassword", Instant.now());
        
        when(userService.registerUser(any(SignupRequest.class))).thenReturn(mockUser);

        mockMvc.perform(post("/api/auth/signup")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.username").value("alice"))
                .andExpect(jsonPath("$.createdAt").exists());
    }

    @Test
    public void testSignup_ValidationFailure_BlankUsername() throws Exception {
        SignupRequest request = new SignupRequest("", "securepassword123");

        mockMvc.perform(post("/api/auth/signup")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    public void testSignup_ValidationFailure_WeakPassword() throws Exception {
        SignupRequest request = new SignupRequest("alice", "abc");

        mockMvc.perform(post("/api/auth/signup")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    public void testSignup_DuplicateUsername_ThrowsDuplicateException() throws Exception {
        SignupRequest request = new SignupRequest("alice", "securepassword123");

        when(userService.registerUser(any(SignupRequest.class)))
                .thenThrow(new DuplicateUsernameException("Username 'alice' is already registered"));

        mockMvc.perform(post("/api/auth/signup")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Username 'alice' is already registered"));
    }
}
