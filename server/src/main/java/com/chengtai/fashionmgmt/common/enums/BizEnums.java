package com.chengtai.fashionmgmt.common.enums;

/**
 * 全系统业务状态枚举集合。
 * 状态类下拉一律使用这里的枚举，不再在前后端写死数字和中文名；
 * 纯业务选项（类型、方式、类别等）由公共信息管理（t_sys_common）维护。
 */
public final class BizEnums {

    private BizEnums() {
    }

    /** 订单状态，与 OdOrderFlowServiceImpl 的状态机保持一致。 */
    public enum OrderStatus implements CodeEnum {
        INITIAL(10, "初始"),
        REAUDIT(15, "待复议"),
        AUDITED(20, "已审核"),
        SAMPLE_GENERATING(30, "样衣生成中"),
        SAMPLE_COMPLETED(40, "样衣已完成"),
        WAIT_PRODUCING(50, "待生产"),
        PRODUCING(60, "生产中"),
        PRODUCTION_COMPLETED(70, "生产完成"),
        CLOSED(80, "已关闭"),
        PAUSED(85, "暂停"),
        PART_DELIVERED(90, "部分交付"),
        DONE(95, "已完成"),
        DELAYED(96, "延期");

        private final int value;
        private final String text;

        OrderStatus(int value, String text) {
            this.value = value;
            this.text = text;
        }

        @Override
        public int code() {
            return value;
        }

        @Override
        public String label() {
            return text;
        }

        @Override
        public int getCode() {
            return value;
        }

        @Override
        public String getLabel() {
            return text;
        }

    }

    /** 订单可做性评审结论。 */
    public enum OrderReview implements CodeEnum {
        NONE(0, "未评审"),
        PRODUCIBLE(1, "可做"),
        NOT_PRODUCIBLE(2, "不可做");

        private final int value;
        private final String text;

        OrderReview(int value, String text) {
            this.value = value;
            this.text = text;
        }

        @Override
        public int code() {
            return value;
        }

        @Override
        public String label() {
            return text;
        }

        @Override
        public int getCode() {
            return value;
        }

        @Override
        public String getLabel() {
            return text;
        }
    }

    /** 样衣状态。 */
    public enum SampleStatus implements CodeEnum {
        MAKING(1, "制作中"),
        SENT(2, "已寄出"),
        CONFIRMING(3, "客户确认中"),
        PASSED(4, "已通过"),
        REJECTED(5, "未通过"),
        VOID(6, "作废");

        private final int value;
        private final String text;

        SampleStatus(int value, String text) {
            this.value = value;
            this.text = text;
        }

        @Override
        public int code() {
            return value;
        }

        @Override
        public String label() {
            return text;
        }

        @Override
        public int getCode() {
            return value;
        }

        @Override
        public String getLabel() {
            return text;
        }
    }

    /** 生产计划状态。 */
    public enum ProdPlanStatus implements CodeEnum {
        DRAFT(1, "待下达"),
        RELEASED(2, "已下达"),
        PRODUCING(3, "生产中"),
        DONE(4, "已完工"),
        PAUSED(5, "暂停"),
        CANCELED(6, "取消"),
        REJECTED(7, "已驳回");

        private final int value;
        private final String text;

        ProdPlanStatus(int value, String text) {
            this.value = value;
            this.text = text;
        }

        @Override
        public int code() {
            return value;
        }

        @Override
        public String label() {
            return text;
        }

        @Override
        public int getCode() {
            return value;
        }

        @Override
        public String getLabel() {
            return text;
        }
    }

    /** 工序任务状态。 */
    public enum ProdTaskStatus implements CodeEnum {
        DRAFT(1, "待下发"),
        ISSUED(2, "已下发"),
        CLAIMED(3, "组长已领取"),
        PRODUCING(4, "生产中"),
        DONE(5, "已完成"),
        PAUSED(6, "暂停"),
        CANCELED(7, "取消"),
        REJECTED(8, "已驳回");

        private final int value;
        private final String text;

        ProdTaskStatus(int value, String text) {
            this.value = value;
            this.text = text;
        }

        @Override
        public int code() {
            return value;
        }

        @Override
        public String label() {
            return text;
        }

        @Override
        public int getCode() {
            return value;
        }

        @Override
        public String getLabel() {
            return text;
        }
    }

    /** 计划内工序行状态。 */
    public enum ProdProcessStatus implements CodeEnum {
        WAITING(1, "待开工"),
        RUNNING(2, "进行中"),
        DONE(3, "已完成"),
        REJECTED(4, "已驳回");

        private final int value;
        private final String text;

        ProdProcessStatus(int value, String text) {
            this.value = value;
            this.text = text;
        }

        @Override
        public int code() {
            return value;
        }

        @Override
        public String label() {
            return text;
        }

        @Override
        public int getCode() {
            return value;
        }

        @Override
        public String getLabel() {
            return text;
        }
    }

