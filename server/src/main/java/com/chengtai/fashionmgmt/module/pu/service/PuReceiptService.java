package com.chengtai.fashionmgmt.module.pu.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chengtai.fashionmgmt.common.AbstractBaseService;
import com.chengtai.fashionmgmt.common.BusinessValidationException;
import com.chengtai.fashionmgmt.common.ForbiddenException;
import com.chengtai.fashionmgmt.common.enums.BizEnums;
import com.chengtai.fashionmgmt.module.auth.context.LoginUserContext;
import com.chengtai.fashionmgmt.module.auth.security.DataScopeService;
import com.chengtai.fashionmgmt.module.ct.entity.CtStaff;
import com.chengtai.fashionmgmt.module.ct.mapper.CtStaffMapper;
import com.chengtai.fashionmgmt.module.fin.service.FinanceIntegrationService;
import com.chengtai.fashionmgmt.module.pu.dto.PuReceiptCreateRequest;
import com.chengtai.fashionmgmt.module.pu.dto.PuReceiptRecordVO;
import com.chengtai.fashionmgmt.module.pu.entity.PuOrder;
import com.chengtai.fashionmgmt.module.pu.entity.PuOrderItem;
import com.chengtai.fashionmgmt.module.pu.entity.PuReceipt;
import com.chengtai.fashionmgmt.module.pu.entity.PuReceiptItem;
import com.chengtai.fashionmgmt.module.pu.mapper.PuOrderItemMapper;
import com.chengtai.fashionmgmt.module.pu.mapper.PuOrderMapper;
import com.chengtai.fashionmgmt.module.pu.mapper.PuReceiptItemMapper;
import com.chengtai.fashionmgmt.module.pu.mapper.PuReceiptMapper;
import com.chengtai.fashionmgmt.module.st.entity.StFlow;
import com.chengtai.fashionmgmt.module.st.entity.StWarehouse;
import com.chengtai.fashionmgmt.module.st.mapper.StFlowMapper;
import com.chengtai.fashionmgmt.module.st.mapper.StWarehouseMapper;
import com.chengtai.fashionmgmt.module.st.service.StFlowService;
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

