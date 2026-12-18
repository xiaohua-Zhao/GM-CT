package com.chengtai.fashionmgmt.module.fin.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 手工新增应收/应付请求。
 * 应收可关联订单（同一订单允许多笔应收），应付可关联采购单（同一采购单允许多笔应付）；
 * 可选关联收付款计划（多条并填分配金额）、关联结算单，并填写款项类型与描述。
 */
@Data
public class FinLedgerCreateRequest {
    private Long sourceId; // 必填：应收=销售订单ID，应付=采购单ID
    private Integer flowCategory; // 往来类别，不传按订单类型/采购类型自动带出
    private Integer nodeType; // 款项类型，取 FIN_PLAN_NODE 字典：1定金/预付 2进度款/到货款 3尾款 4补款 5质保金 6检查/服务费 7首款 8中间款 9物料费用
    private BigDecimal amount; // 未税金额，不传取订单/采购单金额
    private BigDecimal taxRate; // 税率，不传取订单/采购单税率
    private String bizDate; // 业务日期 yyyy-MM-dd，为空默认今天
    private String dueDate; // 到期日期 yyyy-MM-dd，为空默认业务日期+往来档案账期
    private String contactName; // 联系人，不传取客户/供应商档案默认联系人
    private String contactPhone; // 联系方式，不传取客户/供应商档案默认电话
    private String bankName; // 开户行，不传取客户/供应商默认银行账户
    private String bankAccount; // 银行账号，不传取客户/供应商默认银行账户
    private String remark; // 备注
    private String description; // 款项描述（未传备注时同时作为备注）
    private Long finSettleId; // 关联结算单ID（可选，须为同一往来对象的未作废结算单）
    private List<PlanAllocation> planAllocations; // 关联收付款计划及分配金额（可选，计划须属于关联单据且方向一致）

    /** 单条收付款计划的分配金额。 */
    @Data
    public static class PlanAllocation {
        private Long finPlanId; // 收付款计划ID
        private BigDecimal allocatedAmount; // 本笔应收/应付分配到该计划的金额（未税口径，不能超过计划金额）
    }
}
