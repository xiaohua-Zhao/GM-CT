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
import com.chengtai.fashionmgmt.module.dv.entity.DvDispatch;
import com.chengtai.fashionmgmt.module.dv.mapper.DvDeviceMapper;
import com.chengtai.fashionmgmt.module.dv.mapper.DvDispatchMapper;
import com.chengtai.fashionmgmt.module.dv.service.DvDispatchService;
import com.chengtai.fashionmgmt.module.sys.service.CodeGeneratorService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/** 设备调度记录服务：创建调度、领取/转派维修、确认拉货、确认送达与完成。 */
@Service
@RequiredArgsConstructor
public class DvDispatchServiceImpl extends ServiceImpl<DvDispatchMapper, DvDispatch> implements DvDispatchService {
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final int DELIVERY_WAIT_PICKUP = 10;
    private static final int DELIVERY_DISPATCHING = 20;
    private static final int DELIVERY_DELIVERED = 30;
    private static final int REPAIR_WAIT_CLAIM = 10;
    private static final int REPAIR_WAIT_FIX = 20;
    private static final int REPAIR_DONE = 30;
    private static final int DEVICE_STATUS_DISPATCHING = 6;

    private final DvDeviceMapper deviceMapper;
    private final CtDeptMapper deptMapper;
    private final CtStaffMapper staffMapper;
    private final CodeGeneratorService codeGeneratorService;
    private final CompanyService companyService;

    @Override
    public IPage<DvDispatch> pageRecords(long current, long size, String keyword, Integer deliveryStatus,
                                         Integer repairStatus, Long companyId) {
        QueryWrapper<DvDispatch> query = new QueryWrapper<>();
        applyCompanyFilter(query, companyId);
        if (StringUtils.hasText(keyword)) {
            String value = keyword.trim();
            query.and(w -> w.like("dispatch_no", value).or().like("device_no", value)
                    .or().like("device_name", value).or().like("driver_name", value));
        }
        if (deliveryStatus != null) query.eq("delivery_status", deliveryStatus);
        if (repairStatus != null) query.eq("repair_status", repairStatus);
        query.orderByDesc("created_at", "dispatch_id");
        IPage<DvDispatch> result = page(new Page<>(current, size), query);
        if (companyService != null) companyService.fillCompanyNames(result.getRecords());
        return result;
    }

    @Override
    public DvDispatch findDetail(Long id) {
        DvDispatch entity = getById(id);
        if (entity == null) throw new BusinessValidationException("调度记录不存在或已删除");
        assertCompany(entity);
        return entity;
    }

    @Override
    public Map<String, Object> listTargetOptions() {
        // 调度允许跨公司：这里不按当前公司上下文过滤，返回所有启用公司及归属这些公司的部门/班组。
        List<CtDept> all = deptMapper.selectList(new QueryWrapper<CtDept>()
                .eq("status", 1)
                .eq("is_del", 0)
                .in("dept_type", 2, 3, 4)
                .orderByAsc("dept_level", "sort_no", "dept_id"));
        List<CtDept> companies = all.stream()
                .filter(item -> Integer.valueOf(2).equals(item.getDeptType()))
                .toList();
        Set<Long> companyIds = companies.stream().map(CtDept::getId).collect(Collectors.toSet());
        List<CtDept> depts = all.stream()
                .filter(item -> Integer.valueOf(3).equals(item.getDeptType()) || Integer.valueOf(4).equals(item.getDeptType()))
                .filter(item -> item.getCompanyId() == null || companyIds.contains(item.getCompanyId()))
                .toList();
        return Map.of("companies", companies, "depts", depts);
    }