    /** 生产工序阶段。 */
    public enum ProcessStage implements CodeEnum {
        CUTTING(1, "裁剪"),
        SEWING(2, "缝制"),
        THREAD(3, "剪线"),
        IRONING(4, "整烫"),
        PACKING(5, "包装"),
        QC(6, "质检");

        private final int value;
        private final String text;

        ProcessStage(int value, String text) {
            this.value = value;
            this.text = text;
        }

        @Override
        public int code() {
            return value;
        }

        @Override
        public String label() {
            return text;
        }

        @Override
        public int getCode() {
            return value;
        }

        @Override
        public String getLabel() {
            return text;
        }
    }

    /** 领料单状态。 */
    public enum MaterialReqStatus implements CodeEnum {
        NEW(1, "待确认"),
        WAIT_OUT(2, "待出库"),
        OUT(3, "部分领料/欠料"),
        PICKED(4, "已领清"),
        VOID(5, "已作废");

        private final int value;
        private final String text;

        MaterialReqStatus(int value, String text) {
            this.value = value;
            this.text = text;
        }

        @Override
        public int code() {
            return value;
        }

        @Override
        public String label() {
            return text;
        }

        @Override
        public int getCode() {
            return value;
        }

        @Override
        public String getLabel() {
            return text;
        }
    }

    /** 物料领用申请状态。 */
    public enum MatRequisitionStatus implements CodeEnum {
        WAIT_AUDIT(1, "待审"),
        AUDITED(2, "已审"),
        ISSUED(3, "已发料"),
        VOID(4, "已作废");

        private final int value;
        private final String text;

        MatRequisitionStatus(int value, String text) {
            this.value = value;
            this.text = text;
        }

        @Override
        public int code() {
            return value;
        }

        @Override
        public String label() {
            return text;
        }

        @Override
        public int getCode() {
            return value;
        }

        @Override
        public String getLabel() {
            return text;
        }
    }

    /** 采购需求来源。 */
    public enum PurchaseSourceType implements CodeEnum {
        ORDER(1, "订单采购"),
        PLAN(2, "计划补料"),
        STOCK(3, "备货");

        private final int value;
        private final String text;

        PurchaseSourceType(int value, String text) {
            this.value = value;
            this.text = text;
        }

        @Override public int code() { return value; }
        @Override public String label() { return text; }
        @Override public int getCode() { return value; }
        @Override public String getLabel() { return text; }
    }

    /** 采购订单状态：10 待评审 15 待重新评审 20 评审通过（采购中）30 部分到货 40 已到货 50 已入库 90 已关闭。 */
    public enum PurchaseStatus implements CodeEnum {
        WAIT_AUDIT(10, "待评审"),
        RE_AUDIT(15, "待重新评审"),
        AUDITED(20, "评审通过"),
        PART_ARRIVED(30, "部分到货"),
        ARRIVED(40, "已到货"),
        STORED(50, "已入库"),
        CLOSED(90, "已关闭");

        private final int value;
        private final String text;

        PurchaseStatus(int value, String text) {
            this.value = value;
            this.text = text;
        }

        @Override
        public int code() {
            return value;
        }

        @Override
        public String label() {
            return text;
        }

        @Override
        public int getCode() {
            return value;
        }

        @Override
        public String getLabel() {
            return text;
        }
    }

    /** 采购评审方式。 */
    public enum PurchaseReviewMode implements CodeEnum {
        SUBMIT_REVIEW(1, "提交评审人评审"),
        SELF_APPROVE(2, "本人直接评审通过");

        private final int value;
        private final String text;

        PurchaseReviewMode(int value, String text) {
            this.value = value;
            this.text = text;
        }

        @Override public int code() { return value; }
        @Override public String label() { return text; }
        @Override public int getCode() { return value; }
        @Override public String getLabel() { return text; }
    }

    /** 采购到货完成方式。 */
    public enum PurchaseArriveFinishMode implements CodeEnum {
        AUTO_FULL(1, "足额自动"),
        MANUAL_CONFIRM(2, "手动确认完成");

        private final int value;
        private final String text;

        PurchaseArriveFinishMode(int value, String text) {
            this.value = value;
            this.text = text;
        }

        @Override public int code() { return value; }
        @Override public String label() { return text; }
        @Override public int getCode() { return value; }
        @Override public String getLabel() { return text; }
    }

    /** 采购到货单状态：10 待入库确认 20 部分入库 30 已入库 90 已作废。 */
    public enum ReceiptStatus implements CodeEnum {
        WAIT_CHECK(10, "待入库确认"),
        PART_PASS(20, "部分入库"),
        STORED(30, "已入库"),
        VOID(90, "已作废");

        private final int value;
        private final String text;

        ReceiptStatus(int value, String text) {
            this.value = value;
            this.text = text;
        }

        @Override
        public int code() {
            return value;
        }

        @Override
        public String label() {
            return text;
        }

        @Override
        public int getCode() {
            return value;
        }

        @Override
        public String getLabel() {
            return text;
        }
    }

