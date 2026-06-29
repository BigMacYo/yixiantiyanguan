package com.example.yxtyg.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

/** Login response consumed by the Vue app for role-based headers. */
@Data
@AllArgsConstructor
public class LoginResponse {
    private Long userId;
    private String username;
    private String displayName;
    private String role;
}
