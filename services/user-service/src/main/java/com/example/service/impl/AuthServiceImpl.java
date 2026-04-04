package com.example.service.impl;

import com.example.model.User;
import com.example.payload.dto.LoginDto;
import com.example.payload.dto.KeycloakUserDto;
import com.example.payload.dto.SignupDto;
import com.example.payload.request.SocialProfileCompletionRequest;
import com.example.payload.response.AuthResponse;
import com.example.payload.response.TokenResponse;
import com.example.repository.UserRepository;
import com.example.service.AuthService;
import com.example.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {
    private final UserService userService;
    private final KeycloakService keycloakService;
    private final UserRepository userRepository;

    @Override
    public AuthResponse login(LoginDto loginDto) {
        TokenResponse tokenResponse = keycloakService.getTokenResponse(
            loginDto.getEmail(),
            loginDto.getPassword(),
            "password",
            null);

        AuthResponse authResponse = new AuthResponse();
        authResponse.setRefreshToken(tokenResponse.getRefreshToken());
        authResponse.setJwt(tokenResponse.getAccessToken());
        User user = userRepository.findFirstByEmailIgnoreCaseOrderByIdDesc(loginDto.getEmail()).orElse(null);
        if (user != null) {
            authResponse.setRole(user.getRole());
        }
        authResponse.setMessage("Login Succeed!");
        return authResponse;
    }

    @Override
    public AuthResponse signup(SignupDto signupDto) {
        keycloakService.createUser(signupDto);

        User user = new User();
        user.setPassword(signupDto.getPassword());
        user.setEmail(signupDto.getEmail());
        user.setRole(signupDto.getRole());
        user.setFullName(signupDto.getFirstName() + " " + signupDto.getLastName());

        userService.createUser(user);

        TokenResponse tokenResponse = keycloakService.getTokenResponse(
            signupDto.getEmail(),
            signupDto.getPassword(),
            "password",
            null);

        AuthResponse authResponse = new AuthResponse();
        authResponse.setRefreshToken(tokenResponse.getRefreshToken());
        authResponse.setJwt(tokenResponse.getAccessToken());
        authResponse.setRole(user.getRole());
        authResponse.setMessage("Registration Succeed!");

        return authResponse;
    }

    @Override
    public AuthResponse getAccessTokenFromRefreshToken(String refreshToken) {
        TokenResponse tokenResponse = keycloakService.getTokenResponse(
            null,
            null,
            "refresh_token",
            refreshToken);

        AuthResponse authResponse = new AuthResponse();
        authResponse.setRefreshToken(tokenResponse.getRefreshToken());
        authResponse.setJwt(tokenResponse.getAccessToken());
        authResponse.setMessage("Access Token Received!");
        return authResponse;
    }

    @Override
    public User completeSocialProfile(String jwtToken, SocialProfileCompletionRequest request) {
        KeycloakUserDto keycloakUser = keycloakService.fetchUserByJwtToken(jwtToken);
        String email = keycloakUser.getEmail() == null ? null : keycloakUser.getEmail().toLowerCase();

        User user = userRepository.findFirstByEmailIgnoreCaseOrderByIdDesc(email).orElse(null);
        if (user == null) {
            user = new User();
            user.setPassword("SOCIAL_LOGIN_" + UUID.randomUUID());
            user.setEmail(email);
        }

        user.setFullName(resolveFullName(request.getFullName(), keycloakUser));
        user.setPhone(request.getPhone());
        user.setRole(request.getRole());

        User savedUser = userRepository.save(user);
        keycloakService.assignRoleToExistingUser(
            keycloakUser.getUsername() != null ? keycloakUser.getUsername() : email,
            request.getRole()
        );

        return savedUser;
    }

    private String resolveFullName(String requestedFullName, KeycloakUserDto keycloakUser) {
        if (requestedFullName != null && !requestedFullName.isBlank()) {
            return requestedFullName;
        }

        String keycloakFullName = ((keycloakUser.getFirstName() == null ? "" : keycloakUser.getFirstName()) + " "
            + (keycloakUser.getLastName() == null ? "" : keycloakUser.getLastName())).trim();

        if (!keycloakFullName.isBlank()) {
            return keycloakFullName;
        }

        if (keycloakUser.getUsername() != null && !keycloakUser.getUsername().isBlank()) {
            return keycloakUser.getUsername();
        }

        return "SalonHub User";
    }
}