    /** 其他事项类型。 */
    public enum MatterType implements CodeEnum {
        FIRE_INSPECTION(1, "消防检查整改"),
        PURCHASE_EQUIPMENT(2, "采购/设备采购计划"),
        FIXED_EXPENSE(3, "年度固定消费"),
        RISK_EXCEPTION(4, "风险/异常事项"),
        OTHER(5, "其他事项");

        private final int value;
        private final String text;

        MatterType(int value, String text) { this.value = value; this.text = text; }
        @Override public int code() { return value; }
        @Override public String label() { return text; }
        @Override public int getCode() { return value; }
        @Override public String getLabel() { return text; }
    }

    /** 其他事项重复周期（年度固定消费等）。 */
    public enum MatterRecurCycle implements CodeEnum {
        NONE(0, "不重复"),
        YEARLY(1, "每年"),
        HALF_YEARLY(2, "每半年"),
        QUARTERLY(3, "每季度"),
        MONTHLY(4, "每月");

        private final int value;
        private final String text;

        MatterRecurCycle(int value, String text) { this.value = value; this.text = text; }
        @Override public int code() { return value; }
        @Override public String label() { return text; }
        @Override public int getCode() { return value; }
        @Override public String getLabel() { return text; }
    }

    /** 其他事项风险等级。 */
    public enum MatterRiskLevel implements CodeEnum {
        NONE(0, "无风险"),
        LOW(1, "低风险"),
        MEDIUM(2, "中风险"),
        HIGH(3, "高风险");

        private final int value;
        private final String text;

        MatterRiskLevel(int value, String text) { this.value = value; this.text = text; }
        @Override public int code() { return value; }
        @Override public String label() { return text; }
        @Override public int getCode() { return value; }
        @Override public String getLabel() { return text; }
    }

    /** 其他事项状态。 */
    public enum MsOrderStatus implements CodeEnum {
        DRAFT(1, "草稿"),
        APPROVING(2, "审批中"),
        RUNNING(3, "执行中"),
        DONE(4, "已完成"),
        CANCELED(5, "取消");

        private final int value;
        private final String text;

        MsOrderStatus(int value, String text) {
            this.value = value;
            this.text = text;
        }

        @Override
        public int code() {
            return value;
        }

        @Override
        public String label() {
            return text;
        }

        @Override
        public int getCode() {
            return value;
        }

        @Override
        public String getLabel() {
            return text;
        }
    }

    /** 结算单状态。 */
    public enum FinSettleStatus implements CodeEnum {
        WAIT_CONFIRM(1, "待确认"),
        CONFIRMED(2, "已确认"),
        PART_PAID(3, "部分收付"),
        SETTLED(4, "已结清"),
        VOID(5, "作废");

        private final int value;
        private final String text;

        FinSettleStatus(int value, String text) {
            this.value = value;
            this.text = text;
        }

        @Override
        public int code() {
            return value;
        }

        @Override
        public String label() {
            return text;
        }

        @Override
        public int getCode() {
            return value;
        }

        @Override
        public String getLabel() {
            return text;
        }
    }

    /** 收付款计划状态。 */
    public enum FinPlanStatus implements CodeEnum {
        UNPAID(0, "未收付"),
        PART(1, "部分"),
        SETTLED(2, "已结清"),
        OVERDUE(3, "逾期");

        private final int value;
        private final String text;

        FinPlanStatus(int value, String text) {
            this.value = value;
            this.text = text;
        }

        @Override
        public int code() {
            return value;
        }

        @Override
        public String label() {
            return text;
        }

        @Override
        public int getCode() {
            return value;
        }

        @Override
        public String getLabel() {
            return text;
        }
    }

    /** 应收应付流水结清状态。 */
    public enum FinFlowSettleStatus implements CodeEnum {
        UNSETTLED(0, "未结"),
        PART(1, "部分结清"),
        SETTLED(2, "已结清"),
        OVERDUE(3, "逾期");

        private final int value;
        private final String text;

        FinFlowSettleStatus(int value, String text) {
            this.value = value;
            this.text = text;
        }

        @Override
        public int code() {
            return value;
        }

        @Override
        public String label() {
            return text;
        }

        @Override
        public int getCode() {
            return value;
        }

        @Override
        public String getLabel() {
            return text;
        }
    }

    /** 资金流水审核状态。 */
    public enum FinFlowStatus implements CodeEnum {
        WAIT_AUDIT(1, "待审"),
        AUDITED(2, "已审"),
        VOID(3, "作废");

        private final int value;
        private final String text;

        FinFlowStatus(int value, String text) {
            this.value = value;
            this.text = text;
        }

        @Override
        public int code() {
            return value;
        }

        @Override
        public String label() {
            return text;
        }

        @Override
        public int getCode() {
            return value;
        }

        @Override
        public String getLabel() {
            return text;
        }
    }

    /** 发票状态。 */
    public enum FinInvoiceStatus implements CodeEnum {
        WAIT_ISSUE(1, "待开票"),
        ISSUED(2, "已开票"),
        RED_REVERSED(3, "已红冲"),
        VOID(4, "作废");

