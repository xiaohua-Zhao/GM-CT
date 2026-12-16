package com.chengtai.fashionmgmt.module.pl.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 裁剪报工页初始化数据：可选计划、默认款式信息、规格字典、可代报组员。
 */
@Data
public class CutReportContext {

    private Long staffId; // 当前登录人
    private String staffName; // 当前登录人姓名
    private Long deptId; // 所属组
    private String deptName; // 组名
    private String role; // 角色 PROD/LEADER/WORKER
    private boolean canProxy; // 是否可代报（组长/生产部）
    private String workDate; // 默认报工日期
    private String bedNo; // 建议床号
    private String qrBaseUrl; // 二维码基础地址

    private List<PlanOption> plans = new ArrayList<>(); // 可报裁剪的计划
    private List<String> sizes = new ArrayList<>(); // 规格字典
    private List<StaffOption> staffs = new ArrayList<>(); // 可代报组员

    /** 可报计划。 */
    @Data
    public static class PlanOption {
        private Long prodPlanId;
        private String prodPlanNo;
        private Long orderId;
        private String orderNo;
        private String styleCode;
        private String styleName;
        private String partName; // 推断部位
        private String color; // 推断颜色
        private Long planProcessId; // 裁剪工序
        private String processName;
        private BigDecimal price; // 单价
        private BigDecimal qtyPlan; // 计划件数
        private BigDecimal qtyDone; // 已完成
        private BigDecimal qtyLeft; // 剩余可报
        private java.util.List<String> sizeOptions; // 该款订单明细里的规格
    }

    /** 可代报的组员。 */
    @Data
    public static class StaffOption {
        private Long staffId;
        private String staffName;
        private String staffCode;
    }
}