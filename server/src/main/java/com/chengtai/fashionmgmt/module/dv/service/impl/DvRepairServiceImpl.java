package com.chengtai.fashionmgmt.module.dv.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.chengtai.fashionmgmt.common.BusinessValidationException;
import com.chengtai.fashionmgmt.module.auth.context.CompanyContext;
import com.chengtai.fashionmgmt.module.auth.context.LoginUserContext;
import com.chengtai.fashionmgmt.module.ct.entity.CtDept;
import com.chengtai.fashionmgmt.module.ct.entity.CtStaff;
import com.chengtai.fashionmgmt.module.ct.mapper.CtDeptMapper;
import com.chengtai.fashionmgmt.module.ct.mapper.CtStaffMapper;
import com.chengtai.fashionmgmt.module.ct.service.CompanyService;
import com.chengtai.fashionmgmt.module.dv.entity.DvDevice;
import com.chengtai.fashionmgmt.module.dv.entity.DvRepair;
import com.chengtai.fashionmgmt.module.dv.mapper.DvDeviceMapper;
import com.chengtai.fashionmgmt.module.dv.mapper.DvRepairMapper;
import com.chengtai.fashionmgmt.module.dv.service.DvRepairService;
import com.chengtai.fashionmgmt.module.sys.service.CodeGeneratorService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.Objects;

/** 设备报修记录服务：创建报修、领取/转派维修与完成。 */
@Service
@RequiredArgsConstructor
public class DvRepairServiceImpl extends ServiceImpl<DvRepairMapper, DvRepair> implements DvRepairService {
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final int REPAIR_WAIT_CLAIM = 10;
    private static final int REPAIR_WAIT_FIX = 20;
    private static final int REPAIR_DONE = 30;
    private static final int DEVICE_STATUS_REPAIR_REPORTED = 7;

    private final DvDeviceMapper deviceMapper;
    private final CtDeptMapper deptMapper;
    private final CtStaffMapper staffMapper;
    private final CodeGeneratorService codeGeneratorService;
    private final CompanyService companyService;

    private static final int BIZ_REPAIR = 1;
    private static final int BIZ_MAINTAIN = 2;

    @Override
    public IPage<DvRepair> pageRecords(long current, long size, String keyword, Integer repairStatus, Long companyId, Integer bizType) {
        QueryWrapper<DvRepair> query = new QueryWrapper<>();
        applyCompanyFilter(query, companyId);
        if (StringUtils.hasText(keyword)) {
            String value = keyword.trim();
            query.and(w -> w.like("repair_no", value).or().like("device_no", value)
                    .or().like("device_name", value).or().like("problem_desc", value)
                    .or().like("maintain_content", value));
        }
        if (bizType != null) query.eq("biz_type", bizType == BIZ_MAINTAIN ? BIZ_MAINTAIN : BIZ_REPAIR);
        if (repairStatus != null) query.eq("repair_status", repairStatus);
        query.orderByDesc("created_at", "repair_id");
        IPage<DvRepair> result = page(new Page<>(current, size), query);
        if (companyService != null) companyService.fillCompanyNames(result.getRecords());
        return result;
    }

    @Override
    public DvRepair findDetail(Long id) {
        DvRepair entity = getById(id);
        if (entity == null) throw new BusinessValidationException("维保记录不存在或已删除");
        assertCompany(entity);
        return entity;
    }