        private final int value;
        private final String text;

        FinInvoiceStatus(int value, String text) {
            this.value = value;
            this.text = text;
        }

        @Override
        public int code() {
            return value;
        }

        @Override
        public String label() {
            return text;
        }

        @Override
        public int getCode() {
            return value;
        }

        @Override
        public String getLabel() {
            return text;
        }
    }

    /** 库存流水记账状态：10 待确认 20 已记账 90 已作废。 */
    public enum StockFlowStatus implements CodeEnum {
        WAIT_CONFIRM(10, "待确认"),
        BOOKED(20, "已记账"),
        VOID(90, "已作废");

        private final int value;
        private final String text;

        StockFlowStatus(int value, String text) {
            this.value = value;
            this.text = text;
        }

        @Override
        public int code() {
            return value;
        }

        @Override
        public String label() {
            return text;
        }

        @Override
        public int getCode() {
            return value;
        }

        @Override
        public String getLabel() {
            return text;
        }
    }

    /** 库存结存状态。 */
    public enum StockStatus implements CodeEnum {
        NORMAL(1, "正常"),
        FROZEN(0, "冻结");

        private final int value;
        private final String text;

        StockStatus(int value, String text) {
            this.value = value;
            this.text = text;
        }

        @Override
        public int code() {
            return value;
        }

        @Override
        public String label() {
            return text;
        }

        @Override
        public int getCode() {
            return value;
        }

        @Override
        public String getLabel() {
            return text;
        }
    }

    /** 仓库状态。 */
    public enum WarehouseStatus implements CodeEnum {
        ENABLED(1, "启用"),
        DISABLED(0, "停用");

        private final int value;
        private final String text;

        WarehouseStatus(int value, String text) {
            this.value = value;
            this.text = text;
        }

        @Override
        public int code() {
            return value;
        }

        @Override
        public String label() {
            return text;
        }

        @Override
        public int getCode() {
            return value;
        }

        @Override
        public String getLabel() {
            return text;
        }
    }

    /** 工资单状态。 */
    public enum WageBillStatus implements CodeEnum {
        DRAFT(1, "草稿"),
        WAIT_LEADER(2, "待组长确认"),
        WAIT_LABOR(3, "待劳资审核"),
        WAIT_FINANCE(4, "待财务核对"),
        WAIT_BOSS(5, "待老板批准"),
        WAIT_PAY(6, "待发放"),
        PAID(7, "已发放"),
        REJECTED(8, "驳回"),
        VOID(9, "作废");

        private final int value;
        private final String text;

        WageBillStatus(int value, String text) {
            this.value = value;
            this.text = text;
        }

        @Override
        public int code() {
            return value;
        }

        @Override
        public String label() {
            return text;
        }

        @Override
        public int getCode() {
            return value;
        }

        @Override
        public String getLabel() {
            return text;
        }
    }

    /** 工资发放批次状态。 */
    public enum WageBatchStatus implements CodeEnum {
        WAIT_FINANCE(1, "待财务"),
        CHECKED(2, "已核对"),
        APPROVED(3, "已批准"),
        PAYING(4, "发放中"),
        PAID(5, "已发放"),
        VOID(6, "作废");

        private final int value;
        private final String text;

        WageBatchStatus(int value, String text) {
            this.value = value;
            this.text = text;
        }

        @Override
        public int code() {
            return value;
        }

        @Override
        public String label() {
            return text;
        }

        @Override
        public int getCode() {
            return value;
        }

        @Override
        public String getLabel() {
            return text;
        }
    }

    /** 工资发放明细状态。 */
    public enum WageItemStatus implements CodeEnum {
        WAIT_PAY(1, "待发放"),
        PAID(2, "已发放"),
        FAILED(3, "失败");

        private final int value;
        private final String text;

        WageItemStatus(int value, String text) {
            this.value = value;
            this.text = text;
        }

        @Override
        public int code() {
            return value;
        }

        @Override
        public String label() {
            return text;
        }

        @Override
        public int getCode() {
            return value;
        }

        @Override
        public String getLabel() {
            return text;
        }
    }

    /** 计件报工批次状态。 */
    public enum PieceReportStatus implements CodeEnum {
        WAIT_AUDIT(1, "待确认"),
        AUDITED(2, "已确认"),
        SETTLED(3, "已结算"),
        REJECTED(4, "已退回");

        private final int value;
        private final String text;

        PieceReportStatus(int value, String text) {
            this.value = value;
            this.text = text;
        }

        @Override
        public int code() {
            return value;
        }

        @Override
        public String label() {
            return text;
        }

        @Override
        public int getCode() {
            return value;
        }

        @Override
        public String getLabel() {
            return text;
        }
    }

    /** 设备状态。 */
    public enum DeviceStatus implements CodeEnum {
        IN_USE(1, "在用"),
        IDLE(2, "闲置"),
        REPAIRING(3, "维修"),
        LENT(4, "借出"),
        SCRAPPED(5, "报废"),
        DISPATCHING(6, "调度中"),
        REPAIR_REPORTED(7, "报修");

