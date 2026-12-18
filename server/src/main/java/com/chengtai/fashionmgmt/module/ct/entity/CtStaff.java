package com.chengtai.fashionmgmt.module.ct.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.chengtai.fashionmgmt.common.BaseEntity;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.util.List;

/**
 * 人员管理实体，对应表 t_ct_staff。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ct_gm.t_ct_staff")
public class CtStaff extends BaseEntity {
    @TableId(value = "staff_id", type = IdType.AUTO)
    private Long id;
    private Long deptId; // 部门ID
    private String staffCode; // 工号
    private String staffName; // 姓名
    private Long supervisorId; // 默认上级审核人
    private String loginName; // 登录名
    @JsonIgnore
    private String passwordHash; // BCrypt 密码密文，禁止接口返回
    private Integer gender; // 性别
    private String phone; // 电话
    private String idCard; // 身份证号
    private String post; // 岗位
    private Integer salaryType = 1; // 工资构成：1底薪+绩效 2计件工
    private BigDecimal salary; // 工资（工资构成为底薪+绩效时填写）
    private Integer status = 1; // 状态
    private String hireDate; // 入职日期
    private String leaveDate; // 离职日期
    private String lastLoginAt; // 最后登录时间
    private String remark; // 备注

    /** 员工编辑页面提交的部门 ID 集合，不落 t_ct_staff 主表。 */
    @TableField(exist = false)
    private List<Long> deptIds;
    /** 员工编辑页面提交的角色 ID 集合，仅管理员可提交。 */
    @TableField(exist = false)
    private List<Long> roleIds;
}
