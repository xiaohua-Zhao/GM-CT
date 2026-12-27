package com.chengtai.fashionmgmt.module.ct.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.chengtai.fashionmgmt.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 部门管理实体，对应表 t_ct_dept。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ct_gm.t_ct_dept")
public class CtDept extends BaseEntity {
    @TableId(value = "dept_id", type = IdType.AUTO)
    private Long id;
    private String deptCode; // 部门编码
    private String deptName; // 部门名称
    private String shortName; // 简称
    private Long parentId; // 上级部门ID
    private String deptPath = "/"; // 部门路径
    private Integer deptLevel = 1; // 层级
    private Long leaderStaffId; // 负责人ID
    private Integer status = 1; // 状态
    private String effectiveDate; // 生效日期
    private String expireDate; // 失效日期
    private Integer sortNo = 0; // 排序
    private String remark; // 备注
    private Integer isDel = 0; // 逻辑删除：0否 1是
    private Integer deptType = 3; // 部门类型：1集团总部 2公司根 3部门 4班组
    private Long companyId = 0L; // 所属公司根部门ID，集团总部为0
    /** 对应大工序：1裁剪 2缝制 3剪线 4整烫 5包装 6质检；为空表示不限制（管理员/未配置部门）。允许编辑时清空。 */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Integer processStage;
}