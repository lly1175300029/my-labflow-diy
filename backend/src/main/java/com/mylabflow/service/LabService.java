package com.mylabflow.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.mylabflow.common.BusinessException;
import com.mylabflow.dto.LabRequest;
import com.mylabflow.dto.LabStatusRequest;
import com.mylabflow.entity.Lab;
import com.mylabflow.entity.Reservation;
import com.mylabflow.mapper.LabMapper;
import com.mylabflow.mapper.ReservationMapper;
import com.mylabflow.security.LoginUser;
import com.mylabflow.vo.LabVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class LabService {

    private final LabMapper labMapper;
    private final ReservationMapper reservationMapper;
    private final CacheService cacheService;

    public List<LabVO> list(LoginUser currentUser) {
        boolean admin = currentUser.role() == 1;
        String key = admin ? CacheKeys.LAB_ALL : CacheKeys.LAB_ENABLED;

        List<LabVO> cached = cacheService.get(key, new TypeReference<List<LabVO>>() {});
        if (cached != null) {
            return cached;
        }

        LambdaQueryWrapper<Lab> wrapper = new LambdaQueryWrapper<Lab>().orderByAsc(Lab::getId);
        if (!admin) {
            wrapper.eq(Lab::getStatus, 1);
        }
        List<LabVO> rows = labMapper.selectList(wrapper).stream().map(this::toVO).toList();
        cacheService.put(key, rows, CacheKeys.LAB_TTL);
        return rows;
    }

    public LabVO get(Long id, LoginUser currentUser) {
        LabVO lab = getDetailFromCache(id);
        if (lab == null) {
            throw new BusinessException(404, "机房不存在");
        }
        if (currentUser.role() != 1 && (lab.getStatus() == null || lab.getStatus() != 1)) {
            throw new BusinessException(404, "机房不存在或暂未开放");
        }
        return lab;
    }

    public LabVO getDetailFromCache(Long id) {
        if (id == null) {
            return null;
        }
        String key = CacheKeys.labDetail(id);
        LabVO cached = cacheService.get(key, new TypeReference<LabVO>() {});
        if (cached != null) {
            return cached;
        }
        Lab lab = labMapper.selectById(id);
        if (lab == null) {
            return null;
        }
        LabVO vo = toVO(lab);
        cacheService.put(key, vo, CacheKeys.LAB_TTL);
        return vo;
    }

    @Transactional
    public LabVO add(LabRequest request) {
        String name = request.getLabName().trim();
        long duplicated = labMapper.selectCount(new LambdaQueryWrapper<Lab>().eq(Lab::getLabName, name));
        if (duplicated > 0) {
            throw new BusinessException(409, "机房名称已存在");
        }
        validateAndNormalizeTime(request);

        Lab lab = new Lab();
        lab.setLabName(name);
        lab.setCapacity(request.getCapacity());
        lab.setOpenStart(request.getOpenStart());
        lab.setOpenEnd(request.getOpenEnd());
        lab.setStatus(request.getStatus() == null ? 1 : request.getStatus());
        lab.setRemark(trimToEmpty(request.getRemark()));
        labMapper.insert(lab);
        evictLabCaches(lab.getId());
        return toVO(lab);
    }

    @Transactional
    public LabVO update(LabRequest request) {
        if (request.getId() == null) {
            throw new BusinessException(400, "机房 ID 不能为空");
        }
        Lab lab = requireLab(request.getId());
        String name = request.getLabName().trim();
        long duplicated = labMapper.selectCount(new LambdaQueryWrapper<Lab>()
                .eq(Lab::getLabName, name)
                .ne(Lab::getId, lab.getId()));
        if (duplicated > 0) {
            throw new BusinessException(409, "机房名称已存在");
        }
        validateAndNormalizeTime(request);

        lab.setLabName(name);
        lab.setCapacity(request.getCapacity());
        lab.setOpenStart(request.getOpenStart());
        lab.setOpenEnd(request.getOpenEnd());
        if (request.getStatus() != null) {
            lab.setStatus(request.getStatus());
        }
        lab.setRemark(trimToEmpty(request.getRemark()));
        labMapper.updateById(lab);
        evictLabCaches(lab.getId());
        return toVO(lab);
    }

    @Transactional
    public void delete(Long id) {
        requireLab(id);
        long reservations = reservationMapper.selectCount(
                new LambdaQueryWrapper<Reservation>().eq(Reservation::getLabId, id));
        if (reservations > 0) {
            throw new BusinessException(409, "该机房已有预约记录，无法删除，可改为禁用");
        }
        labMapper.deleteById(id);
        evictLabCaches(id);
    }

    @Transactional
    public LabVO updateStatus(LabStatusRequest request) {
        Lab lab = requireLab(request.getId());
        lab.setStatus(request.getStatus());
        labMapper.updateById(lab);
        evictLabCaches(lab.getId());
        return toVO(lab);
    }

    private void evictLabCaches(Long id) {
        cacheService.evict(CacheKeys.LAB_ALL, CacheKeys.LAB_ENABLED,
                CacheKeys.labDetail(id), CacheKeys.STAT);
    }

    private Lab requireLab(Long id) {
        Lab lab = id == null ? null : labMapper.selectById(id);
        if (lab == null) {
            throw new BusinessException(404, "机房不存在");
        }
        return lab;
    }

    private void validateAndNormalizeTime(LabRequest request) {
        if (request.getOpenStart() == null || request.getOpenEnd() == null) {
            throw new BusinessException(400, "请选择开放开始和结束时间");
        }
        LocalTime start = request.getOpenStart().withSecond(0).withNano(0);
        LocalTime end = request.getOpenEnd().withSecond(0).withNano(0);
        if (!start.isBefore(end)) {
            throw new BusinessException(400, "开放结束时间必须晚于开始时间");
        }
        request.setOpenStart(start);
        request.setOpenEnd(end);
    }

    private String trimToEmpty(String value) {
        return StringUtils.hasText(value) ? value.trim() : "";
    }

    private LabVO toVO(Lab lab) {
        return LabVO.builder()
                .id(lab.getId())
                .labName(lab.getLabName())
                .capacity(lab.getCapacity())
                .openStart(lab.getOpenStart())
                .openEnd(lab.getOpenEnd())
                .status(lab.getStatus())
                .remark(lab.getRemark())
                .build();
    }
}