        private final int value;
        private final String text;

        DeviceStatus(int value, String text) {
            this.value = value;
            this.text = text;
        }

        @Override
        public int code() {
            return value;
        }

        @Override
        public String label() {
            return text;
        }

        @Override
        public int getCode() {
            return value;
        }

        @Override
        public String getLabel() {
            return text;
        }
    }

    /** 设备日志状态。 */
    public enum DeviceLogStatus implements CodeEnum {
        DONE(1, "完成"),
        PROCESSING(2, "处理中"),
        VOID(3, "作废");

        private final int value;
        private final String text;

        DeviceLogStatus(int value, String text) {
            this.value = value;
            this.text = text;
        }

        @Override
        public int code() {
            return value;
        }

        @Override
        public String label() {
            return text;
        }

        @Override
        public int getCode() {
            return value;
        }

        @Override
        public String getLabel() {
            return text;
        }
    }

    /** 员工状态。 */
    public enum StaffStatus implements CodeEnum {
        UNENABLED(0, "未启用"),
        PROBATION(1, "试用"),
        ACTIVE(2, "在职"),
        RESIGNED(3, "离职"),
        DISABLED(4, "停用");

        /** 是否属于可参与业务选择/操作的在册员工（试用 + 在职）。 */
        public static boolean isEmployed(Integer status) {
            return PROBATION.matches(status) || ACTIVE.matches(status);
        }

        /** 是否允许登录：未启用账号可登录查看待启用提示，但不能获得任何页面权限；离职、停用禁止登录。 */
        public static boolean canLogin(Integer status) {
            return UNENABLED.matches(status) || isEmployed(status);
        }

        private final int value;
        private final String text;

        StaffStatus(int value, String text) {
            this.value = value;
            this.text = text;
        }

        @Override
        public int code() {
            return value;
        }

        @Override
        public String label() {
            return text;
        }

        @Override
        public int getCode() {
            return value;
        }

        @Override
        public String getLabel() {
            return text;
        }
    }

    /** 部门状态。 */
    public enum DeptStatus implements CodeEnum {
        ENABLED(1, "启用"),
        PENDING(2, "待生效"),
        REVOKED(3, "已撤销"),
        DISABLED(0, "停用");

        private final int value;
        private final String text;

        DeptStatus(int value, String text) {
            this.value = value;
            this.text = text;
        }

        @Override
        public int code() {
            return value;
        }

        @Override
        public String label() {
            return text;
        }

        @Override
        public int getCode() {
            return value;
        }

        @Override
        public String getLabel() {
            return text;
        }
    }

    /** 通用启用/停用状态。 */
    public enum EnableStatus implements CodeEnum {
        ENABLED(1, "启用"),
        DISABLED(0, "停用");

        private final int value;
        private final String text;

        EnableStatus(int value, String text) {
            this.value = value;
            this.text = text;
        }

        @Override
        public int code() {
            return value;
        }

        @Override
        public String label() {
            return text;
        }

        @Override
        public int getCode() {
            return value;
        }

        @Override
        public String getLabel() {
            return text;
        }
    }

    /** 款式状态。 */
    public enum StyleStatus implements CodeEnum {
        ON_SALE(1, "在售"),
        DEVELOPING(2, "开发中"),
        DISCONTINUED(0, "停产");

        private final int value;
        private final String text;

        StyleStatus(int value, String text) {
            this.value = value;
            this.text = text;
        }

        @Override
        public int code() {
            return value;
        }

        @Override
        public String label() {
            return text;
        }

        @Override
        public int getCode() {
            return value;
        }

        @Override
        public String getLabel() {
            return text;
        }
    }

    /** 供应商合作状态。 */
    public enum SupplierStatus implements CodeEnum {
        COOPERATING(1, "合作"),
        ELIMINATED(2, "淘汰"),
        DISABLED(0, "停用");

        private final int value;
        private final String text;

        SupplierStatus(int value, String text) {
            this.value = value;
            this.text = text;
        }

        @Override
        public int code() {
            return value;
        }

        @Override
        public String label() {
            return text;
        }

        @Override
        public int getCode() {
            return value;
        }

        @Override
        public String getLabel() {
            return text;
        }
    }

    /** 单位合作状态。 */
    public enum UnitStatus implements CodeEnum {
        COOPERATING(1, "合作"),
        BLACKLIST(2, "黑名单"),
        DISABLED(0, "停用");

        private final int value;
        private final String text;

        UnitStatus(int value, String text) {
            this.value = value;
            this.text = text;
        }

        @Override
        public int code() {
            return value;
        }

        @Override
        public String label() {
            return text;
        }

        @Override
        public int getCode() {
            return value;
        }

        @Override
        public String getLabel() {
            return text;
        }
    }

    /** 受托加工单状态。 */
    public enum OcInStatus implements CodeEnum {
        WAIT_ACCEPT(1, "待接单"),
        ACCEPTED(2, "已接单"),
        PRODUCING(3, "生产中"),
        DELIVERED(4, "已交付"),
        SETTLED(5, "结算完成"),
        CANCELED(6, "取消");