    @Override
    @Transactional
    public DvRepair createRepair(DvRepair req) {
        if (req == null || req.getDeviceId() == null) throw new BusinessValidationException("请选择设备");
        boolean maintain = Objects.equals(req.getBizType(), BIZ_MAINTAIN);
        DvDevice device = deviceMapper.selectById(req.getDeviceId());
        if (device == null) throw new BusinessValidationException("设备不存在或无权访问");
        assertDeviceCompany(device);
        if (maintain) {
            if (!StringUtils.hasText(req.getMaintainContent())) throw new BusinessValidationException("请填写保养项目/内容");
        } else if (!StringUtils.hasText(req.getProblemDesc())) {
            throw new BusinessValidationException("请填写机器问题描述");
        }

        if (!maintain) {
            Long active = count(new QueryWrapper<DvRepair>()
                    .eq("device_id", device.getId()).eq("biz_type", BIZ_REPAIR)
                    .in("repair_status", REPAIR_WAIT_CLAIM, REPAIR_WAIT_FIX));
            if (active != null && active > 0) throw new BusinessValidationException("该设备已有未完成的报修记录，请先处理完成");
        }

        DvRepair entity = new DvRepair();
        entity.setBizType(maintain ? BIZ_MAINTAIN : BIZ_REPAIR);
        entity.setCompanyId(device.getCompanyId());
        entity.setDeptId(device.getDeptId());
        entity.setDeviceId(device.getId());
        entity.setDeviceNo(device.getDeviceNo());
        entity.setDeviceName(device.getDeviceName());
        entity.setFactoryName(deptName(device.getFactoryId()));
        entity.setLocation(device.getLocation());
        entity.setReportDate(LocalDate.now().toString());
        if (maintain) {
            entity.setMaintainType(trimToNull(req.getMaintainType()));
            entity.setMaintainContent(req.getMaintainContent().trim());
            entity.setMaintainCycle(trimToNull(req.getMaintainCycle()));
            entity.setNextMaintainDate(trimToNull(req.getNextMaintainDate()));
        } else {
            entity.setProblemDesc(req.getProblemDesc().trim());
            LoginUserContext.LoginUser loginUser = LoginUserContext.get();
            if (loginUser != null) {
                CtStaff reporter = staff(loginUser.id());
                entity.setReporterId(loginUser.id());
                entity.setReporterName(reporter != null ? reporter.getStaffName() : loginUser.staffName());
            } else if (StringUtils.hasText(req.getReporterName())) {
                entity.setReporterId(req.getReporterId());
                entity.setReporterName(req.getReporterName().trim());
            }
            entity.setBeforeDeviceStatus(device.getStatus());
        }
        CtStaff repairer = staff(req.getRepairerId());
        if (repairer != null) {
            entity.setRepairerId(repairer.getId());
            entity.setRepairerName(repairer.getStaffName());
        }
        entity.setRepairStatus(repairer != null ? REPAIR_WAIT_FIX : REPAIR_WAIT_CLAIM);
        entity.setRemark(trimToNull(req.getRemark()));
        entity.setRepairNo(codeGeneratorService.generate("DEVICE_REPAIR").getPreviewCode());
        save(entity);
        if (!maintain) {
            deviceMapper.update(null, new UpdateWrapper<DvDevice>()
                    .eq("device_id", device.getId())
                    .set("status", DEVICE_STATUS_REPAIR_REPORTED));
        }
        return entity;
    }

    @Override
    @Transactional
    public DvRepair claim(Long id) {
        DvRepair entity = findDetail(id);
        if (!Objects.equals(entity.getRepairStatus(), REPAIR_WAIT_CLAIM)) {
            throw new BusinessValidationException("当前记录不是待领取状态，无法领取");
        }
        LoginUserContext.LoginUser user = LoginUserContext.get();
        if (user == null) throw new BusinessValidationException("请先登录");
        CtStaff staff = staff(user.id());
        entity.setRepairerId(user.id());
        entity.setRepairerName(staff != null ? staff.getStaffName() : user.staffName());
        entity.setRepairStatus(REPAIR_WAIT_FIX);
        entity.setClaimTime(now());
        updateById(entity);
        return entity;
    }

    @Override
    @Transactional
    public DvRepair transfer(Long id, Long repairerId) {
        DvRepair entity = findDetail(id);
        if (Objects.equals(entity.getRepairStatus(), REPAIR_DONE)) throw new BusinessValidationException("记录已完成，不能转派");
        CtStaff repairer = requiredStaff(repairerId, "请选择要转派的维修师傅");
        entity.setRepairerId(repairer.getId());
        entity.setRepairerName(repairer.getStaffName());
        entity.setRepairStatus(REPAIR_WAIT_FIX);
        if (!StringUtils.hasText(entity.getClaimTime())) entity.setClaimTime(now());
        updateById(entity);
        return entity;
    }

