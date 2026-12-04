package com.chengtai.fashionmgmt.module.sys.service;

import com.chengtai.fashionmgmt.common.BaseService;
import com.chengtai.fashionmgmt.module.sys.entity.SysStyle;

public interface SysStyleService extends BaseService<SysStyle> {

    /**
     * 复制款式：以源款式为模板新建一条款式记录，并把该款的工序、所需物料整套复制过来。
     * 创建人、创建部门一律取当前登录账号，不沿用源记录；款号由编码规则重新生成。
     */
    SysStyle copyStyles(Long sourceId);
}
