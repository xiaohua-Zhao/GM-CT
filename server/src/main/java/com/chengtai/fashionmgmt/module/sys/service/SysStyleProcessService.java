package com.chengtai.fashionmgmt.module.sys.service;

import com.chengtai.fashionmgmt.common.BaseService;
import com.chengtai.fashionmgmt.module.sys.entity.SysStyleProcess;

import java.util.List;

/**
 * 款式工序服务接口。
 */
public interface SysStyleProcessService extends BaseService<SysStyleProcess> {

    /** 按款式查询全部有效工序，按工序顺序升序返回，供款式详情页维护使用。 */
    List<SysStyleProcess> listByStyle(Long styleId);
}
