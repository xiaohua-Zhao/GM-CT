package com.chengtai.fashionmgmt.module.dv.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.chengtai.fashionmgmt.module.dv.entity.DvRepair;

import java.util.Map;

public interface DvRepairService extends IService<DvRepair> {
    IPage<DvRepair> pageRecords(long current, long size, String keyword, Integer repairStatus, Long companyId, Integer bizType);
    DvRepair findDetail(Long id);
    DvRepair createRepair(DvRepair req);
    DvRepair claim(Long id);
    DvRepair transfer(Long id, Long repairerId);
    DvRepair complete(Long id, Map<String, Object> body);
}