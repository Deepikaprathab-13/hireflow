package com.hireflow.service;

import com.hireflow.dto.Dtos.AuthResponse;
import com.hireflow.dto.Dtos.LoginRequest;
import com.hireflow.dto.Dtos.RegisterRequest;
import com.hireflow.exception.ApiException;
import com.hireflow.model.Role;
import com.hireflow.model.User;
import com.hireflow.repository.UserRepository;
import com.hireflow.security.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtService jwtService;

    public AuthService(UserRepository users, PasswordEncoder encoder, JwtService jwtService) {
        this.users = users;
        this.encoder = encoder;
        this.jwtService = jwtService;
    }

    /** Public sign-up always creates a CANDIDATE. HR accounts are created by an admin / seed data. */
    public AuthResponse register(RegisterRequest request) {
        String email = request.email().trim().toLowerCase();
        if (users.existsByEmail(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "This email is already registered");
        }
        User user = users.save(new User(request.name().trim(), email,
                encoder.encode(request.password()), Role.CANDIDATE));
        return toResponse(user);
    }

    public AuthResponse login(LoginRequest request) {
        String email = request.email().trim().toLowerCase();
        User user = users.findByEmail(email)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));
        if (!encoder.matches(request.password(), user.getPassword())) {
            // same message for both cases, so attackers cannot find out which emails exist
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
        }
        return toResponse(user);
    }

    private AuthResponse toResponse(User user) {
        String token = jwtService.generateToken(user.getEmail(), user.getRole().name());
        return new AuthResponse(token, user.getName(), user.getEmail(), user.getRole().name());
    }
}
