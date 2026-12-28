package com.mylabflow.controller;

import com.mylabflow.common.ApiResponse;
import com.mylabflow.dto.LabRequest;
import com.mylabflow.dto.LabStatusRequest;
import com.mylabflow.security.RequireRole;
import com.mylabflow.security.UserContext;
import com.mylabflow.service.LabService;
import com.mylabflow.vo.LabVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/lab")
@RequiredArgsConstructor
public class LabController {

    private final LabService labService;

    @GetMapping("/list")
    public ApiResponse<List<LabVO>> list() {
        return ApiResponse.ok(labService.list(UserContext.get()));
    }

    @GetMapping("/{id}")
    public ApiResponse<LabVO> detail(@PathVariable Long id) {
        return ApiResponse.ok(labService.get(id, UserContext.get()));
    }

    @PostMapping("/add")
    @RequireRole(1)
    public ApiResponse<LabVO> add(@Valid @RequestBody LabRequest request) {
        return ApiResponse.ok(labService.add(request));
    }

    @PutMapping("/update")
    @RequireRole(1)
    public ApiResponse<LabVO> update(@Valid @RequestBody LabRequest request) {
        return ApiResponse.ok(labService.update(request));
    }

    @DeleteMapping("/{id}")
    @RequireRole(1)
    public ApiResponse<Void> delete(@PathVariable Long id) {
        labService.delete(id);
        return ApiResponse.ok();
    }

    @PutMapping("/status")
    @RequireRole(1)
    public ApiResponse<LabVO> updateStatus(@Valid @RequestBody LabStatusRequest request) {
        return ApiResponse.ok(labService.updateStatus(request));
    }
}