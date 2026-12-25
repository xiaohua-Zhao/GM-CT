package com.chengtai.fashionmgmt.module.pu.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.chengtai.fashionmgmt.common.LogicEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 采购到货单。 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ct_gm.t_pu_receipt")
public class PuReceipt extends LogicEntity implements com.chengtai.fashionmgmt.common.CompanyOwned {
    private Long companyId; // 所属公司ID
    @com.baomidou.mybatisplus.annotation.TableField(exist = false)
    private String companyName; // 所属公司名称（非表字段）
    @TableId(value = "receipt_id", type = IdType.AUTO)
    private Long id;
    private Long deptId;
    private String receiptNo;
    private Long poId;
    private Long supplierId;
    private Long warehouseId;
    private String receiptDate;
    private String autoConfirmDeadline;
    private Integer confirmMode = 1;
    private Long confirmedBy;
    private String confirmedAt;
    private String autoConfirmedAt;
    private Integer autoConfirmStatus = 0;
    private Integer status;
    private Long inspectorId;
    private String stockInNo;
    private String remark;
}
