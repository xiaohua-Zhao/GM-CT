package com.chengtai.fashionmgmt.module.dv.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.chengtai.fashionmgmt.common.AbstractBaseService;
import com.chengtai.fashionmgmt.module.ct.entity.CtStaff;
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

/** 设备台账业务服务：分页时补充当前报修人与调度展示信息。 */
@Service
@RequiredArgsConstructor
public class DvDeviceService extends AbstractBaseService<DvDeviceMapper, DvDevice> {
    private final DvDispatchMapper dispatchMapper;
    private final DvRepairMapper repairMapper;
    private final CtStaffMapper staffMapper;

    @Override
    public IPage<DvDevice> page(long current, long size, String keyword, String keywordColumn) {
        IPage<DvDevice> result = super.page(current, size, keyword, keywordColumn);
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
