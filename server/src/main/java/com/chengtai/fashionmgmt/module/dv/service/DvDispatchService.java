package com.chengtai.fashionmgmt.module.dv.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.chengtai.fashionmgmt.module.dv.entity.DvDispatch;

import java.util.Map;

public interface DvDispatchService extends IService<DvDispatch> {
    IPage<DvDispatch> pageRecords(long current, long size, String keyword, Integer deliveryStatus, Integer repairStatus, Long companyId);
    DvDispatch findDetail(Long id);
    DvDispatch createDispatch(DvDispatch req);
    DvDispatch claim(Long id);
    DvDispatch transfer(Long id, Long repairerId);
    DvDispatch confirmPickup(Long id);
    DvDispatch confirmDeliver(Long id);
    DvDispatch complete(Long id, Map<String, Object> body);
    /** 调度目标可选项：全部启用公司及公司下部门/班组，支持跨公司调度。 */
    Map<String, Object> listTargetOptions();
}