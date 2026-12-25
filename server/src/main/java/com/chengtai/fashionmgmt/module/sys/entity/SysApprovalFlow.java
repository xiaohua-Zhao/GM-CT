package com.chengtai.fashionmgmt.module.sys.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.chengtai.fashionmgmt.common.LogicEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.ArrayList;
import java.util.List;

/** 审批流配置主表，对应 ct_gm.t_sys_approval_flow。 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ct_gm.t_sys_approval_flow")
public class SysApprovalFlow extends LogicEntity {
    @TableId(value = "flow_id", type = IdType.AUTO)
    private Long id;

    /** 审批编码，同一模块内唯一 */
    private String flowCode;
    /** 审批流程名称 */
    private String flowName;
    /** 使用类型，取 DICT:APPROVAL_BIZ_TYPE：1报账 2财务 3订单记录 4公共账户；仅用于展示与编码前缀 */
    private Integer flowType;
    /** 业务类型编码（如 REIMBURSE、PUBLIC_ACCOUNT），业务代码按此字段识别 */
    private String bizTypeCode;
    /** 配置方式：1按角色 2按人员 3节点自定义（混合） */
    private Integer assignMode;
    /** 状态：0初始 1已启用 2已停用 */
    private Integer status;
    private String remark;
    /** 适用公司ID（公司根部门ID），每条审批流必须归属一家公司，不存在通用审批流 */
    private Long companyId;

    /** 适用公司名称（非表字段，列表展示用） */
    @TableField(exist = false)
    private String companyName;

    /** 审批节点，按 seqNo 升序 */
    @TableField(exist = false)
    private List<SysApprovalFlowNode> nodes = new ArrayList<>();

    /** 已被单据引用的总次数（含已删除单据，用于删除限制） */
    @TableField(exist = false)
    private Long usedCount;

    /** 正在审批中的单据数量（用于编辑限制） */
    @TableField(exist = false)
    private Long runningCount;

    /** 创建人姓名 */
    @TableField(exist = false)
    private String creatorName;

    /** 当前是否允许编辑 */
    @TableField(exist = false)
    private Boolean canEdit;

    /** 当前是否允许删除 */
    @TableField(exist = false)
    private Boolean canDelete;
}
