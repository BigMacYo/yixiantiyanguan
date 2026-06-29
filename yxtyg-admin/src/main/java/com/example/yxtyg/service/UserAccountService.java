package com.example.yxtyg.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.yxtyg.domain.RoleType;
import com.example.yxtyg.domain.UserAccount;
import com.example.yxtyg.dto.LoginRequest;
import com.example.yxtyg.dto.LoginResponse;
import com.example.yxtyg.mapper.UserAccountMapper;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/** Handles user lookup, login, and basic role administration. */
@Service
public class UserAccountService {
    private final UserAccountMapper userAccountMapper;

    /**
     * Creates the user service.
     *
     * @param userAccountMapper user mapper
     */
    public UserAccountService(UserAccountMapper userAccountMapper) {
        this.userAccountMapper = userAccountMapper;
    }

    /**
     * Authenticates a local homework user.
     *
     * @param request username and password
     * @return login response with role information
     */
    public LoginResponse login(LoginRequest request) {
        if (request == null || !StringUtils.hasText(request.getUsername())) {
            throw new BusinessException("用户名不能为空");
        }
        UserAccount user = userAccountMapper.selectOne(new LambdaQueryWrapper<UserAccount>()
                .eq(UserAccount::getUsername, request.getUsername()));
        if (user == null || !user.getPassword().equals(request.getPassword())) {
            throw new BusinessException("用户名或密码错误");
        }
        if (!Boolean.TRUE.equals(user.getEnabled())) {
            throw new BusinessException("账号已禁用");
        }
        return new LoginResponse(user.getId(), user.getUsername(), user.getDisplayName(), user.getRole());
    }

    /**
     * Lists all users for administrator screens.
     *
     * @return users ordered by id
     */
    public List<UserAccount> listUsers() {
        return userAccountMapper.selectList(new LambdaQueryWrapper<UserAccount>()
                .orderByAsc(UserAccount::getId));
    }

    /**
     * Loads a user or raises a readable business error.
     *
     * @param userId user id
     * @return user entity
     */
    public UserAccount requireUser(Long userId) {
        UserAccount user = userAccountMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException("用户不存在：" + userId);
        }
        return user;
    }

    /**
     * Loads a product manager by id.
     *
     * @param userId product manager id
     * @return product manager entity
     */
    public UserAccount requireProductManager(Long userId) {
        UserAccount user = requireUser(userId);
        if (!RoleType.PRODUCT_MANAGER.equals(user.getRole())) {
            throw new BusinessException("用户不是产品经理：" + user.getDisplayName());
        }
        return user;
    }

    /**
     * Finds a product manager by username or display name during Excel import.
     *
     * @param text username or display name
     * @return matched product manager, or null if not found
     */
    public UserAccount findProductManager(String text) {
        if (!StringUtils.hasText(text)) {
            return null;
        }
        return userAccountMapper.selectOne(new LambdaQueryWrapper<UserAccount>()
                .eq(UserAccount::getRole, RoleType.PRODUCT_MANAGER)
                .and(wrapper -> wrapper.eq(UserAccount::getUsername, text)
                        .or()
                        .eq(UserAccount::getDisplayName, text)));
    }

    /**
     * Saves an account for system administrator demo flows.
     *
     * @param user account entity
     * @return saved account
     */
    public UserAccount saveUser(UserAccount user) {
        validateUser(user);
        if (user.getId() == null) {
            userAccountMapper.insert(user);
        } else {
            userAccountMapper.updateById(user);
        }
        return user;
    }

    /**
     * Enables or disables one account.
     *
     * @param userId target user id
     * @param enabled enabled flag
     * @return updated user
     */
    public UserAccount updateEnabled(Long userId, boolean enabled) {
        UserAccount user = requireUser(userId);
        user.setEnabled(enabled);
        userAccountMapper.updateById(user);
        return user;
    }

    private void validateUser(UserAccount user) {
        if (user == null || !StringUtils.hasText(user.getUsername())) {
            throw new BusinessException("用户名不能为空");
        }
        if (!StringUtils.hasText(user.getPassword())) {
            throw new BusinessException("密码不能为空");
        }
        if (!StringUtils.hasText(user.getDisplayName())) {
            throw new BusinessException("姓名不能为空");
        }
        if (!StringUtils.hasText(user.getRole())) {
            throw new BusinessException("角色不能为空");
        }
        if (user.getEnabled() == null) {
            user.setEnabled(Boolean.TRUE);
        }
    }
}
