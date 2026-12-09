package com.chengtai.fashionmgmt.module.sys.service;

import com.chengtai.fashionmgmt.common.BaseService;
import com.chengtai.fashionmgmt.module.sys.entity.SysBank;

import java.util.List;

/** 银行账户服务。 */
public interface SysBankService extends BaseService<SysBank> {
    /** 查询单位或供应商名下的全部有效银行账户。 */
    List<SysBank> listByOwner(Integer ownerType, Long ownerId);

    /** 整组保存单位或供应商银行账户，未提交的原有账户逻辑删除。 */
    List<SysBank> replaceByOwner(Integer ownerType, Long ownerId, List<SysBank> rows);
}