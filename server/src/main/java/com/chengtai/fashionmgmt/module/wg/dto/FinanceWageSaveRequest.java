package com.chengtai.fashionmgmt.module.wg.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/** 财务工资单：保存管理人员绩效工资参数。 */
@Data
public class FinanceWageSaveRequest {

    /** 双月发薪周期起始月 YYYY-MM（奇数月），为空取当前周期。 */
    private String cycleStart;

    /** 管理人员绩效明细列表。 */
    private List<Item> items;

    /** 单个管理人员的绩效录入项。 */
    @Data
    public static class Item {
        /** 员工ID。 */
        private Long staffId;
        /** 本期绩效工资（手动填写）。 */
        private BigDecimal performance;
        /** 备注。 */
        private String remark;
    }
}
