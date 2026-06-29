package com.example.yxtyg.dto;

import lombok.Data;

/** Login request for the lightweight homework authentication flow. */
@Data
public class LoginRequest {
    private String username;
    private String password;
}