    @Override
    @Transactional
    public DvRepair complete(Long id, Map<String, Object> body) {
        DvRepair entity = findDetail(id);
        if (!Objects.equals(entity.getRepairStatus(), REPAIR_WAIT_FIX)) {
            throw new BusinessValidationException("当前记录不在处理中状态，无法完成");
        }
        String completeResult = text(body, "completeResult", null);
        entity.setCompleteDate(text(body, "completeDate", LocalDate.now().toString()));
        entity.setCompleteResult(completeResult);
        entity.setCompleteCost(decimal(body == null ? null : body.get("completeCost")));
        entity.setCompleteRemark(text(body, "completeRemark", null));
        entity.setRepairStatus(REPAIR_DONE);
        entity.setCompleteTime(now());
        boolean maintain = Objects.equals(entity.getBizType(), BIZ_MAINTAIN);
        if (maintain) {
            entity.setMaintainResult(completeResult);
            String nextDate = text(body, "nextMaintainDate", null);
            if (StringUtils.hasText(nextDate)) entity.setNextMaintainDate(nextDate);
        }
        updateById(entity);
        if (!maintain) {
            DvDevice device = deviceMapper.selectById(entity.getDeviceId());
            if (device != null) {
                int restoreStatus = entity.getBeforeDeviceStatus() == null ? 1 : entity.getBeforeDeviceStatus();
                deviceMapper.update(null, new UpdateWrapper<DvDevice>()
                        .eq("device_id", device.getId())
                        .set("status", restoreStatus));
            }
        }
        return entity;
    }

    private void assertDeviceCompany(DvDevice device) {
        Long filter = CompanyContext.filterCompanyId();
        if (filter != null && !Objects.equals(filter, device.getCompanyId())) {
            throw new BusinessValidationException("无权报修其他公司的设备");
        }
    }

    private void assertCompany(DvRepair entity) {
        Long filter = CompanyContext.filterCompanyId();
        if (filter != null && !Objects.equals(filter, entity.getCompanyId())) {
            throw new BusinessValidationException("无权操作其他公司的维保记录");
        }
    }

    private void applyCompanyFilter(QueryWrapper<DvRepair> query, Long requestedCompanyId) {
        Long filter = CompanyContext.filterCompanyId();
        if (filter != null) {
            query.eq("company_id", filter);
        } else if (requestedCompanyId != null) {
            query.eq("company_id", requestedCompanyId);
        }
    }

    private CtDept dept(Long deptId) {
        return deptId == null ? null : deptMapper.selectById(deptId);
    }

    private String deptName(Long deptId) {
        CtDept dept = dept(deptId);
        return dept == null ? null : dept.getDeptName();
    }

    private CtStaff staff(Long staffId) {
        return staffId == null ? null : staffMapper.selectById(staffId);
    }

    private CtStaff requiredStaff(Long staffId, String message) {
        if (staffId == null) throw new BusinessValidationException(message);
        CtStaff staff = staffMapper.selectById(staffId);
        if (staff == null) throw new BusinessValidationException(message);
        return staff;
    }

    private static String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private static String now() {
        return LocalDateTime.now().format(DATE_TIME);
    }

    private static String text(Map<String, Object> body, String key, String fallback) {
        if (body == null || body.get(key) == null) return fallback;
        String value = String.valueOf(body.get(key)).trim();
        return StringUtils.hasText(value) ? value : fallback;
    }

    private static BigDecimal decimal(Object value) {
        if (value == null || !StringUtils.hasText(String.valueOf(value))) return null;
        try {
            return new BigDecimal(String.valueOf(value).trim());
        } catch (NumberFormatException ex) {
            throw new BusinessValidationException("费用格式不正确");
        }
    }
}