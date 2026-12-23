package com.chengtai.fashionmgmt.module.fin.dto;

import lombok.Data;

/** 公共账户账户管理人员候选项：仅返回选择弹框需要的精简字段，权限随公共账户页面。 */
@Data
public class FinManagerOption {
    private Long id; // 员工ID
    private String staffCode; // 工号
    private String staffName; // 姓名
    private String loginName; // 登录名
    private String deptName; // 所属部门
    private String phone; // 电话
    private Integer status; // 员工状态：1在职 2试用
}
