package com.chengtai.fashionmgmt.module.pl.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.chengtai.fashionmgmt.common.LogicEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * 生产领料明细实体，对应表 ct_gm.t_pl_material_req。
 * <p>
 * 单表设计：一行即一条领料明细，同一张领料单由 req_no + seq_no 归组（唯一键 uk_req_seq），
 * 同单内 req_type / status / stock_out_no / issue_date 整体一致。
 * 保存只做登记；计划下发时按领料单生成"待确认"的出库流水，库存在出入库流水确认时才校验并扣减。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ct_gm.t_pl_material_req")
public class PlMaterialReq extends LogicEntity implements com.chengtai.fashionmgmt.common.CompanyOwned {
    private Long companyId; // 所属公司ID
    @com.baomidou.mybatisplus.annotation.TableField(exist = false)
    private String companyName; // 所属公司名称（非表字段）

    @TableId(value = "material_req_id", type = IdType.AUTO)
    private Long id;

    private Long deptId; // 归属部门
    private String reqNo; // 领料单号，同一次申请共用
    private Integer seqNo; // 行号
    private Long prodPlanId; // 计划ID
    private Long orderId; // 订单ID（冗余便于核算）
    private Long orderItemId; // 订单明细ID
    private String styleCode; // 款号快照
    private Integer processStage; // 工序类型
    private Integer reqType; // 领料类型：1主料 2辅料 3补料
    private Integer itemType; // 行类型：1主料 2辅料 3补料，允许一张单里混填
    private String reqDate; // 申请日期
    private Long applicantId; // 申请人
    private Long warehouseId; // 发料仓库
    private String issueDate; // 发料日期
    private Integer status; // 1新建/待确认 2待出库 3部分领料/欠料 4已领清 5作废
    private String stockOutNo; // 回写的出库单号（最近一次）
    private Integer orderSource; // 来源：1下发自动生成 2继续领料复制
    private String sourceReqNo; // 继续领料时来源领料单号
    private BigDecimal qtyShortage; // 累计登记欠料数量
    private BigDecimal qtyShortageIssued; // 欠料累计补发数量
    private BigDecimal qtyShortageClosed; // 欠料累计核销数量
    private BigDecimal qtyReturned; // 累计退料数量
    private Integer shortageStatus; // 0无欠料 1欠料中 2部分补齐 3已结清 4已核销
    private String shortageRemark; // 欠料原因/核销说明
    private Long materialId; // 材料ID
    private String part; // 使用部位
    private String color; // 颜色
    private String unit; // 单位
    private BigDecimal qtyReq; // 申请数量
    private BigDecimal qtyIssued; // 实发数量
    private BigDecimal price; // 单价（成本核算快照）
    private BigDecimal amount; // 金额 = 实发 × 单价
    private String remark; // 备注

    /** 材料编码，查询时关联 t_sys_material 带出，不落库。 */
    @TableField(exist = false)
    private String materialCode;

    /** 材料名称，查询时关联 t_sys_material 带出，不落库。 */
    @TableField(exist = false)
    private String materialName;
}
