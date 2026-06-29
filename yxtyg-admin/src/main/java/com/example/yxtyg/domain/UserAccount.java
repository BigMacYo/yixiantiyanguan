package com.example.yxtyg.domain;

import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

/** User account and role record for RBAC demo flows. */
@Data
@TableName("user_account")
public class UserAccount {
    private Long id;
    private String username;
    private String password;
    private String displayName;
    private String role;
    private Boolean enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
