package com.chengtai.fashionmgmt.module.ct.dto;

/** 业务表单员工下拉选项：仅暴露姓名、工号、部门、岗位等展示字段，不返回联系方式、薪资或登录信息。 */
public record CtStaffOption(Long id, String staffCode, String staffName, Long deptId, String post, Integer status) {
}