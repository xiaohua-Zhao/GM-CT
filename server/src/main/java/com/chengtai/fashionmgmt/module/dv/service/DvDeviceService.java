package com.chengtai.fashionmgmt.module.dv.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.chengtai.fashionmgmt.common.AbstractBaseService;
import com.chengtai.fashionmgmt.common.BusinessValidationException;
import com.chengtai.fashionmgmt.module.auth.context.CompanyContext;
import com.chengtai.fashionmgmt.module.ct.entity.CtDept;
import com.chengtai.fashionmgmt.module.ct.entity.CtStaff;
import com.chengtai.fashionmgmt.module.ct.mapper.CtDeptMapper;
import com.chengtai.fashionmgmt.module.ct.mapper.CtStaffMapper;
import com.chengtai.fashionmgmt.module.dv.entity.DvDevice;
import com.chengtai.fashionmgmt.module.dv.entity.DvDispatch;
import com.chengtai.fashionmgmt.module.dv.entity.DvRepair;
import com.chengtai.fashionmgmt.module.dv.mapper.DvDeviceMapper;
import com.chengtai.fashionmgmt.module.dv.mapper.DvDispatchMapper;
import com.chengtai.fashionmgmt.module.dv.mapper.DvRepairMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** 设备台账业务服务：分页时补充当前报修人与调度展示信息。 */
@Service
@RequiredArgsConstructor
public class DvDeviceService extends AbstractBaseService<DvDeviceMapper, DvDevice> {
    private final DvDispatchMapper dispatchMapper;
    private final DvRepairMapper repairMapper;
    private final CtStaffMapper staffMapper;
private final CtDeptMapper deptMapper;

    @Override
    public boolean create(DvDevice entity) {
        Long companyId = entity.getCompanyId();
        if (companyId == null || !companyService.isValidCompany(companyId)) {
            throw new BusinessValidationException("归属分厂只能选择有效的公司");
        }
        // 设备归属分厂只能是公司根节点，并与所属公司保持一致。
        entity.setFactoryId(companyId);
        validateDeptUnderFactory(entity.getDeptId(), companyId);
        return super.create(entity);
    }

    @Override
    public boolean update(DvDevice entity) {
        DvDevice existing = entity.getId() == null ? null : getById(entity.getId());
        if (existing == null) return false;
        Long companyId;
        if (CompanyContext.isAllCompanies()) {
            // 只有跨公司账号处于「全部公司」视图时，才允许修改归属分厂（公司级）。
            Long requestedFactoryId = entity.getFactoryId() != null ? entity.getFactoryId() : existing.getFactoryId();
            if (requestedFactoryId == null) requestedFactoryId = existing.getCompanyId();
            if (requestedFactoryId == null || !companyService.isValidCompany(requestedFactoryId)) {
                throw new BusinessValidationException("归属分厂只能选择有效的公司");
            }
            companyId = requestedFactoryId;
        } else {
            // 指定公司视图：归属分厂固定为当前公司，忽略前端传入的其他公司。
            companyId = existing.getCompanyId();
            if (companyId == null || !companyService.isValidCompany(companyId)) {
                companyId = CompanyContext.currentWriteCompanyId();
            }
            if (companyId == null || !companyService.isValidCompany(companyId)) {
                throw new BusinessValidationException("当前公司无效，无法保存设备");
            }
        }
        entity.setCompanyId(companyId);
        entity.setFactoryId(companyId);
        validateDeptUnderFactory(entity.getDeptId(), companyId);
        boolean ok = super.update(entity);
        // 前端清空归属部门时 updateById 会忽略 null，这里显式清空，避免跨分厂后残留旧公司部门。
        if (ok && entity.getDeptId() == null && existing.getDeptId() != null) {
            getBaseMapper().update(null, new com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper<DvDevice>()
                    .eq("device_id", entity.getId())
                    .set("dept_id", null));
        }
        return ok;
    }

    /** 设备归属部门只能是所选归属分厂（公司根节点）下面的部门/班组。 */
    private void validateDeptUnderFactory(Long deptId, Long companyId) {
        if (deptId == null) return;
        CtDept dept = deptMapper.selectById(deptId);
        if (dept == null || !Integer.valueOf(0).equals(dept.getIsDel())) {
            throw new BusinessValidationException("归属部门不存在或已删除");
        }
        boolean isSubDept = Integer.valueOf(3).equals(dept.getDeptType()) || Integer.valueOf(4).equals(dept.getDeptType());
        if (!isSubDept || !companyService.deptBelongsToCompany(deptId, companyId)) {
            throw new BusinessValidationException("归属部门只能选择当前归属分厂下面的部门");
        }
    }

    @Override
    public IPage<DvDevice> page(long current, long size, String keyword, String keywordColumn) {
        IPage<DvDevice> result = super.page(current, size, keyword, keywordColumn);
        for (DvDevice device : result.getRecords()) {
            enrich(device);
        }
        return result;
    }

    /** 带筛选条件分页时同样补充报修人与调度展示信息。 */
    @Override
    public IPage<DvDevice> pageWithFilters(long current, long size, String keyword, String keywordColumn, Map<String, Object> filters) {
        IPage<DvDevice> result = super.pageWithFilters(current, size, keyword, keywordColumn, filters);
        for (DvDevice device : result.getRecords()) {
            enrich(device);
        }
        return result;
    }

    private void enrich(DvDevice device) {
        if (device == null || device.getId() == null) return;

        DvRepair repair = repairMapper.selectOne(new QueryWrapper<DvRepair>()
                .eq("device_id", device.getId())
                .in("repair_status", 10, 20)
                .orderByDesc("repair_id")
                .last("LIMIT 1"));
        if (repair != null) {
            String reporter = repair.getReporterName();
            if (!StringUtils.hasText(reporter) && repair.getCreatedBy() != null) {
                CtStaff creator = staffMapper.selectById(repair.getCreatedBy());
                reporter = creator == null ? null : creator.getStaffName();
            }
            device.setReporterName(reporter);
        }

        DvDispatch dispatch = dispatchMapper.selectOne(new QueryWrapper<DvDispatch>()
                .eq("device_id", device.getId())
                .in("delivery_status", 10, 20)
                .orderByDesc("dispatch_id")
                .last("LIMIT 1"));
        if (dispatch != null) {
            device.setDispatcherName(dispatch.getDriverName());
            device.setDispatchNo(dispatch.getDispatchNo());
            List<String> targetParts = new ArrayList<>();
            if (StringUtils.hasText(dispatch.getToFactoryName())) targetParts.add(dispatch.getToFactoryName());
            if (StringUtils.hasText(dispatch.getToDeptName())) targetParts.add(dispatch.getToDeptName());
            if (StringUtils.hasText(dispatch.getToLocation())) targetParts.add(dispatch.getToLocation());
            if (!targetParts.isEmpty()) {
                device.setDispatchTarget("→ " + String.join(" / ", targetParts));
            }
        }
    }
}
