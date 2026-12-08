package com.chengtai.fashionmgmt.module.pu.service;

import com.chengtai.fashionmgmt.common.AbstractBaseService;
import com.chengtai.fashionmgmt.common.BusinessValidationException;
import com.chengtai.fashionmgmt.common.ForbiddenException;
import com.chengtai.fashionmgmt.common.enums.BizEnums;
import com.chengtai.fashionmgmt.module.auth.context.LoginUserContext;
import com.chengtai.fashionmgmt.module.auth.security.DataScopeService;
import com.chengtai.fashionmgmt.module.fin.service.FinanceIntegrationService;
import com.chengtai.fashionmgmt.module.pu.dto.PuReceiptCreateRequest;
import com.chengtai.fashionmgmt.module.pu.entity.PuOrder;
import com.chengtai.fashionmgmt.module.pu.entity.PuOrderItem;
import com.chengtai.fashionmgmt.module.pu.entity.PuReceipt;
import com.chengtai.fashionmgmt.module.pu.entity.PuReceiptItem;
import com.chengtai.fashionmgmt.module.pu.mapper.PuOrderItemMapper;
import com.chengtai.fashionmgmt.module.pu.mapper.PuOrderMapper;
import com.chengtai.fashionmgmt.module.pu.mapper.PuReceiptItemMapper;
import com.chengtai.fashionmgmt.module.pu.mapper.PuReceiptMapper;
import com.chengtai.fashionmgmt.module.st.entity.StFlow;
import com.chengtai.fashionmgmt.module.st.mapper.StFlowMapper;
import com.chengtai.fashionmgmt.module.st.service.StFlowService;
import com.chengtai.fashionmgmt.module.st.entity.StWarehouse;
import com.chengtai.fashionmgmt.module.st.mapper.StWarehouseMapper;
import com.chengtai.fashionmgmt.module.sys.entity.SysMaterial;
import com.chengtai.fashionmgmt.module.sys.entity.SysSupplier;
import com.chengtai.fashionmgmt.module.sys.mapper.SysMaterialMapper;
import com.chengtai.fashionmgmt.module.sys.mapper.SysSupplierMapper;
import com.chengtai.fashionmgmt.module.sys.service.CodeGeneratorService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** 采购到货、验收入库、采购到货进度和应付生成。 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PuReceiptService extends AbstractBaseService<PuReceiptMapper, PuReceipt> {
    private final PuReceiptMapper receiptMapper;
    private final PuReceiptItemMapper receiptItemMapper;
    private final PuOrderMapper poMapper;
    private final PuOrderItemMapper poItemMapper;
    private final SysSupplierMapper supplierMapper;
    private final SysMaterialMapper materialMapper;
    private final StFlowMapper flowMapper;
    private final StFlowService flowService;
    private final StWarehouseMapper warehouseMapper;
    private final CodeGeneratorService codeGeneratorService;
    private final FinanceIntegrationService financeIntegrationService;
    private final DataScopeService dataScopeService;

    public List<PuReceiptItem> items(Long receiptId) {
        return receiptItemMapper.listByReceiptId(receiptId);
    }

    /** 登记到货并生成待确认入库流水；库存、应付和采购到货进度在确认入库时才回写。 */
    @Transactional
    public PuReceipt createAndConfirm(PuReceiptCreateRequest request) {
        PuOrder po = request == null || request.getPoId() == null ? null : poMapper.selectById(request.getPoId());
        if (po == null) throw new BusinessValidationException("采购订单不存在");
        if (!dataScopeService.canAccess(po)) throw new ForbiddenException("无权操作该采购订单");
        if (request.getItems() == null || request.getItems().isEmpty()) throw new BusinessValidationException("请录用到货明细");

        Long warehouseId = request.getWarehouseId();
        if (warehouseId == null) {
            StWarehouse virtual = warehouseMapper.findDefaultVirtual();
            if (virtual == null) throw new BusinessValidationException("未配置默认虚拟仓，请先在仓库管理中设置虚拟仓");
            warehouseId = virtual.getId();
        }

        PuReceipt receipt = new PuReceipt();
        receipt.setDeptId(po.getDeptId());
        receipt.setReceiptNo(codeGeneratorService.generate("PU_RECEIPT").getPreviewCode());
        receipt.setPoId(po.getId());
        receipt.setSupplierId(po.getSupplierId());
        receipt.setWarehouseId(warehouseId);
        receipt.setReceiptDate(StringUtils.hasText(request.getReceiptDate()) ? request.getReceiptDate() : LocalDate.now().toString());
        receipt.setStatus(BizEnums.ReceiptStatus.WAIT_CHECK.getCode());
        receipt.setConfirmMode(1);
        receipt.setAutoConfirmStatus(0);
        receipt.setAutoConfirmDeadline(LocalDateTime.now().plusHours(24).format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        receipt.setInspectorId(request.getInspectorId() == null ? currentUserId() : request.getInspectorId());
        receipt.setRemark(request.getRemark());
        receiptMapper.insert(receipt);

        for (PuReceiptCreateRequest.Item input : request.getItems()) {
            PuOrderItem poItem = poItemMapper.selectById(input.getPoItemId());
            if (poItem == null || !poItem.getPoId().equals(po.getId())) {
                throw new BusinessValidationException("采购明细不属于当前采购单");
            }
            BigDecimal qty = value(input.getQty());
            if (qty.signum() <= 0) throw new BusinessValidationException("到货数量必须大于0");
            BigDecimal received = value(poItem.getQtyReceived());
            if (qty.compareTo(value(poItem.getQty()).subtract(received)) > 0) {
                throw new BusinessValidationException("到货数量超过采购未到货数量");
            }
            BigDecimal pass = input.getQtyPass() == null ? qty : value(input.getQtyPass());
            BigDecimal reject = input.getQtyReject() == null ? qty.subtract(pass) : value(input.getQtyReject());
            if (pass.signum() < 0 || reject.signum() < 0 || pass.add(reject).compareTo(qty) != 0) {
                throw new BusinessValidationException("合格数量与不合格数量合计必须等于到货数量");
            }
            BigDecimal price = input.getPrice() == null ? value(poItem.getPrice()) : value(input.getPrice());
            PuReceiptItem item = new PuReceiptItem();
            item.setDeptId(po.getDeptId());
            item.setReceiptId(receipt.getId());
            item.setPoItemId(poItem.getId());
            item.setMaterialId(poItem.getMaterialId());
            item.setQty(qty);
            item.setQtyPass(pass);
            item.setQtyReject(reject);
            item.setPrice(price);
            item.setAmount(money(pass.multiply(price)));
            item.setBatchNo(input.getBatchNo());
            item.setRemark(input.getRemark());
            receiptItemMapper.insert(item);
        }
        String stockFlowNo = codeGeneratorService.generate("STOCK_FLOW").getPreviewCode();
        int seq = createPendingStockFlows(receipt, items(receipt.getId()), stockFlowNo);
        receipt.setStockInNo(seq > 1 ? stockFlowNo : null);
        receiptMapper.updateById(receipt);
        log.info("[PU_RECEIPT][ARRIVAL] receiptId={} receiptNo={} warehouseId={} autoDeadline={}", receipt.getId(), receipt.getReceiptNo(), warehouseId, receipt.getAutoConfirmDeadline());
        return receiptMapper.selectById(receipt.getId());
    }

    @Transactional
    public PuReceipt confirm(Long receiptId) {
        return confirmInternal(receiptId, false);
    }

    /** 自动入库扫描：抢占到货单后调用与手工确认相同的库存/应付逻辑。 */
    @Transactional
    public int autoConfirmDue(int limit) {
        int success = 0;
        for (PuReceipt due : receiptMapper.listDueAutoConfirm(limit)) {
            if (receiptMapper.claimAutoConfirm(due.getId()) != 1) continue;
            try {
                confirmInternal(due.getId(), true);
                receiptMapper.markAutoConfirmResult(due.getId(), 2);
                success++;
            } catch (Exception ex) {
                receiptMapper.markAutoConfirmResult(due.getId(), 3);
                log.error("[PU_RECEIPT][AUTO_CONFIRM][FAILED] receiptId={} reason={}", due.getId(), ex.getMessage(), ex);
            }
        }
        return success;
    }

    private PuReceipt confirmInternal(Long receiptId, boolean automatic) {
        PuReceipt receipt = receiptMapper.selectById(receiptId);
        if (receipt == null) throw new BusinessValidationException("采购到货单不存在");
        if (!automatic && !dataScopeService.canAccess(receipt)) throw new ForbiddenException("无权操作该采购到货单");
        if (!BizEnums.ReceiptStatus.WAIT_CHECK.matches(receipt.getStatus())) throw new BusinessValidationException("只有待入库到货单可以确认");
        List<PuReceiptItem> items = items(receiptId);
        if (items.isEmpty()) throw new BusinessValidationException("到货明细为空");
        PuOrder po = poMapper.selectById(receipt.getPoId());
        if (po == null) throw new BusinessValidationException("采购订单不存在");

        String stockFlowNo = receipt.getStockInNo();
        if (!StringUtils.hasText(stockFlowNo)) {
            stockFlowNo = codeGeneratorService.generate("STOCK_FLOW").getPreviewCode();
            createPendingStockFlows(receipt, items, stockFlowNo);
            receipt.setStockInNo(stockFlowNo);
        }
        BigDecimal payableAmount = BigDecimal.ZERO;
        boolean hasReject = false;
        for (PuReceiptItem item : items) {
            if (value(item.getQtyPass()).signum() > 0) payableAmount = payableAmount.add(value(item.getAmount()));
            if (value(item.getQtyReject()).signum() > 0) hasReject = true;
            PuOrderItem poItem = poItemMapper.selectById(item.getPoItemId());
            if (poItem != null) {
                poItem.setQtyReceived(value(poItem.getQtyReceived()).add(value(item.getQty())));
                poItem.setArriveDate(receipt.getReceiptDate());
                if (StringUtils.hasText(item.getBatchNo())) poItem.setBatchNo(item.getBatchNo());
                poItemMapper.updateById(poItem);
            }
        }
        if (StringUtils.hasText(stockFlowNo) && flowMapper.listByFlowNo(stockFlowNo).stream().anyMatch(row -> value(row.getQty()).signum() > 0)) {
            flowService.confirm(stockFlowNo);
        }

        receipt.setStatus(hasReject ? BizEnums.ReceiptStatus.PART_PASS.getCode() : BizEnums.ReceiptStatus.STORED.getCode());
        receipt.setStockInNo(stockFlowNo);
        receipt.setConfirmMode(automatic ? 2 : 1);
        receipt.setConfirmedBy(automatic ? null : currentUserId());
        receipt.setConfirmedAt(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        receipt.setAutoConfirmStatus(automatic ? 2 : 4);
        if (automatic) receipt.setAutoConfirmedAt(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        receiptMapper.updateById(receipt);

        recalculatePurchaseProgress(po);
        if (payableAmount.signum() > 0) {
            SysSupplier supplier = supplierMapper.selectById(receipt.getSupplierId());
            financeIntegrationService.createPayable(receipt.getDeptId(), po.getId(), po.getPoNo(), receipt.getSupplierId(),
                    supplier == null ? null : supplier.getSupName(), receipt.getReceiptDate(), payableAmount, receipt.getReceiptNo());
        }
        return receiptMapper.selectById(receiptId);
    }

    /** 创建待确认入库流水行，不增加库存；确认时由 StFlowService 统一记账。 */
    private int createPendingStockFlows(PuReceipt receipt, List<PuReceiptItem> items, String stockFlowNo) {
        int seq = 1;
        for (PuReceiptItem item : items) {
            if (value(item.getQtyPass()).signum() <= 0) continue;
            SysMaterial material = materialMapper.selectById(item.getMaterialId());
            StFlow flow = new StFlow();
            flow.setDeptId(receipt.getDeptId());
            flow.setFlowNo(stockFlowNo);
            flow.setSeqNo(seq++);
            flow.setDirection(1);
            flow.setBizType(1);
            flow.setWarehouseId(receipt.getWarehouseId());
            flow.setItemType(1);
            flow.setItemId(item.getMaterialId());
            flow.setItemCode(material == null ? null : material.getMatCode());
            flow.setItemName(material == null ? "采购物料" : material.getMatName());
            flow.setUnit(material == null ? null : material.getUnit());
            flow.setQty(item.getQtyPass());
            flow.setPrice(item.getPrice());
            flow.setAmount(item.getAmount());
            flow.setBatchNo(item.getBatchNo());
            flow.setSourceType(1);
            flow.setSourceNo(receipt.getReceiptNo());
            flow.setSupplierId(receipt.getSupplierId());
            flow.setFlowDate(receipt.getReceiptDate());
            flow.setOperatorId(currentUserId());
            flow.setStatus(BizEnums.StockFlowStatus.WAIT_CONFIRM.getCode());
            flow.setRemark("采购到货待确认入库");
            flowMapper.insert(flow);
        }
        return seq;
    }

    private void recalculatePurchaseProgress(PuOrder po) {
        List<PuOrderItem> items = poItemMapper.listByPoId(po.getId());
        BigDecimal totalReceived = items.stream().map(item -> value(item.getQtyReceived())).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalQty = items.stream().map(item -> value(item.getQty())).reduce(BigDecimal.ZERO, BigDecimal::add);
        po.setQtyReceived(totalReceived);
        po.setStatus(totalReceived.compareTo(totalQty) >= 0 ? BizEnums.PurchaseStatus.STORED.getCode()
                : totalReceived.signum() > 0 ? BizEnums.PurchaseStatus.PART_ARRIVED.getCode() : BizEnums.PurchaseStatus.AUDITED.getCode());
        poMapper.updateById(po);
    }

    private BigDecimal value(BigDecimal amount) {
        return amount == null ? BigDecimal.ZERO : amount;
    }

    private BigDecimal money(BigDecimal amount) {
        return value(amount).setScale(2, java.math.RoundingMode.HALF_UP);
    }

    private Long currentUserId() {
        LoginUserContext.LoginUser user = LoginUserContext.get();
        return user == null ? null : user.id();
    }
}
