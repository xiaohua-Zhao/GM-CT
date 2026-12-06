package com.chengtai.fashionmgmt.module.sys.service;

import com.chengtai.fashionmgmt.common.BaseService;
import com.chengtai.fashionmgmt.module.sys.entity.SysSupplier;

import java.util.List;

public interface SysSupplierService extends BaseService<SysSupplier> {
    /** 查询启用供应商，支持名称与编码模糊过滤。 */
    List<SysSupplier> listEnabled(String nameKeyword, String codeKeyword);
}
