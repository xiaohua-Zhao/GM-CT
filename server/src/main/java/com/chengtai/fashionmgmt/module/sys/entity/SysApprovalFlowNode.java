package com.chengtai.fashionmgmt.module.sys.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.chengtai.fashionmgmt.common.LogicEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 审批流节点表，对应 ct_gm.t_sys_approval_flow_node。 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ct_gm.t_sys_approval_flow_node")
public class SysApprovalFlowNode extends LogicEntity {
    @TableId(value = "node_id", type = IdType.AUTO)
    private Long id;

    private Long flowId;
    /** 节点顺序，从 1 开始 */
    private Integer seqNo;
    /** 节点名称 */
    private String nodeName;
    /** 节点类型：1按角色 2按人员 */
    private Integer assignType;
    private Long roleId;
    private String roleName;
    private Long staffId;
    private String staffName;
}
