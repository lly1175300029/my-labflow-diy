package com.mylabflow.controller;

import com.mylabflow.common.ApiResponse;
import com.mylabflow.common.PageResult;
import com.mylabflow.dto.AuditRequest;
import com.mylabflow.dto.CancelRequest;
import com.mylabflow.dto.ReservationAddRequest;
import com.mylabflow.security.RequireRole;
import com.mylabflow.security.UserContext;
import com.mylabflow.service.CacheKeys;
import com.mylabflow.service.CacheService;
import com.mylabflow.service.DashboardService;
import com.mylabflow.service.ReservationExportService;
import com.mylabflow.service.ReservationService;
import com.mylabflow.vo.AvailabilityVO;
import com.mylabflow.vo.DashboardStatVO;
import com.mylabflow.vo.ReservationVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/reservation")
@RequiredArgsConstructor
public class ReservationController {

    private final ReservationService reservationService;
    private final DashboardService dashboardService;
    private final ReservationExportService reservationExportService;
    private final CacheService cacheService;

    @PostMapping("/add")
    @RequireRole(0)
    public ApiResponse<ReservationVO> add(@Valid @RequestBody ReservationAddRequest request) {
        ReservationVO result = reservationService.add(UserContext.get().id(), request);
        cacheService.evict(CacheKeys.STAT);
        return ApiResponse.ok(result);
    }

    @GetMapping("/my")
    @RequireRole(0)
    public ApiResponse<List<ReservationVO>> my() {
        return ApiResponse.ok(reservationService.my(UserContext.get().id()));
    }

    @PutMapping("/cancel")
    @RequireRole(0)
    public ApiResponse<ReservationVO> cancel(@Valid @RequestBody CancelRequest request) {
        ReservationVO result = reservationService.cancel(UserContext.get().id(), request);
        cacheService.evict(CacheKeys.STAT);
        return ApiResponse.ok(result);
    }

    @GetMapping("/all")
    @RequireRole(1)
    public ApiResponse<PageResult<ReservationVO>> all(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) Long labId,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) Integer auditStatus) {
        return ApiResponse.ok(reservationService.all(pageNum, pageSize, labId, date, auditStatus));
    }

    @PutMapping("/audit")
    @RequireRole(1)
    public ApiResponse<ReservationVO> audit(@Valid @RequestBody AuditRequest request) {
        ReservationVO result = reservationService.audit(request);
        cacheService.evict(CacheKeys.STAT);
        return ApiResponse.ok(result);
    }

    @GetMapping("/availability")
    public ApiResponse<AvailabilityVO> availability(
            @RequestParam Long labId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ApiResponse.ok(reservationService.availability(labId, date));
    }

    @GetMapping("/stat")
    @RequireRole(1)
    public ApiResponse<DashboardStatVO> stat() {
        return ApiResponse.ok(dashboardService.getStat());
    }

    @GetMapping("/export")
    @RequireRole(1)
    public ResponseEntity<byte[]> export(
            @RequestParam(required = false) Long labId,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) Integer auditStatus) {
        byte[] bytes = reservationExportService.export(labId, date, auditStatus);
        String disposition = ContentDisposition.attachment()
                .filename("预约记录.xlsx", StandardCharsets.UTF_8).build().toString();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition)
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(bytes);
    }
}