        private final int value;
        private final String text;

        OcInStatus(int value, String text) {
            this.value = value;
            this.text = text;
        }

        @Override
        public int code() {
            return value;
        }

        @Override
        public String label() {
            return text;
        }

        @Override
        public int getCode() {
            return value;
        }

        @Override
        public String getLabel() {
            return text;
        }
    }

    /** 委外加工单状态。 */
    public enum OcOutStatus implements CodeEnum {
        WAIT_SEND(1, "待发出"),
        SENT(2, "已发出"),
        PROCESSING(3, "加工中"),
        BACK(4, "已回货"),
        SETTLED(5, "结算完成"),
        CANCELED(6, "取消");

        private final int value;
        private final String text;

        OcOutStatus(int value, String text) {
            this.value = value;
            this.text = text;
        }

        @Override
        public int code() {
            return value;
        }

        @Override
        public String label() {
            return text;
        }

        @Override
        public int getCode() {
            return value;
        }

        @Override
        public String getLabel() {
            return text;
        }
    }

    /** 委外排产执行状态。 */
    public enum ScheduleStatus implements CodeEnum {
        PENDING(0, "未执行"),
        EXECUTED(1, "已执行"),
        OVERDUE(2, "逾期");

        private final int value;
        private final String text;

        ScheduleStatus(int value, String text) {
            this.value = value;
            this.text = text;
        }

        @Override
        public int code() {
            return value;
        }

        @Override
        public String label() {
            return text;
        }

        @Override
        public int getCode() {
            return value;
        }

        @Override
        public String getLabel() {
            return text;
        }
    }

    /** 发货单状态。 */
    public enum DeliveryStatus implements CodeEnum {
        DRAFT(1, "草稿"),
        OUT(2, "已出库"),
        SENT(3, "已发出"),
        SIGNED(4, "已签收"),
        ABNORMAL(5, "异常"),
        VOID(6, "作废");

        private final int value;
        private final String text;

        DeliveryStatus(int value, String text) {
            this.value = value;
            this.text = text;
        }

        @Override
        public int code() {
            return value;
        }

        @Override
        public String label() {
            return text;
        }

        @Override
        public int getCode() {
            return value;
        }

        @Override
        public String getLabel() {
            return text;
        }
    }

    /** 发货签收状态。 */
    public enum DeliverySignStatus implements CodeEnum {
        UNSIGNED(0, "未签收"),
        SIGNED(1, "已签收"),
        ABNORMAL(2, "异常");

        private final int value;
        private final String text;

        DeliverySignStatus(int value, String text) {
            this.value = value;
            this.text = text;
        }

        @Override
        public int code() {
            return value;
        }

        @Override
        public String label() {
            return text;
        }

        @Override
        public int getCode() {
            return value;
        }

        @Override
        public String getLabel() {
            return text;
        }
    }

    /** 质检录入状态。 */
    public enum QcRecordStatus implements CodeEnum {
        DRAFT(1, "草稿"),
        SUBMITTED(2, "已提交"),
        VOID(3, "作废");

        private final int value;
        private final String text;

        QcRecordStatus(int value, String text) {
            this.value = value;
            this.text = text;
        }

        @Override
        public int code() {
            return value;
        }

        @Override
        public String label() {
            return text;
        }

        @Override
        public int getCode() {
            return value;
        }

        @Override
        public String getLabel() {
            return text;
        }
    }

    /** 返修单状态。 */
    public enum RepairStatus implements CodeEnum {
        WAIT_REPAIR(1, "待返修"),
        REPAIRING(2, "返修中"),
        DONE(3, "已完工"),
        SCRAPPED(4, "判报废");

        private final int value;
        private final String text;

        RepairStatus(int value, String text) {
            this.value = value;
            this.text = text;
        }

        @Override
        public int code() {
            return value;
        }

        @Override
        public String label() {
            return text;
        }

        @Override
        public int getCode() {
            return value;
        }

        @Override
        public String getLabel() {
            return text;
        }
    }

    /** 质检结果状态（工序任务 qc_status）。 */
    public enum QcStatus implements CodeEnum {
        NONE(0, "未检"),
        WAIT_CHECK(1, "待检"),
        PASSED(2, "已检合格"),
        FAILED(3, "已检不合格"),
        REPAIRING(4, "返修中");

        private final int value;
        private final String text;

        QcStatus(int value, String text) {
            this.value = value;
            this.text = text;
        }

        @Override
        public int code() {
            return value;
        }

        @Override
        public String label() {
            return text;
        }

        @Override
        public int getCode() {
            return value;
        }

        @Override
        public String getLabel() {
            return text;
        }
    }

    /** 样衣客户确认结果。 */
    public enum SampleConfirmResult implements CodeEnum {
        WAIT(0, "待确认"),
        PASSED(1, "通过"),
        REJECTED(2, "不通过");

