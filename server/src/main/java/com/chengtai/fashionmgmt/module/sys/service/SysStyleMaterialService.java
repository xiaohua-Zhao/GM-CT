package com.chengtai.fashionmgmt.module.sys.service;

import com.chengtai.fashionmgmt.common.BaseService;
import com.chengtai.fashionmgmt.module.sys.entity.SysStyleMaterial;

import java.util.List;

/**
 * 款式用料服务接口。
 */
public interface SysStyleMaterialService extends BaseService<SysStyleMaterial> {

    /** 按款式查询全部有效用料行，按排序号、主键升序返回，供款式详情页维护使用。 */
    List<SysStyleMaterial> listByStyle(Long styleId);
}
