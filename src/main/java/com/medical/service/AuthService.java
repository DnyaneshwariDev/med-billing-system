package com.medical.service;

import java.util.Optional;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.medical.entity.User;
import com.medical.repository.UserRepository;

@Service
public class AuthService {

    @Autowired
    private UserRepository repository;

    private final PasswordEncoder passwordEncoder;

    public AuthService(PasswordEncoder passwordEncoder) {
        this.passwordEncoder = passwordEncoder;
    }

    public String encodePassword(String rawPassword) {
        return passwordEncoder.encode(rawPassword);
    }

    /** Upgrade legacy plaintext credentials once the application has connected to the database. */
    @EventListener(ApplicationReadyEvent.class)
    public void migratePlaintextPasswords() {
        List<User> users = repository.findAll();
        boolean changed = false;

        for (User user : users) {
            String storedPassword = user.getPassword();
            if (storedPassword != null && !isBcryptHash(storedPassword)) {
                user.setPassword(passwordEncoder.encode(storedPassword));
                changed = true;
            }
        }

        if (changed) {
            repository.saveAll(users);
        }
    }

    public boolean login(String username,String password){

        Optional<User> user =
                repository.findByUsername(username);

        if(user.isPresent()){

            return verifyAndUpgradePassword(user.get(), password);

        }

        return false;

    }

    public String dnyanailogin(String username, String password, String agent) {

        Optional<User> userOptional =
                repository.findByUsername(username);

        // Username does not exist
        if (userOptional.isEmpty()) {
            return "USERNAME_NOT_FOUND";
        }

        User user = userOptional.get();

        // Password incorrect
        if (!verifyAndUpgradePassword(user, password)) {
            return "INVALID_PASSWORD";
        }

        // Agent validation
        String allowedAgents = user.getAllowedAgents();

        if (allowedAgents == null || allowedAgents.trim().isEmpty()) {
            return "NO_AGENT_ASSIGNED";
        }

        if (agent == null || agent.trim().isEmpty()) {
            return "AGENT_NOT_ALLOWED";
        }

        boolean agentAllowed = false;

        String[] agents = allowedAgents.split(",");

        for (String allowedAgent : agents) {

            if (allowedAgent.trim()
                    .equalsIgnoreCase(agent.trim())) {

                agentAllowed = true;
                break;
            }
        }

        if (!agentAllowed) {
            return "AGENT_NOT_ALLOWED";
        }

        return "LOGIN_SUCCESS";
    }

    private boolean verifyAndUpgradePassword(User user, String rawPassword) {
        if (rawPassword == null || user.getPassword() == null) {
            return false;
        }

        String storedPassword = user.getPassword();
        boolean matches;
        if (isBcryptHash(storedPassword)) {
            matches = passwordEncoder.matches(rawPassword, storedPassword);
        } else {
            // Keep existing plaintext accounts usable, then replace their stored value.
            matches = storedPassword.equals(rawPassword);
            if (matches) {
                user.setPassword(passwordEncoder.encode(rawPassword));
                repository.save(user);
            }
        }
        return matches;
    }

    private boolean isBcryptHash(String value) {
        return value.startsWith("$2a$")
                || value.startsWith("$2b$")
                || value.startsWith("$2y$");
    }
}
