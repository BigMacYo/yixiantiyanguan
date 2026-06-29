package com.example.yxtyg.controller;

import com.example.yxtyg.dto.ApiResponse;
import com.example.yxtyg.dto.LoginRequest;
import com.example.yxtyg.dto.LoginResponse;
import com.example.yxtyg.service.UserAccountService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Authentication API for the homework platform. */
@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final UserAccountService userAccountService;

    /**
     * Creates the authentication controller.
     *
     * @param userAccountService user service
     */
    public AuthController(UserAccountService userAccountService) {
        this.userAccountService = userAccountService;
    }

    /**
     * Logs in with a local demo account.
     *
     * @param request login request
     * @return user role payload
     */
    @PostMapping("/login")
    public ApiResponse<LoginResponse> login(@RequestBody LoginRequest request) {
        return ApiResponse.ok(userAccountService.login(request));
    }
}
