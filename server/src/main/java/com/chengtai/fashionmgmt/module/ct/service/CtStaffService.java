package com.chengtai.fashionmgmt.module.ct.service;

import com.chengtai.fashionmgmt.common.BaseService;
import com.chengtai.fashionmgmt.module.ct.entity.CtStaff;

public interface CtStaffService extends BaseService<CtStaff> {
    /** 把姓名转换为小写全拼，用于登录名默认值预览。 */
    String previewPinyin(String name);

    /** 办理离职：状态改为离职、回填离职日期，并冻结部门、角色和直授权限关系。 */
    CtStaff resign(Long id);
}