    @Override
    @Transactional
    public DvDispatch createDispatch(DvDispatch req) {
        if (req == null || req.getDeviceId() == null) throw new BusinessValidationException("请选择要调度的设备");
        DvDevice device = deviceMapper.selectById(req.getDeviceId());
        if (device == null) throw new BusinessValidationException("设备不存在或无权访问");
        assertDeviceCompany(device);

        Long active = count(new QueryWrapper<DvDispatch>()
                .eq("device_id", device.getId()).in("delivery_status", DELIVERY_WAIT_PICKUP, DELIVERY_DISPATCHING));
        if (active != null && active > 0) throw new BusinessValidationException("该设备已有未送达的调度记录，不能重复调度");

        if (req.getToFactoryId() == null && req.getToDeptId() == null && !StringUtils.hasText(req.getToLocation())) {
            throw new BusinessValidationException("请填写调度地方（目标分厂、目标部门或具体地点）");
        }
        if (req.getDriverId() == null) throw new BusinessValidationException("请选择司机");
        if (!StringUtils.hasText(req.getExpectDispatchDate())) throw new BusinessValidationException("请选择预计调度日期");

        DvDispatch entity = new DvDispatch();
        entity.setCompanyId(device.getCompanyId());
        entity.setDeptId(device.getDeptId());
        entity.setDeviceId(device.getId());
        entity.setDeviceNo(device.getDeviceNo());
        entity.setDeviceName(device.getDeviceName());

        entity.setSourceFactoryId(device.getFactoryId());
        entity.setSourceFactoryName(deptName(device.getFactoryId()));
        entity.setSourceDeptId(device.getDeptId());
        entity.setSourceDeptName(deptName(device.getDeptId()));
        entity.setSourceLocation(device.getLocation());
        entity.setSourceKeeperId(device.getKeeperId());
        CtStaff sourceKeeper = staff(device.getKeeperId());
        entity.setSourceKeeperName(sourceKeeper == null ? null : sourceKeeper.getStaffName());
        entity.setBeforeDeviceStatus(device.getStatus());

        CtDept targetDept = dept(req.getToDeptId());
        Long targetFactoryId = req.getToFactoryId();
        CtDept targetFactory = dept(targetFactoryId);
        if (targetFactoryId == null && targetDept != null) {
            targetFactoryId = targetDept.getCompanyId();
            targetFactory = dept(targetFactoryId);
        }
        if (targetFactory != null && !Integer.valueOf(2).equals(targetFactory.getDeptType())) {
            throw new BusinessValidationException("目标分厂不存在或不是公司根部门");
        }
        if (targetDept != null && targetFactoryId != null && targetDept.getCompanyId() != null
                && !Objects.equals(targetDept.getCompanyId(), targetFactoryId)) {
            throw new BusinessValidationException("目标部门不属于所选目标分厂");
        }
        entity.setToFactoryId(targetFactoryId);
        entity.setToFactoryName(targetFactory == null ? null : targetFactory.getDeptName());
        entity.setToDeptId(req.getToDeptId());
        entity.setToDeptName(targetDept == null ? null : targetDept.getDeptName());
        entity.setToLocation(trimToNull(req.getToLocation()));
        entity.setToKeeperId(req.getToKeeperId());
        CtStaff toKeeper = staff(req.getToKeeperId());
        entity.setToKeeperName(toKeeper == null ? null : toKeeper.getStaffName());

        CtStaff driver = requiredStaff(req.getDriverId(), "司机不存在");
        entity.setDriverId(driver.getId());
        entity.setDriverName(driver.getStaffName());
        // 司机即送货人，兼容历史记录表的 sender_id/sender_name 字段统一同步司机信息。
        entity.setSenderId(driver.getId());
        entity.setSenderName(driver.getStaffName());
        CtStaff repairer = staff(req.getRepairerId());
        if (repairer != null) {
            entity.setRepairerId(repairer.getId());
            entity.setRepairerName(repairer.getStaffName());
        }

        entity.setExpectDispatchDate(req.getExpectDispatchDate());
        entity.setDeliveryStatus(DELIVERY_WAIT_PICKUP);
        entity.setRepairStatus(repairer != null ? REPAIR_WAIT_FIX : REPAIR_WAIT_CLAIM);
        entity.setRemark(trimToNull(req.getRemark()));
        entity.setDispatchNo(codeGeneratorService.generate("DEVICE_DISPATCH").getPreviewCode());
        save(entity);
        return entity;
    }

