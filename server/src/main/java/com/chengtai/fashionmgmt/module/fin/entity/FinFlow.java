package com.chengtai.fashionmgmt.module.fin.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.chengtai.fashionmgmt.common.LogicEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.math.BigDecimal;

/** 资金流水实体，对应表 ct_gm.t_fin_flow。 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ct_gm.t_fin_flow")
public class FinFlow extends LogicEntity implements com.chengtai.fashionmgmt.common.CompanyOwned {
    private Long companyId; // 所属公司ID
    @com.baomidou.mybatisplus.annotation.TableField(exist = false)
    private String companyName; // 所属公司名称（非表字段）
    @TableId(value = "fin_flow_id", type = IdType.AUTO)
    private Long id;

    private Long deptId; // 归属部门
    private String flowNo; // 流水单号
    private String businessKey; // 幂等业务键
    private Integer flowType; // 流水类型 1应收 2应付 3收款 4付款 5费用支出 6其他收入 7账户调度
    private Integer transferDir; // 调度方向 1调度转入 2调度转出，仅 flow_type=7
    private String transferPairNo; // 调度对单号，同一次调度的转入/转出流水相同
    private Long transferId; // 调度单ID 关联 t_fin_account_transfer.transfer_id
    private Integer flowCategory; // 往来类别，按 flowType 区分字典
    private Integer nodeType; // 款项类型，同 FIN_PLAN_NODE 字典：1定金/预付 2进度款/到货款 3尾款 4补款 5质保金 6检查/服务费 7首款 8中间款 9物料费用
    private Integer partnerType; // 往来类型
    private Long partnerId; // 往来对象ID
    private String partnerName; // 往来对象名称
    private String contactName; // 往来联系人快照（默认取客户/供应商档案联系人）
    private String contactPhone; // 往来联系方式快照
    private String bankName; // 收付款开户行快照
    private String bankAccount; // 收付款银行账号快照
    private Integer sourceType; // 来源类型
    private Long sourceId; // 来源单据ID
    private String sourceNo; // 来源单号
    private String bizDate; // 业务日期
    private String dueDate; // 到期日期
    private BigDecimal amount; // 发生金额（未税）
    private BigDecimal taxRate; // 税率，存比率
    private BigDecimal taxAmount; // 税额 = amount × taxRate
    private BigDecimal settledAmount; // 已核销金额（实收实付，含税）
    private Integer settleStatus; // 结清状态
    private Long sourceFlowId; // 核销对象流水
    private Long finSettleId; // 结算单
    private Long finPlanId; // 收付款计划
    private Long accountId; // 收付账户
    private Integer payMethod; // 收付方式
    private String invoiceNo; // 发票号
    private Long operatorId; // 经办人
    private Long salesmanId; // 业务员/采购员ID
    private String salesmanName; // 业务员/采购员姓名快照
    private BigDecimal invoicedAmount; // 已开票金额（价税合计），由发票回写
    private Integer creditDays; // 账期天数快照，生成时从往来档案带出
    private Integer status; // 审核状态
    private String remark; // 备注
    private String description; // 款项描述（应收/应付新增时填写，与备注分开保留）

    @TableField(exist = false)
    private BigDecimal taxInclusive; // 价税合计 = amount + taxAmount（含税口径）

    @TableField(exist = false)
    private BigDecimal balance; // 未收/未付余额（含税口径）

    @TableField(exist = false)
    private Integer overdueDays; // 实时计算的逾期天数
}
