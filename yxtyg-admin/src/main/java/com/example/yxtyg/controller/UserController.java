package com.example.yxtyg.controller;

import com.example.yxtyg.domain.UserAccount;
import com.example.yxtyg.dto.ApiResponse;
import com.example.yxtyg.service.UserAccountService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** User and role administration API. */
@RestController
@RequestMapping("/api/users")
public class UserController {
    private final UserAccountService userAccountService;

    /**
     * Creates the user controller.
     *
     * @param userAccountService user service
     */
    public UserController(UserAccountService userAccountService) {
        this.userAccountService = userAccountService;
    }

    /**
     * Lists all users.
     *
     * @return user list
     */
    @GetMapping
    public ApiResponse<List<UserAccount>> listUsers() {
        return ApiResponse.ok(userAccountService.listUsers());
    }

    /**
     * Creates a user.
     *
     * @param user user payload
     * @return saved user
     */
    @PostMapping
    public ApiResponse<UserAccount> createUser(@RequestBody UserAccount user) {
        user.setId(null);
        return ApiResponse.ok(userAccountService.saveUser(user));
    }

    /**
     * Updates a user.
     *
     * @param id user id
     * @param user user payload
     * @return saved user
     */
    @PutMapping("/{id}")
    public ApiResponse<UserAccount> updateUser(@PathVariable Long id, @RequestBody UserAccount user) {
        user.setId(id);
        return ApiResponse.ok(userAccountService.saveUser(user));
    }

    /**
     * Enables or disables a user.
     *
     * @param id user id
     * @param enabled enabled flag
     * @return updated user
     */
    @PutMapping("/{id}/enabled")
    public ApiResponse<UserAccount> updateEnabled(@PathVariable Long id, @RequestParam boolean enabled) {
        return ApiResponse.ok(userAccountService.updateEnabled(id, enabled));
    }
}
