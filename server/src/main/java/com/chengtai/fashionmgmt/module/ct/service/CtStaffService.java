package com.chengtai.fashionmgmt.module.ct.service;

import com.chengtai.fashionmgmt.common.BaseService;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.chengtai.fashionmgmt.module.ct.entity.CtStaff;

import java.util.List;

public interface CtStaffService extends BaseService<CtStaff> {
    /** 把姓名转换为小写全拼，用于登录名默认值预览。 */
    String previewPinyin(String name);

    /** 办理离职：状态改为离职、回填离职日期，并冻结部门、角色和直授权限关系。 */
    CtStaff resign(Long id);

    /** 启动未启用账号：仅未启用状态可启动，启动后状态变为试用。 */
    CtStaff activate(Long id);

    /** 业务表单下拉使用的在职员工选项：按当前公司上下文过滤，避免为了下拉而开放员工管理页面权限。 */
    List<CtStaff> listLookupOptions();

    /** 按角色编码筛选在职员工选项，例如调度司机只返回已授予 DRIVER 角色的人员。 */
    List<CtStaff> listLookupOptionsByRole(String roleCode);

    /** 人员管理分页：支持按员工状态（1 试用/2 在职/3 离职/4 停用）筛选。 */
    IPage<CtStaff> pageStaffs(long current, long size, String keyword, String keywordColumn, Integer status);
}
