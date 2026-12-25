package com.chengtai.fashionmgmt.module.qc.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.chengtai.fashionmgmt.common.LogicEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/** 返修单。 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ct_gm.t_qc_repair")
public class QcRepair extends LogicEntity implements com.chengtai.fashionmgmt.common.CompanyOwned {
    private Long companyId; // 所属公司ID
    @com.baomidou.mybatisplus.annotation.TableField(exist = false)
    private String companyName; // 所属公司名称（非表字段）
    @TableId(value = "qc_repair_id", type = IdType.AUTO)
    private Long id;
    private Long deptId;
    private String repairNo;
    private Long qcRecordId;
    private Integer sourceSeqNo;
    private Long orderId;
    private Long prodPlanId;
    private String styleCode;
    private String color;
    private String size;
    private BigDecimal qty;
    private String reason;
    private Integer repairStage = 2;
    private Long repairDeptId;
    private Long workerId;
    private String startDate;
    private String endDate;
    private Integer recheckResult = 0;
    private Integer status = 1;
    private String remark;
}
