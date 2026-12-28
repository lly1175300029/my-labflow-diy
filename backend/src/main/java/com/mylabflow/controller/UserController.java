package com.mylabflow.controller;

import com.mylabflow.common.ApiResponse;
import com.mylabflow.common.PageResult;
import com.mylabflow.dto.LoginRequest;
import com.mylabflow.dto.ResetPasswordRequest;
import com.mylabflow.dto.UserAddRequest;
import com.mylabflow.dto.UserUpdateRequest;
import com.mylabflow.security.RequireRole;
import com.mylabflow.security.UserContext;
import com.mylabflow.service.UserService;
import com.mylabflow.vo.LoginVO;
import com.mylabflow.vo.UserVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @PostMapping("/login")
    public ApiResponse<LoginVO> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.ok(userService.login(request));
    }

    @GetMapping("/info")
    public ApiResponse<UserVO> info() {
        return ApiResponse.ok(userService.info(UserContext.get().id()));
    }

    @GetMapping("/list")
    @RequireRole(1)
    public ApiResponse<PageResult<UserVO>> list(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer role,
            @RequestParam(required = false) Integer status) {
        return ApiResponse.ok(userService.list(pageNum, pageSize, keyword, role, status));
    }

    @PostMapping("/add")
    @RequireRole(1)
    public ApiResponse<UserVO> add(@Valid @RequestBody UserAddRequest request) {
        return ApiResponse.ok(userService.add(request));
    }

    @PutMapping("/update")
    @RequireRole(1)
    public ApiResponse<UserVO> update(@Valid @RequestBody UserUpdateRequest request) {
        return ApiResponse.ok(userService.update(UserContext.get().id(), request));
    }

    @PutMapping("/resetPwd")
    @RequireRole(1)
    public ApiResponse<Void> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        userService.resetPassword(request);
        return ApiResponse.ok();
    }
}