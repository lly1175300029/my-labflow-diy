package com.mylabflow.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mylabflow.common.BusinessException;
import com.mylabflow.common.PageResult;
import com.mylabflow.common.TimeProvider;
import com.mylabflow.dto.LoginRequest;
import com.mylabflow.dto.ResetPasswordRequest;
import com.mylabflow.dto.UserAddRequest;
import com.mylabflow.dto.UserUpdateRequest;
import com.mylabflow.entity.User;
import com.mylabflow.mapper.UserMapper;
import com.mylabflow.security.JwtService;
import com.mylabflow.vo.LoginVO;
import com.mylabflow.vo.UserVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final TimeProvider timeProvider;

    public LoginVO login(LoginRequest request) {
        String username = request.getUsername().trim();
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getUsername, username));

        if (user == null) {
            throw new BusinessException(401, "账号不存在");
        }
        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new BusinessException(401, "密码错误");
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw new BusinessException(401, "账号已被禁用，请联系管理员");
        }

        String token = jwtService.createToken(user.getId(), user.getUsername(), user.getRole());
        return LoginVO.builder()
                .token(token)
                .tokenType("Bearer")
                .expiresIn(jwtService.getExpireSeconds())
                .user(toVO(user))
                .build();
    }

    public UserVO info(Long userId) {
        return toVO(requireUser(userId));
    }

    public PageResult<UserVO> list(int pageNum, int pageSize, String keyword, Integer role, Integer status) {
        int safePageNum = Math.max(pageNum, 1);
        int safePageSize = Math.min(Math.max(pageSize, 1), 100);

        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            String like = keyword.trim();
            wrapper.and(w -> w.like(User::getUsername, like).or().like(User::getRealName, like));
        }
        if (role != null) {
            wrapper.eq(User::getRole, role);
        }
        if (status != null) {
            wrapper.eq(User::getStatus, status);
        }
        wrapper.orderByDesc(User::getCreateTime).orderByDesc(User::getId);

        Page<User> page = userMapper.selectPage(new Page<>(safePageNum, safePageSize), wrapper);
        List<UserVO> records = page.getRecords().stream().map(this::toVO).toList();
        return new PageResult<>(records, page.getTotal(), safePageNum, safePageSize);
    }

    @Transactional
    public UserVO add(UserAddRequest request) {
        String username = request.getUsername().trim();
        long exists = userMapper.selectCount(new LambdaQueryWrapper<User>().eq(User::getUsername, username));
        if (exists > 0) {
            throw new BusinessException(409, "该账号已存在，请更换账号");
        }

        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRealName(request.getRealName().trim());
        user.setRole(0);
        user.setStatus(1);
        user.setCreateTime(timeProvider.now());
        userMapper.insert(user);
        return info(user.getId());
    }

    @Transactional
    public UserVO update(Long currentUserId, UserUpdateRequest request) {
        User target = requireUser(request.getId());

        if (target.getStatus() != null && target.getStatus() == 1 && request.getStatus() == 0) {
            if (target.getId().equals(currentUserId)) {
                throw new BusinessException(400, "不能禁用当前登录账号");
            }
            if (target.getRole() != null && target.getRole() == 1) {
                long otherAdmins = userMapper.selectCount(new LambdaQueryWrapper<User>()
                        .eq(User::getRole, 1)
                        .eq(User::getStatus, 1)
                        .ne(User::getId, target.getId()));
                if (otherAdmins == 0) {
                    throw new BusinessException(400, "系统至少需要保留一名启用中的管理员");
                }
            }
        }

        target.setRealName(request.getRealName().trim());
        target.setStatus(request.getStatus());
        userMapper.updateById(target);
        return toVO(target);
    }

    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        User target = requireUser(request.getId());
        target.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userMapper.updateById(target);
    }

    private User requireUser(Long id) {
        User user = id == null ? null : userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        return user;
    }

    private UserVO toVO(User user) {
        return UserVO.builder()
                .id(user.getId())
                .username(user.getUsername())
                .realName(user.getRealName())
                .role(user.getRole())
                .status(user.getStatus())
                .createTime(user.getCreateTime())
                .build();
    }
}