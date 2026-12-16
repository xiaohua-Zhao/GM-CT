package com.chengtai.fashionmgmt.module.pl.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** 裁剪报工提交结果：报工批次号 + 本次生成的裁片包。 */
@Data
public class CutReportResult {

    private String reportNo; // 报工批次号
    private BigDecimal totalQty = BigDecimal.ZERO; // 合计件数
    private BigDecimal totalAmount = BigDecimal.ZERO; // 合计金额
    private String workDate; // 报工日期
    private String bedNo; // 床号
    private List<Pkg> packages = new ArrayList<>(); // 生成的包

    /** 生成的单个裁片包。 */
    @Data
    public static class Pkg {
        private Long id;
        private String packageNo;
        private String sizeCode;
        private BigDecimal qty;
        private String qrUrl;
    }
}