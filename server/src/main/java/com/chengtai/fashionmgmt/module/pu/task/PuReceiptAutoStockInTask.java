package com.chengtai.fashionmgmt.module.pu.task;

import com.chengtai.fashionmgmt.module.pu.service.PuReceiptService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** 采购到货超过24小时未操作时自动确认入库。 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PuReceiptAutoStockInTask {
    private final PuReceiptService receiptService;

    /** 每5分钟扫描一次；单次最多处理50张，避免长事务。 */
    @Scheduled(fixedDelayString = "${app.purchase.auto-stock-in-scan-ms:300000}")
    public void autoStockIn() {
        try {
            int count = receiptService.autoConfirmDue(50);
            if (count > 0) log.info("[PU_RECEIPT][AUTO_STOCK_IN][TASK] confirmed={}", count);
        } catch (Exception ex) {
            log.error("[PU_RECEIPT][AUTO_STOCK_IN][TASK][FAILED]", ex);
        }
    }
}