package com.chengtai.fashionmgmt.module.pl.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 裁剪报工提交请求：一次可录多行规格，每行生成一条报工与一个裁片包。
 */
@Data
public class CutReportRequest {

    /** 生产计划ID。 */
    private Long prodPlanId;

    /** 裁剪工序ID，为空时由服务端按计划的裁剪工序自动定位。 */
    private Long planProcessId;

    /** 经办人（工资归属工人）。 */
    private Long staffId;

    /** 记录人（组长代录时为自己），为空时取当前登录人。 */
    private Long leaderId;

    /** 报工日期 yyyy-MM-dd，为空取当天。 */
    private String workDate;

    /** 部位，为空时按订单明细推断。 */
    private String partName;

    /** 床号，为空时按当天顺序自动编号。 */
    private String bedNo;

    /** 颜色，为空时按订单明细取。 */
    private String color;

    /** 面料。 */
    private String fabric;

    /** 备注。 */
    private String remark;

    /** 规格明细行。 */
    private List<Line> lines = new ArrayList<>();

    /** 一行规格。 */
    @Data
    public static class Line {
        /** 规格编码，允许为空。 */
        private String sizeCode;
        /** 完成件数。 */
        private BigDecimal qty;
        /** 不合格件数。 */
        private BigDecimal qtyReject;
        /** 单行备注。 */
        private String remark;
    }
}