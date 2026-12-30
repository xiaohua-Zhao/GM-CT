package com.chengtai.fashionmgmt.module.qc.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.chengtai.fashionmgmt.common.LogicEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/** 质检流水。 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ct_gm.t_qc_record")
public class QcRecord extends LogicEntity implements com.chengtai.fashionmgmt.common.CompanyOwned {
    private Long companyId; // 所属公司ID
    @com.baomidou.mybatisplus.annotation.TableField(exist = false)
    private String companyName; // 所属公司名称（非表字段）
    @com.baomidou.mybatisplus.annotation.TableField(exist = false)
    private String orderNo; // 订单号（列表展示用）
    @com.baomidou.mybatisplus.annotation.TableField(exist = false)
    private String taskNo; // 工序任务号（列表展示用）
    @TableId(value = "qc_record_id", type = IdType.AUTO)
    private Long id;
    private Long deptId;
    private String qcNo;
    private Integer seqNo = 1;
    private Long taskId;
    private Integer qcType = 2;
    private Long orderId;
    private Long prodPlanId;
    private Integer processStage = 5;
    private String styleCode;
    private String color;
    private String size;
    private BigDecimal qtyBatch;
    private BigDecimal qtySample;
    private BigDecimal qtyPass;
    private BigDecimal qtyReject;
    private BigDecimal defectRate;
    private String defectCode;
    private String defectName;
    private Integer defectLevel;
    private BigDecimal defectQty;
    private Integer handle = 1;
    private Integer result = 1;
    private Long inspectorId;
    private String qcDate;
    private Integer recheckFlag = 0;
    private Integer recheckResult = 0;
    private Integer status = 2;
    private String remark;
}
