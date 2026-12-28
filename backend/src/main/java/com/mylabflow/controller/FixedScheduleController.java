package com.mylabflow.controller;

import com.mylabflow.common.ApiResponse;
import com.mylabflow.dto.FixedScheduleRequest;
import com.mylabflow.security.RequireRole;
import com.mylabflow.service.FixedScheduleService;
import com.mylabflow.vo.FixedScheduleVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/fixedSchedule")
@RequiredArgsConstructor
public class FixedScheduleController {

    private final FixedScheduleService fixedScheduleService;

    @GetMapping("/list")
    public ApiResponse<List<FixedScheduleVO>> list(@RequestParam(required = false) Long labId) {
        return ApiResponse.ok(fixedScheduleService.list(labId));
    }

    @PostMapping("/add")
    @RequireRole(1)
    public ApiResponse<FixedScheduleVO> add(@Valid @RequestBody FixedScheduleRequest request) {
        return ApiResponse.ok(fixedScheduleService.add(request));
    }

    @PutMapping("/update")
    @RequireRole(1)
    public ApiResponse<FixedScheduleVO> update(@Valid @RequestBody FixedScheduleRequest request) {
        return ApiResponse.ok(fixedScheduleService.update(request));
    }

    @DeleteMapping("/{id}")
    @RequireRole(1)
    public ApiResponse<Void> delete(@PathVariable Long id) {
        fixedScheduleService.delete(id);
        return ApiResponse.ok();
    }
}