        private final int value;
        private final String text;

        SampleConfirmResult(int value, String text) {
            this.value = value;
            this.text = text;
        }

        @Override
        public int code() {
            return value;
        }

        @Override
        public String label() {
            return text;
        }

        @Override
        public int getCode() {
            return value;
        }

        @Override
        public String getLabel() {
            return text;
        }
    }

    /** 任务拆分子行状态。 */
    public enum TaskSubStatus implements CodeEnum {
        WAIT(1, "待生产"),
        PRODUCING(2, "生产中"),
        DONE(3, "已完成");

        private final int value;
        private final String text;

        TaskSubStatus(int value, String text) {
            this.value = value;
            this.text = text;
        }

        @Override
        public int code() {
            return value;
        }

        @Override
        public String label() {
            return text;
        }

        @Override
        public int getCode() {
            return value;
        }

        @Override
        public String getLabel() {
            return text;
        }
    }

    /** 人员/角色/部门类关系状态。 */
    public enum RelationStatus implements CodeEnum {
        ACTIVE(1, "有效"),
        RELEASED(0, "已解除");

        private final int value;
        private final String text;

        RelationStatus(int value, String text) {
            this.value = value;
            this.text = text;
        }

        @Override
        public int code() {
            return value;
        }

        @Override
        public String label() {
            return text;
        }

        @Override
        public int getCode() {
            return value;
        }

        @Override
        public String getLabel() {
            return text;
        }
    }

    /** 质检结论。 */
    public enum QcInspectionResult implements CodeEnum {
        PASSED(1, "合格"),
        FAILED(2, "不合格");

        private final int value;
        private final String text;

        QcInspectionResult(int value, String text) {
            this.value = value;
            this.text = text;
        }

        @Override
        public int code() {
            return value;
        }

        @Override
        public String label() {
            return text;
        }

        @Override
        public int getCode() {
            return value;
        }

        @Override
        public String getLabel() {
            return text;
        }
    }

    /** 返修复检结果。 */
    public enum QcRecheckResult implements CodeEnum {
        WAIT(0, "待复检"),
        PASSED(1, "合格"),
        FAILED(2, "仍不合格");

        private final int value;
        private final String text;

        QcRecheckResult(int value, String text) {
            this.value = value;
            this.text = text;
        }

        @Override
        public int code() {
            return value;
        }

        @Override
        public String label() {
            return text;
        }

        @Override
        public int getCode() {
            return value;
        }

        @Override
        public String getLabel() {
            return text;
        }
    }

    /** 资金流水类型。 */
    public enum FinFlowType implements CodeEnum {
        RECEIVABLE(1, "应收"),
        PAYABLE(2, "应付"),
        RECEIPT(3, "收款"),
        PAYMENT(4, "付款"),
        EXPENSE(5, "费用支出"),
        OTHER_INCOME(6, "其他收入"),
        TRANSFER(7, "账户调度");

        private final int value;
        private final String text;

        FinFlowType(int value, String text) {
            this.value = value;
            this.text = text;
        }

        @Override
        public int code() {
            return value;
        }

        @Override
        public String label() {
            return text;
        }

        @Override
        public int getCode() {
            return value;
        }

        @Override
        public String getLabel() {
            return text;
        }
    }

    /** 领料行类型。 */
    public enum MaterialReqType implements CodeEnum {
        MAIN(1, "主料"),
        AUXILIARY(2, "辅料"),
        SUPPLEMENT(3, "补料");

        private final int value;
        private final String text;

        MaterialReqType(int value, String text) {
            this.value = value;
            this.text = text;
        }

        @Override
        public int code() {
            return value;
        }

        @Override
        public String label() {
            return text;
        }

        @Override
        public int getCode() {
            return value;
        }

        @Override
        public String getLabel() {
            return text;
        }
    }

    /** 库存流水方向。 */
    public enum StockDirection implements CodeEnum {
        IN(1, "入库"),
        OUT(2, "出库");

        private final int value;
        private final String text;

        StockDirection(int value, String text) {
            this.value = value;
            this.text = text;
        }

        @Override
        public int code() {
            return value;
        }

        @Override
        public String label() {
            return text;
        }

        @Override
        public int getCode() {
            return value;
        }

        @Override
        public String getLabel() {
            return text;
        }
    }

    /** 库存物品类型。 */
    public enum StockItemType implements CodeEnum {
        MATERIAL(1, "材料"),
        FINISHED(2, "成品");

        private final int value;
        private final String text;

        StockItemType(int value, String text) {
            this.value = value;
            this.text = text;
        }

        @Override
        public int code() {
            return value;
        }

        @Override
        public String label() {
            return text;
        }

        @Override
        public int getCode() {
            return value;
        }

        @Override
        public String getLabel() {
            return text;
        }
    }

