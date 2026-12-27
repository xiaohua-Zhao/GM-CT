package com.chengtai.fashionmgmt.module.pl.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** 二维码详情 / 扫码页视图（含工序进度与标红原因）。 */
@Data
public class QrCodeDetail {

    private Long qrId;
    private String qrNo;
    private Long orderId;
    private String orderNo;
    private Long styleId;
    private String styleCode;
    private String styleName;
    private BigDecimal totalQty;
    private BigDecimal packQty;
    private Integer packTotal;
    private BigDecimal lastPackQty;
    private String qrUrl;
    private Integer status;
    private String statusName;
    private String remark;
    private String createdAt;
    private String updatedAt;

    /** 当前登录人（用于手机端判断是否显示撤销）。 */
    private Long currentStaffId;
    private String currentStaffName;
    private boolean canAudit;
    /** 当前登录人所属部门及部门配置的大工序：配置后扫码页只展示并只允许报该大工序下的小工序。 */
    private Long currentDeptId;
    private String currentDeptName;
    /** 当前部门是否已配置对应大工序；普通工人未配置时不允许任选全部工序。 */
    private boolean stageConfigured;
    private Integer allowedProcessStage;
    private String allowedStageName;

    private List<ProcessView> processes = new ArrayList<>();
    private List<ScanView> scans = new ArrayList<>();

    @Data
    public static class ProcessView {
        private Long id;
        private Long styleProcessId;
        private Long processId;
        private String processName;
        private Integer processStage;
        private String stageName;
        private Integer seqNo;
        private BigDecimal piecePrice;
        private BigDecimal qtyPlan;
        private BigDecimal qtyDone;
        private BigDecimal qtyRemain;
        private Integer packDone;
        private Integer packTotal;
        private Integer status;
        private String statusName;
        /** 本次扫码将记录的件数（正常为分包量，最后一包为余数）。 */
        private BigDecimal nextQty;
        /** 下一包序号。 */
        private Integer nextPackNo;
        /** 是否可继续扫码。 */
        private boolean canScan;
        /** 后道是否超过前道。 */
        private boolean exceeded;
        /** 标红原因（写清哪个工序超过哪个、超多少）。 */
        private String warnText;
        private String previousProcessName;
        private BigDecimal previousQtyDone;
        private BigDecimal overQty;
    }

    @Data
    public static class ScanView {
        private Long scanId;
        private Long qrProcessId;
        private String processName;
        private Long staffId;
        private String staffName;
        private String workDate;
        private BigDecimal qty;
        private Integer packNo;
        private Integer source;
        private String sourceName;
        private Integer status;
        private String statusName;
        private Long reportId;
        private Integer reportStatus;
        private String reportStatusName;
        private String revokedAt;
        private String remark;
        private String createdAt;
    }
}