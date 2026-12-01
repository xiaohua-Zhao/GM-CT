package com.chengtai.fashionmgmt.module.pu.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/** 创建并确认采购到货单。 */
@Data
public class PuReceiptCreateRequest {
    private Long poId;
    private Long warehouseId;
    private String receiptDate;
    private Long inspectorId;
    private String remark;
    private List<Item> items;

    @Data
    public static class Item {
        private Long poItemId;
        private BigDecimal qty;
        private BigDecimal qtyPass;
        private BigDecimal qtyReject;
        private BigDecimal price;
        private String batchNo;
        private String remark;
    }
}
