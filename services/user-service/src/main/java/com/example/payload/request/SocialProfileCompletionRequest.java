package com.example.payload.request;

import com.example.domain.UserRole;
import lombok.Data;

@Data
public class SocialProfileCompletionRequest {
    private String fullName;
    private String phone;
    private UserRole role;
}
