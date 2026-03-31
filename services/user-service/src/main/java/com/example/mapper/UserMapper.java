package com.example.mapper;

import com.example.payload.dto.KeycloakUserDto;
import com.example.payload.response.UserInfoResponse;

public class UserMapper {
    public static KeycloakUserDto mapToKeycloakUserDto(UserInfoResponse userInfoResponse) {
        KeycloakUserDto keycloakUserDto = new KeycloakUserDto();
        keycloakUserDto.setFirstName(userInfoResponse.getFirstName());
        keycloakUserDto.setLastName(userInfoResponse.getLastName());
        keycloakUserDto.setEmail(userInfoResponse.getEmail());
        keycloakUserDto.setUsername(userInfoResponse.getUsername());
        return keycloakUserDto;
    }
}
