package com.medical.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.medical.dto.LoginRequest;
import com.medical.dto.SignupRequest;
import com.medical.entity.User;
import com.medical.repository.UserRepository;
import com.medical.service.AuthService;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Autowired
    private AuthService authService;

    private final UserRepository userRepository;

    public AuthController(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest request) {

        if (!authService.login(request.getUsername(), request.getPassword())) {
            return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .body("Invalid credentials");
        }

        // Login successful
        return ResponseEntity.ok("LOGIN_SUCCESS");
    }

    // =========================
    // LOGIN
    // =========================

    @PostMapping("/dnyanailogin")
    public ResponseEntity<String> dnyanailogin(
            @RequestBody LoginRequest request) {

        String result = authService.dnyanailogin(
                request.getUsername(),
                request.getPassword(),
                request.getAgent()
        );

        switch (result) {

            case "LOGIN_SUCCESS":
                return ResponseEntity.ok("LOGIN_SUCCESS");

            case "USERNAME_NOT_FOUND":
                return ResponseEntity
                        .badRequest()
                        .body("Username not found. Please check your username.");

            case "INVALID_PASSWORD":
                return ResponseEntity
                        .badRequest()
                        .body("Incorrect password. Please enter the correct password.");

            case "AGENT_NOT_ALLOWED":
                return ResponseEntity
                        .badRequest()
                        .body("You are not registered for this Agent. Please login using the Agent selected during Signup.");

            case "NO_AGENT_ASSIGNED":
                return ResponseEntity
                        .badRequest()
                        .body("No Agent is assigned to this account. Please contact the administrator.");

            default:
                return ResponseEntity
                        .badRequest()
                        .body("Login failed. Please try again.");
        }
    }

    // =========================
    // SIGNUP
    // =========================

    @PostMapping("/dnyanaisignup")
    public ResponseEntity<?> signup(
            @RequestBody SignupRequest request) {

        if (request == null
                || isBlank(request.getFullName())
                || isBlank(request.getUsername())
                || isBlank(request.getEmail())
                || isBlank(request.getMobileNumber())
                || isBlank(request.getPassword())) {
            return ResponseEntity
                    .badRequest()
                    .body("Please fill in all required fields.");
        }

        String fullName = request.getFullName().trim();
        String username = request.getUsername().trim();
        String email = request.getEmail().trim();
        String mobileNumber = request.getMobileNumber().trim();

        if (!fullName.matches("[A-Za-z]+(?: [A-Za-z]+)+")) {
            return ResponseEntity.badRequest().body("Please enter a valid full name with at least a first and last name, using only letters and spaces.");
        }
        if (!username.matches("[A-Za-z0-9._-]{3,30}")) {
            return ResponseEntity.badRequest().body("Username must be 3–30 characters and contain only letters, numbers, periods, underscores, or hyphens.");
        }
        if (email.length() > 254 || email.matches(".*\\s.*")
                || !email.matches("^[A-Za-z0-9.!#$%&'*+/=?^_`{|}~-]+@[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?(?:\\.[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?)+$")) {
            return ResponseEntity.badRequest().body("Enter a valid email address.");
        }
        if (!mobileNumber.isEmpty() && !mobileNumber.matches("[6-9].*")) {
            return ResponseEntity.badRequest().body("Please enter a valid mobile number.");
        }
        if (!mobileNumber.matches("[6-9][0-9]{9}")) {
            return ResponseEntity.badRequest().body("Must contain exactly 10 digits.");
        }
        if (request.getPassword().length() < 8) {
            return ResponseEntity.badRequest().body("Password must be at least 8 characters long.");
        }

        // Username already exists
        if (userRepository.existsByUsername(
                username)) {

            return ResponseEntity
                    .badRequest()
                    .body("Username already exists");
        }

        // Agent validation
        if (request.getAllowedAgents() == null
                || request.getAllowedAgents().isEmpty()) {

            return ResponseEntity
                    .badRequest()
                    .body("Please select at least one Agent.");
        }

        User user = new User();

        user.setFullName(fullName);
        user.setUsername(username);
        user.setEmail(email);
        user.setMobileNumber(mobileNumber);
        user.setPassword(authService.encodePassword(request.getPassword()));

        // Save selected agents as comma-separated string
        user.setAllowedAgents(
                String.join(",", request.getAllowedAgents())
        );

        userRepository.save(user);

        return ResponseEntity.ok("SIGNUP_SUCCESS");
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
   
}