/**
 * 采购到货（到货记录）、验收入库、采购到货进度和应付生成。
 * 到货登记即：生成到货单(待入库确认) + 待确认入库流水 + 回写采购明细已到货数量/采购单状态。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PuReceiptService extends AbstractBaseService<PuReceiptMapper, PuReceipt> {
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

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
    private final CtStaffMapper staffMapper;

    /** 到货单明细（带物料信息）。 */
    public List<PuReceiptItem> items(Long receiptId) {
        return receiptItemMapper.listByReceiptId(receiptId);
    }

    /** 到货记录分页：keyword 匹配到货单号/采购单号/供应商，status 过滤到货单状态。 */
    public IPage<PuReceiptRecordVO> pageRecords(long current, long size, String keyword, Integer status,
                                                Long supplierId, String dateFrom, String dateTo) {
        Page<PuReceiptRecordVO> page = new Page<>(current, size);
        String kw = StringUtils.hasText(keyword) ? keyword.trim() : null;
        return receiptMapper.pageRecords(page, kw, status, supplierId,
                StringUtils.hasText(dateFrom) ? dateFrom.trim() : null,
                StringUtils.hasText(dateTo) ? dateTo.trim() : null,
                dataScopeService.filter(PuReceipt.class, "r"));
    }

    /** 按采购单查全部到货记录（最近到货在前）。 */
    public List<PuReceipt> listByPo(Long poId) {
        return receiptMapper.listByPoId(poId);
    }

    /** 到货单详情：{receipt, po, items, flows}，三段式明细弹窗与入库确认共用。 */
    public java.util.Map<String, Object> detail(Long id) {
        PuReceipt receipt = id == null ? null : receiptMapper.selectById(id);
        if (receipt == null) throw new BusinessValidationException("采购到货单不存在");
        if (!dataScopeService.canAccess(receipt)) throw new ForbiddenException("无权查看该采购到货单");
        PuOrder po = receipt.getPoId() == null ? null : poMapper.selectById(receipt.getPoId());
        List<PuReceiptItem> itemRows = items(id);
        List<StFlow> flows = StringUtils.hasText(receipt.getStockInNo())
                ? flowMapper.listByFlowNo(receipt.getStockInNo()) : java.util.Collections.emptyList();
        java.util.Map<String, Object> result = new java.util.LinkedHashMap<>();
        result.put("receipt", receipt);
        result.put("po", po);
        result.put("items", itemRows);
        result.put("flows", flows);
        SysSupplier supplier = receipt.getSupplierId() == null ? null : supplierMapper.selectById(receipt.getSupplierId());
        result.put("supplierName", supplier == null ? "" : supplier.getSupName());
        StWarehouse warehouse = receipt.getWarehouseId() == null ? null : warehouseMapper.selectById(receipt.getWarehouseId());
        result.put("warehouseName", warehouse == null ? "" : warehouse.getWhName());
        CtStaff inspector = receipt.getInspectorId() == null ? null : staffMapper.selectById(receipt.getInspectorId());
        result.put("inspectorName", inspector == null ? "" : inspector.getStaffName());
        return result;
    }

    /**
     * 登记到货：生成到货记录（待入库确认）+ 待确认入库流水，
     * 同时回写采购明细已到货数量、采购单累计到货数量与状态（部分到货/已到货）。
     */
    @Transactional
    public PuReceipt createAndConfirm(PuReceiptCreateRequest request) {
        PuOrder po = request == null || request.getPoId() == null ? null : poMapper.selectById(request.getPoId());
        if (po == null) throw new BusinessValidationException("采购订单不存在");
        if (!dataScopeService.canAccess(po)) throw new ForbiddenException("无权操作该采购订单");
        int status = po.getStatus() == null ? 0 : po.getStatus();
        if (status != BizEnums.PurchaseStatus.AUDITED.getCode() && status != BizEnums.PurchaseStatus.PART_ARRIVED.getCode()) {
            throw new BusinessValidationException("只有评审通过或部分到货的采购单可以登记到货");
        }
        if (po.getArriveFinishMode() != null) throw new BusinessValidationException("采购单已确认到货完成，不能再次登记到货");
        if (request.getItems() == null || request.getItems().isEmpty()) throw new BusinessValidationException("请录用到货明细");

        Long warehouseId = request.getWarehouseId();
        if (warehouseId == null) {
            StWarehouse virtual = warehouseMapper.findDefaultVirtualByCompany(po.getCompanyId());
            if (virtual == null) throw new BusinessValidationException("当前公司未配置默认虚拟仓，请先在仓库管理中设置虚拟仓");
            warehouseId = virtual.getId();
        } else {
            StWarehouse chosen = warehouseMapper.selectById(warehouseId);
            if (chosen == null || !java.util.Objects.equals(chosen.getCompanyId(), po.getCompanyId())) {
                throw new BusinessValidationException("到货仓库必须属于采购单所属公司");
            }
        }

        PuReceipt receipt = new PuReceipt();
        receipt.setCompanyId(po.getCompanyId());
        receipt.setDeptId(po.getDeptId());
        receipt.setReceiptNo(codeGeneratorService.generate("PU_RECEIPT").getPreviewCode());
        receipt.setPoId(po.getId());
        receipt.setSupplierId(po.getSupplierId());
        receipt.setWarehouseId(warehouseId);
        receipt.setReceiptDate(StringUtils.hasText(request.getReceiptDate()) ? request.getReceiptDate() : LocalDate.now().toString());
        receipt.setStatus(BizEnums.ReceiptStatus.WAIT_CHECK.getCode());
        receipt.setConfirmMode(1);
        receipt.setAutoConfirmStatus(0);
        receipt.setAutoConfirmDeadline(LocalDateTime.now().plusHours(24).format(DATE_TIME));
        receipt.setInspectorId(request.getInspectorId() == null ? currentUserId() : request.getInspectorId());
        receipt.setRemark(request.getRemark());
        receiptMapper.insert(receipt);

        for (PuReceiptCreateRequest.Item input : request.getItems()) {
            PuOrderItem poItem = input.getPoItemId() == null ? null : poItemMapper.selectById(input.getPoItemId());
            if (poItem == null || !poItem.getPoId().equals(po.getId())) {
                throw new BusinessValidationException("采购明细不属于当前采购单");
            }
            BigDecimal qty = value(input.getQty());
            if (qty.signum() <= 0) throw new BusinessValidationException("到货数量必须大于0");
            BigDecimal received = value(poItem.getQtyReceived());
            BigDecimal remaining = value(poItem.getQty()).subtract(received);
            if (qty.compareTo(remaining) > 0) {
                throw new BusinessValidationException("到货数量不能超过剩余可到货数量");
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

            // 到货即回写采购明细累计到货数量（含不合格数量），后续到货以此校验剩余可到货量。
            poItem.setQtyReceived(received.add(qty));
            poItem.setArriveDate(receipt.getReceiptDate());
            if (StringUtils.hasText(input.getBatchNo())) poItem.setBatchNo(input.getBatchNo());
            poItemMapper.updateById(poItem);
        }
        String stockFlowNo = codeGeneratorService.generate("STOCK_FLOW").getPreviewCode();
        int seq = createPendingStockFlows(receipt, items(receipt.getId()), stockFlowNo);
        receipt.setStockInNo(seq > 1 ? stockFlowNo : null);
        receiptMapper.updateById(receipt);

        // 汇总采购明细已到货数量，判定是否足额到货，并重算采购单状态。
        List<PuOrderItem> poItems = poItemMapper.listByPoId(po.getId());
        BigDecimal totalReceived = poItems.stream().map(row -> value(row.getQtyReceived())).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalQty = poItems.stream().map(row -> value(row.getQty())).reduce(BigDecimal.ZERO, BigDecimal::add);
        po.setQtyReceived(totalReceived);
        if (po.getArriveFinishMode() == null && totalQty.signum() > 0 && totalReceived.compareTo(totalQty) >= 0) {
            po.setArriveFinishMode(BizEnums.PurchaseArriveFinishMode.AUTO_FULL.getCode());
            po.setArriveFinishTime(nowText());
        }
        if (StringUtils.hasText(receipt.getStockInNo())) po.setStockInNo(receipt.getStockInNo());
        recalcPoStatus(po);
        poMapper.updateArrive(po);

        log.info("[PU_RECEIPT][ARRIVAL] receiptId={} receiptNo={} poId={} warehouseId={} poStatus={} autoDeadline={}",
                receipt.getId(), receipt.getReceiptNo(), po.getId(), warehouseId, po.getStatus(), receipt.getAutoConfirmDeadline());
        return receiptMapper.selectById(receipt.getId());
    }

    /** 手动确认到货完成：部分到货且无待入库确认的到货单时，确认后采购单进入已入库(50)。 */
    @Transactional
    public PuOrder finishArrival(Long poId) {
        PuOrder po = poId == null ? null : poMapper.selectById(poId);
        if (po == null) throw new BusinessValidationException("采购订单不存在");
        if (!dataScopeService.canAccess(po)) throw new ForbiddenException("无权操作该采购单");
        if (!Integer.valueOf(BizEnums.PurchaseStatus.PART_ARRIVED.getCode()).equals(po.getStatus())) {
            throw new BusinessValidationException("只有部分到货的采购单可以确认到货完成");
        }
        if (receiptMapper.countPendingByPoId(poId) > 0) {
            throw new BusinessValidationException("存在待入库确认的到货单，请先确认入库后再确认到货完成");
        }
        po.setArriveFinishMode(BizEnums.PurchaseArriveFinishMode.MANUAL_CONFIRM.getCode());
        po.setArriveFinishTime(nowText());
        recalcPoStatus(po);
        poMapper.updateArrive(po);
        log.info("[PU_RECEIPT][FINISH_ARRIVAL] poId={} qtyReceived={} status={}", poId, po.getQtyReceived(), po.getStatus());
        return poMapper.selectById(poId);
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

    /**
     * 确认入库：记账入库流水、生成应付、更新到货单状态；采购单状态按到货完成与待确认单重算。
     */
    private PuReceipt confirmInternal(Long receiptId, boolean automatic) {
        PuReceipt receipt = receiptMapper.selectById(receiptId);
        if (receipt == null) throw new BusinessValidationException("采购到货单不存在");
        if (!automatic && !dataScopeService.canAccess(receipt)) throw new ForbiddenException("无权操作该采购到货单");
        if (!BizEnums.ReceiptStatus.WAIT_CHECK.matches(receipt.getStatus())) throw new BusinessValidationException("只有待入库确认的到货单可以确认入库");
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
        }
        if (StringUtils.hasText(stockFlowNo) && flowMapper.listByFlowNo(stockFlowNo).stream().anyMatch(row -> value(row.getQty()).signum() > 0)) {
            flowService.confirm(stockFlowNo);
        }

        receipt.setStatus(hasReject ? BizEnums.ReceiptStatus.PART_PASS.getCode() : BizEnums.ReceiptStatus.STORED.getCode());
        receipt.setStockInNo(stockFlowNo);
        receipt.setConfirmMode(automatic ? 2 : 1);
        receipt.setConfirmedBy(automatic ? null : currentUserId());
        receipt.setConfirmedAt(nowText());
        receipt.setAutoConfirmStatus(automatic ? 2 : 4);
        if (automatic) receipt.setAutoConfirmedAt(nowText());
        receiptMapper.updateById(receipt);

        // 到货数量已在登记到货时回写，此处仅重算采购单状态（待确认到货单数量变化）。
        recalcPoStatus(po);
        poMapper.updateArrive(po);
        if (payableAmount.signum() > 0) {
            SysSupplier supplier = supplierMapper.selectById(receipt.getSupplierId());
            financeIntegrationService.createPayable(receipt.getDeptId(), po.getId(), po.getPoNo(), receipt.getSupplierId(),
                    supplier == null ? null : supplier.getSupName(), receipt.getReceiptDate(), payableAmount, receipt.getReceiptNo());
        }
        return receiptMapper.selectById(receiptId);
    }

    /**
     * 采购单状态重算：
     * 90 已关闭保持；到货已完成且无待入库确认到货单→50 已入库；
     * 到货已完成但仍有待确认到货单→40 已到货；累计到货>0→30 部分到货；
     * 仍处评审阶段(10/15)→保持；否则→20 评审通过。
     */
    private void recalcPoStatus(PuOrder po) {
        int status = po.getStatus() == null ? 0 : po.getStatus();
        if (status == BizEnums.PurchaseStatus.CLOSED.getCode()) return;
        boolean finished = po.getArriveFinishMode() != null;
        boolean hasPending = receiptMapper.countPendingByPoId(po.getId()) > 0;
        int next;
        if (finished && !hasPending) next = BizEnums.PurchaseStatus.STORED.getCode();
        else if (finished) next = BizEnums.PurchaseStatus.ARRIVED.getCode();
        else if (value(po.getQtyReceived()).signum() > 0) next = BizEnums.PurchaseStatus.PART_ARRIVED.getCode();
        else if (status == BizEnums.PurchaseStatus.WAIT_AUDIT.getCode() || status == BizEnums.PurchaseStatus.RE_AUDIT.getCode()) next = status;
        else next = BizEnums.PurchaseStatus.AUDITED.getCode();
        po.setStatus(next);
    }

    /** 创建待确认入库流水行，不增加库存；确认时由 StFlowService 统一记账。 */
    private int createPendingStockFlows(PuReceipt receipt, List<PuReceiptItem> items, String stockFlowNo) {
        int seq = 1;
        for (PuReceiptItem item : items) {
            if (value(item.getQtyPass()).signum() <= 0) continue;
            SysMaterial material = materialMapper.selectById(item.getMaterialId());
            StFlow flow = new StFlow();
            flow.setCompanyId(receipt.getCompanyId());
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

    private BigDecimal value(BigDecimal amount) {
        return amount == null ? BigDecimal.ZERO : amount;
    }

    private BigDecimal money(BigDecimal amount) {
        return value(amount).setScale(2, java.math.RoundingMode.HALF_UP);
    }

    private String nowText() {
        return LocalDateTime.now().format(DATE_TIME);
    }

    private Long currentUserId() {
        LoginUserContext.LoginUser user = LoginUserContext.get();
        return user == null ? null : user.id();
    }
}