    /** 库存流水业务类型。 */
    public enum StockBizType implements CodeEnum {
        PURCHASE_OR_PICK(1, "采购/领料"),
        FINISHED_OR_DELIVERY(2, "成品/销售"),
        RETURN_OR_OUTSOURCE(3, "退货/委外发料"),
        OTHER(4, "其他"),
        INVENTORY_PROFIT_LOSS(5, "盘盈/盘亏");

        private final int value;
        private final String text;

        StockBizType(int value, String text) {
            this.value = value;
            this.text = text;
        }

        @Override
        public int code() {
            return value;
        }

        @Override
        public String label() {
            return text;
        }

        @Override
        public int getCode() {
            return value;
        }

        @Override
        public String getLabel() {
            return text;
        }
    }

    /** 库存流水来源类型。 */
    public enum StockSourceType implements CodeEnum {
        PURCHASE(1, "采购单"),
        PRODUCTION_PLAN(2, "生产计划"),
        OUTSOURCE(3, "委外单"),
        REQUISITION(4, "领料单"),
        DELIVERY(5, "发货单"),
        NONE(6, "无来源");

        private final int value;
        private final String text;

        StockSourceType(int value, String text) {
            this.value = value;
            this.text = text;
        }

        @Override
        public int code() {
            return value;
        }

        @Override
        public String label() {
            return text;
        }

        @Override
        public int getCode() {
            return value;
        }

        @Override
        public String getLabel() {
            return text;
        }
    }

    /** 报账单状态。30 待财务审核仅用于兼容旧固定审批流程的历史单据。 */
    public enum ReimburseStatus implements CodeEnum {
        INITIAL(10, "初始"),
        WAIT_APPROVE(20, "审批中"),
        REJECTED(25, "已驳回"),
        WAIT_FINANCE(30, "待财务审核"),
        APPROVED(40, "审核通过"),
        REIMBURSED(50, "已报销");

        private final int value;
        private final String text;

        ReimburseStatus(int value, String text) {
            this.value = value;
            this.text = text;
        }

        @Override
        public int code() {
            return value;
        }

        @Override
        public String label() {
            return text;
        }

        @Override
        public int getCode() {
            return value;
        }

        @Override
        public String getLabel() {
            return text;
        }
    }

    /** 报账驳回阶段。 */
    public enum ReimburseRejectStage implements CodeEnum {
        SUPERVISOR(1, "上级审核"),
        FINANCE(2, "财务审核");

        private final int value;
        private final String text;

        ReimburseRejectStage(int value, String text) {
            this.value = value;
            this.text = text;
        }

        @Override
        public int code() {
            return value;
        }

        @Override
        public String label() {
            return text;
        }

        @Override
        public int getCode() {
            return value;
        }

        @Override
        public String getLabel() {
            return text;
        }
    }

    /** 审批流状态：刚创建为初始，启动后才能被单据选用。 */
    public enum ApprovalFlowStatus implements CodeEnum {
        INITIAL(0, "初始"),
        ENABLED(1, "已启用"),
        DISABLED(2, "已停用");

        private final int value;
        private final String text;

        ApprovalFlowStatus(int value, String text) {
            this.value = value;
            this.text = text;
        }

        @Override
        public int code() {
            return value;
        }

        @Override
        public String label() {
            return text;
        }

        @Override
        public int getCode() {
            return value;
        }

        @Override
        public String getLabel() {
            return text;
        }
    }

    /** 审批流节点配置方式。 */
    public enum ApprovalAssignMode implements CodeEnum {
        ROLE(1, "按角色"),
        STAFF(2, "按人员"),
        CUSTOM(3, "节点自定义");

        private final int value;
        private final String text;

        ApprovalAssignMode(int value, String text) {
            this.value = value;
            this.text = text;
        }

        @Override
        public int code() {
            return value;
        }

        @Override
        public String label() {
            return text;
        }

        @Override
        public int getCode() {
            return value;
        }

        @Override
        public String getLabel() {
            return text;
        }
    }

    /** 单据审批节点记录状态。 */
    public enum ApprovalNodeStatus implements CodeEnum {
        PENDING(0, "待审批"),
        APPROVED(1, "已通过"),
        REJECTED(2, "已驳回"),
        TERMINATED(3, "已终止");

        private final int value;
        private final String text;

        ApprovalNodeStatus(int value, String text) {
            this.value = value;
            this.text = text;
        }

        @Override
        public int code() {
            return value;
        }

        @Override
        public String label() {
            return text;
        }

        @Override
        public int getCode() {
            return value;
        }

        @Override
        public String getLabel() {
            return text;
        }
    }

    /** 报账关联单据类型。 */
    public enum ReimburseRelatedType implements CodeEnum {
        ORDER(1, "订单"),
        PURCHASE(2, "采购单"),
        OTHER_ORDER(3, "其他事项");

        private final int value;
        private final String text;

        ReimburseRelatedType(int value, String text) {
            this.value = value;
            this.text = text;
        }

        @Override
        public int code() {
            return value;
        }

        @Override
        public String label() {
            return text;
        }

        @Override
        public int getCode() {
            return value;
        }

        @Override
        public String getLabel() {
            return text;
        }
    }
}
