package com.worktime.tracker.controller;

import com.worktime.tracker.dto.SignupRequest;
import com.worktime.tracker.dto.SignupResponse;
import com.worktime.tracker.model.User;
import com.worktime.tracker.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controller exposing authentication endpoints, including user signup.
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserService userService;

    public AuthController(UserService userService) {
        this.userService = userService;
    }

    /**
     * Endpoint to register a new user. Returns 201 Created and the user details upon success.
     */
    @PostMapping("/signup")
    public ResponseEntity<SignupResponse> signup(@Valid @RequestBody SignupRequest request) {
        User registeredUser = userService.registerUser(request);
        
        SignupResponse response = new SignupResponse(
                registeredUser.getId(),
                registeredUser.getUsername(),
                registeredUser.getCreatedAt()
        );
        
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }
}
