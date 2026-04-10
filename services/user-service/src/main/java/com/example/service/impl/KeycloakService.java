package com.example.service.impl;

import com.example.config.KeycloakProperties;
import com.example.domain.UserRole;
import com.example.exception.KeycloakException;
import com.example.payload.dto.KeycloakClientDto;
import com.example.mapper.UserMapper;
import com.example.payload.dto.KeycloakRoleDto;
import com.example.payload.dto.KeycloakUserDto;
import com.example.payload.dto.SignupDto;
import com.example.payload.request.CreateUserRequest;
import com.example.payload.request.CredentialRequest;
import com.example.payload.response.TokenResponse;
import com.example.payload.response.UserInfoResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class KeycloakService {

    private final KeycloakProperties keycloakProperties;
    private final RestTemplate restTemplate;

    // Tạo user trên Keycloak

    public void createUser(SignupDto signupDto) {
        final String accessToken = obtainAdminAccessToken();

        CredentialRequest credential = new CredentialRequest();
        credential.setTemporary(false);
        credential.setType("password");
        credential.setValue(signupDto.getPassword());

        CreateUserRequest createUserRequest = new CreateUserRequest();
        createUserRequest.setUsername(signupDto.getEmail());
        createUserRequest.setEmail(signupDto.getEmail());
        createUserRequest.setEnabled(true);
        createUserRequest.setFirstName(signupDto.getFirstName());
        createUserRequest.setLastName(signupDto.getLastName());
        createUserRequest.getCredentials().add(credential);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(accessToken);

        RequestEntity<CreateUserRequest> requestEntity = new RequestEntity<>(
            createUserRequest, headers, HttpMethod.POST,
            URI.create(keycloakProperties.getAdminApi()));

        try {
            ResponseEntity<String> response = restTemplate.exchange(requestEntity, String.class);

            if (!response.getStatusCode().equals(HttpStatus.CREATED)) {
                log.error("Keycloak trả về status không mong đợi khi tạo user: {}", response.getStatusCode());
                throw new KeycloakException(
                    "Không thể tạo tài khoản, vui lòng thử lại.",
                    HttpStatus.INTERNAL_SERVER_ERROR);
            }

            log.info("Tạo user Keycloak thành công: {}", signupDto.getEmail());

            // Gán role cho user vừa tạo
            String clientDbId = resolveClientDbId(accessToken);
            KeycloakUserDto createdUser = fetchFirstUserByUsername(signupDto.getEmail(), accessToken);
            KeycloakRoleDto role = getRoleByName(clientDbId, accessToken, signupDto.getRole());
            assignRoleToUser(createdUser.getId(), clientDbId, List.of(role), accessToken);

        } catch (HttpClientErrorException ex) {
            // Keycloak trả 409 khi email/username đã tồn tại
            if (ex.getStatusCode() == HttpStatus.CONFLICT) {
                throw new KeycloakException(
                    "Email '" + signupDto.getEmail() + "' đã được đăng ký.",
                    HttpStatus.CONFLICT, ex);
            }
            log.error("Lỗi khi tạo user trên Keycloak: {}", ex.getResponseBodyAsString());
            throw new KeycloakException(
                "Tạo tài khoản thất bại: " + ex.getStatusText(),
                HttpStatus.valueOf(ex.getStatusCode().value()), ex);
        }
    }

    // Lấy token (login / refresh)

    public TokenResponse getTokenResponse(String username,
                                          String password,
                                          String grantType,
                                          String refreshToken) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

        MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
        body.add("grant_type", grantType);
        body.add("client_id", keycloakProperties.getClientId());
        body.add("scope", keycloakProperties.getScope());

        if (StringUtils.hasText(keycloakProperties.getClientSecret())) {
            body.add("client_secret", keycloakProperties.getClientSecret());
        }

        if (username != null) body.add("username", username);
        if (password != null) body.add("password", password);
        if (refreshToken != null) body.add("refresh_token", refreshToken);

        RequestEntity<MultiValueMap<String, String>> request = new RequestEntity<>(
            body, headers, HttpMethod.POST,
            URI.create(keycloakProperties.getTokenUrl()));

        try {
            ResponseEntity<TokenResponse> response = restTemplate.exchange(request, TokenResponse.class);

            if (response.getStatusCode().equals(HttpStatus.OK) && response.getBody() != null) {
                return response.getBody();
            }
            throw new KeycloakException("Không lấy được access token.", HttpStatus.INTERNAL_SERVER_ERROR);

        } catch (HttpClientErrorException ex) {
            // 401 = sai credentials; 400 = refresh token hết hạn / không hợp lệ
            if (ex.getStatusCode() == HttpStatus.UNAUTHORIZED
                || ex.getStatusCode() == HttpStatus.BAD_REQUEST) {
                throw new KeycloakException(
                    "Email hoặc mật khẩu không đúng.",
                    HttpStatus.UNAUTHORIZED, ex);
            }
            log.error("Lỗi lấy token từ Keycloak: {}", ex.getResponseBodyAsString());
            throw new KeycloakException(
                "Lỗi xác thực: " + ex.getStatusText(),
                HttpStatus.valueOf(ex.getStatusCode().value()), ex);
        }
    }

    // Lấy thông tin user theo JWT token (userinfo endpoint)

    public KeycloakUserDto fetchUserByJwtToken(String jwtToken) {
        // Cắt bỏ prefix "Bearer " nếu có
        String token = jwtToken.startsWith("Bearer ") ? jwtToken.substring(7) : jwtToken;

        String url = keycloakProperties.getBaseUrl()
            + "/realms/" + keycloakProperties.getRealm()
            + "/protocol/openid-connect/userinfo";

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);

        RequestEntity<Void> request = new RequestEntity<>(
            headers, HttpMethod.GET, URI.create(url));

        try {
            ResponseEntity<UserInfoResponse> response = restTemplate.exchange(request, UserInfoResponse.class);

            if (response.getBody() == null) {
                throw new KeycloakException("Không lấy được thông tin user từ token.", HttpStatus.UNAUTHORIZED);
            }
            return UserMapper.mapToKeycloakUserDto(response.getBody());

        } catch (HttpClientErrorException ex) {
            log.warn("Token không hợp lệ hoặc đã hết hạn: {}", ex.getStatusCode());
            throw new KeycloakException("Token không hợp lệ hoặc đã hết hạn.", HttpStatus.UNAUTHORIZED, ex);
        }
    }

    // Internal helpers

    private String obtainAdminAccessToken() {
        return getTokenResponse(
            keycloakProperties.getUsername(),
            keycloakProperties.getPassword(),
            keycloakProperties.getGrantType(),
            null
        ).getAccessToken();
    }

    public KeycloakRoleDto getRoleByName(String clientId, String token, UserRole role) {
        String url = keycloakProperties.getBaseUrl()
            + "/admin/realms/" + keycloakProperties.getRealm()
            + "/clients/" + clientId + "/roles/" + role;

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(token);

        RequestEntity<Void> request = new RequestEntity<>(
            headers, HttpMethod.GET, URI.create(url));

        try {
            ResponseEntity<KeycloakRoleDto> response = restTemplate.exchange(request, KeycloakRoleDto.class);
            if (response.getBody() == null) {
                throw new KeycloakException("Không tìm thấy role: " + role, HttpStatus.NOT_FOUND);
            }
            return response.getBody();
        } catch (HttpClientErrorException ex) {
            throw new KeycloakException(
                "Không tìm thấy role '" + role + "' trên Keycloak.",
                HttpStatus.NOT_FOUND, ex);
        }
    }

    public KeycloakUserDto fetchFirstUserByUsername(String username, String token) {
        String url = keycloakProperties.getBaseUrl()
            + "/admin/realms/" + keycloakProperties.getRealm()
            + "/users?username=" + username;

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(token);

        RequestEntity<Void> request = new RequestEntity<>(
            headers, HttpMethod.GET, URI.create(url));

        ResponseEntity<KeycloakUserDto[]> response = restTemplate.exchange(request, KeycloakUserDto[].class);
        KeycloakUserDto[] users = response.getBody();

        if (users != null && users.length > 0) {
            return users[0];
        }
        throw new KeycloakException(
            "Không tìm thấy user '" + username + "' trên Keycloak.",
            HttpStatus.NOT_FOUND);
    }

    public KeycloakUserDto fetchFirstUserByEmail(String email, String token) {
        String url = keycloakProperties.getBaseUrl()
            + "/admin/realms/" + keycloakProperties.getRealm()
            + "/users?email=" + email;

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(token);

        RequestEntity<Void> request = new RequestEntity<>(
            headers, HttpMethod.GET, URI.create(url));

        ResponseEntity<KeycloakUserDto[]> response = restTemplate.exchange(request, KeycloakUserDto[].class);
        KeycloakUserDto[] users = response.getBody();

        if (users != null && users.length > 0) {
            return users[0];
        }
        throw new KeycloakException(
            "KhÃ´ng tÃ¬m tháº¥y user vá»›i email '" + email + "' trÃªn Keycloak.",
            HttpStatus.NOT_FOUND);
    }

    public void assignRoleToExistingUser(String usernameOrEmail, UserRole role) {
        final String accessToken = obtainAdminAccessToken();

        KeycloakUserDto keycloakUser;
        try {
            keycloakUser = fetchFirstUserByUsername(usernameOrEmail, accessToken);
        } catch (KeycloakException ex) {
            keycloakUser = fetchFirstUserByEmail(usernameOrEmail, accessToken);
        }

        String clientDbId = resolveClientDbId(accessToken);
        KeycloakRoleDto roleDto = getRoleByName(clientDbId, accessToken, role);
        assignRoleToUser(keycloakUser.getId(), clientDbId, List.of(roleDto), accessToken);
    }

    private String resolveClientDbId(String token) {
        String url = keycloakProperties.getBaseUrl()
            + "/admin/realms/" + keycloakProperties.getRealm()
            + "/clients?clientId=" + keycloakProperties.getClientId();

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(token);

        RequestEntity<Void> request = new RequestEntity<>(
            headers, HttpMethod.GET, URI.create(url));

        ResponseEntity<KeycloakClientDto[]> response = restTemplate.exchange(request, KeycloakClientDto[].class);
        KeycloakClientDto[] clients = response.getBody();

        if (clients != null) {
            for (KeycloakClientDto client : clients) {
                if (client != null && keycloakProperties.getClientId().equals(client.getClientId())) {
                    return client.getId();
                }
            }
        }

        throw new KeycloakException(
            "Khong tim thay client '" + keycloakProperties.getClientId() + "' tren Keycloak.",
            HttpStatus.NOT_FOUND);
    }

    public void assignRoleToUser(String userId, String clientId,
                                 List<KeycloakRoleDto> roles, String token) {
        String url = keycloakProperties.getBaseUrl()
            + "/admin/realms/" + keycloakProperties.getRealm()
            + "/users/" + userId + "/role-mappings/clients/" + clientId;

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(token);

        RequestEntity<List<KeycloakRoleDto>> request = new RequestEntity<>(
            roles, headers, HttpMethod.POST, URI.create(url));

        try {
            restTemplate.exchange(request, String.class);
            log.info("Gán role thành công cho user {}", userId);
        } catch (HttpClientErrorException ex) {
            log.error("Lỗi khi gán role cho user {}: {}", userId, ex.getResponseBodyAsString());
            throw new KeycloakException(
                "Không thể gán role cho user: " + ex.getStatusText(),
                HttpStatus.valueOf(ex.getStatusCode().value()), ex);
        }
    }
}