    @Override
    @Transactional
    public DvDispatch claim(Long id) {
        DvDispatch entity = findDetail(id);
        if (Objects.equals(entity.getDeliveryStatus(), DELIVERY_DELIVERED)) {
            throw new BusinessValidationException("设备已送达，调度单已结束");
        }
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
    public DvDispatch transfer(Long id, Long repairerId) {
        DvDispatch entity = findDetail(id);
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
    public DvDispatch confirmPickup(Long id) {
        DvDispatch entity = findDetail(id);
        if (!Objects.equals(entity.getDeliveryStatus(), DELIVERY_WAIT_PICKUP)) {
            throw new BusinessValidationException("当前调度进度不是待拉货，无法确认拉货");
        }
        DvDevice device = requireDevice(entity.getDeviceId());
        entity.setActualDispatchDate(LocalDate.now().toString());
        entity.setDeliveryStatus(DELIVERY_DISPATCHING);
        updateById(entity);

        deviceMapper.update(null, new UpdateWrapper<DvDevice>()
                .eq("device_id", device.getId())
                .set("status", DEVICE_STATUS_DISPATCHING));
        return entity;
    }

    @Override
    @Transactional
    public DvDispatch confirmDeliver(Long id) {
        DvDispatch entity = findDetail(id);
        if (!Objects.equals(entity.getDeliveryStatus(), DELIVERY_DISPATCHING)) {
            throw new BusinessValidationException("当前调度进度不是调度中，无法确认送达");
        }
        DvDevice device = requireDevice(entity.getDeviceId());
        CtDept targetDept = dept(entity.getToDeptId());
        CtDept targetFactory = dept(entity.getToFactoryId());
        Long targetCompanyId = targetDept != null && targetDept.getCompanyId() != null
                ? targetDept.getCompanyId()
                : (targetFactory != null ? targetFactory.getId() : null);
        UpdateWrapper<DvDevice> update = new UpdateWrapper<DvDevice>()
                .eq("device_id", device.getId())
                .set("status", entity.getBeforeDeviceStatus() == null ? 1 : entity.getBeforeDeviceStatus());
        if (entity.getToFactoryId() != null) update.set("factory_id", entity.getToFactoryId());
        else if (targetCompanyId != null) update.set("factory_id", targetCompanyId);
        if (entity.getToDeptId() != null) update.set("dept_id", entity.getToDeptId());
        // 跨公司调度送达后，设备归属公司同步到目标公司；只选分厂未选部门时落到目标公司根节点，避免残留原公司部门。
        if (targetCompanyId != null && !Objects.equals(targetCompanyId, device.getCompanyId())) {
            update.set("company_id", targetCompanyId);
            if (entity.getToDeptId() == null) update.set("dept_id", targetCompanyId);
        }
        if (StringUtils.hasText(entity.getToLocation())) update.set("location", entity.getToLocation());
        if (entity.getToKeeperId() != null) update.set("keeper_id", entity.getToKeeperId());
        deviceMapper.update(null, update);

        entity.setDeliveryStatus(DELIVERY_DELIVERED);
        // 未指定维修师傅的调度单到达后即结束，不再保留待领取/转派等维修操作。
        if (Objects.equals(entity.getRepairStatus(), REPAIR_WAIT_CLAIM)) {
            entity.setRepairStatus(REPAIR_DONE);
            entity.setCompleteDate(LocalDate.now().toString());
            entity.setCompleteTime(now());
            entity.setCompleteResult("已送达，无需维修");
        }
        updateById(entity);
        return entity;
    }

    @Override
    @Transactional
    public DvDispatch complete(Long id, Map<String, Object> body) {
        DvDispatch entity = findDetail(id);
        if (!Objects.equals(entity.getDeliveryStatus(), DELIVERY_DELIVERED)) {
            throw new BusinessValidationException("请先确认送达后再完成");
        }
        if (!Objects.equals(entity.getRepairStatus(), REPAIR_WAIT_FIX)) {
            throw new BusinessValidationException("请先安排维修师傅并确认待维修后再完成");
        }
        entity.setCompleteDate(text(body, "completeDate", LocalDate.now().toString()));
        entity.setCompleteResult(text(body, "completeResult", null));
        entity.setCompleteCost(decimal(body == null ? null : body.get("completeCost")));
        entity.setCompleteRemark(text(body, "completeRemark", null));
        entity.setRepairStatus(REPAIR_DONE);
        entity.setCompleteTime(now());
        updateById(entity);
        return entity;
    }

    private void assertDeviceCompany(DvDevice device) {
        Long filter = CompanyContext.filterCompanyId();
        if (filter != null && !Objects.equals(filter, device.getCompanyId())) {
            throw new BusinessValidationException("无权调度其他公司的设备");
        }
    }

    private void assertCompany(DvDispatch entity) {
        Long filter = CompanyContext.filterCompanyId();
        if (filter != null && !Objects.equals(filter, entity.getCompanyId())) {
            throw new BusinessValidationException("无权操作其他公司的调度记录");
        }
    }

    private void applyCompanyFilter(QueryWrapper<DvDispatch> query, Long requestedCompanyId) {
        Long filter = CompanyContext.filterCompanyId();
        if (filter != null) {
            query.eq("company_id", filter);
        } else if (requestedCompanyId != null) {
            query.eq("company_id", requestedCompanyId);
        }
    }

    private DvDevice requireDevice(Long deviceId) {
        DvDevice device = deviceId == null ? null : deviceMapper.selectById(deviceId);
        if (device == null) throw new BusinessValidationException("设备不存在或已删除");
        return device;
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