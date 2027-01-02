package com.chengtai.fashionmgmt.module.pl.service.impl;

import com.chengtai.fashionmgmt.common.Constants;
import com.chengtai.fashionmgmt.common.enums.BizEnums;
import com.chengtai.fashionmgmt.common.BusinessValidationException;
import com.chengtai.fashionmgmt.module.auth.context.LoginUserContext;
import com.chengtai.fashionmgmt.module.auth.security.AuthorizationService;
import com.chengtai.fashionmgmt.module.ct.entity.CtStaff;
import com.chengtai.fashionmgmt.module.ct.entity.CtDept;
import com.chengtai.fashionmgmt.module.ct.mapper.CtStaffMapper;
import com.chengtai.fashionmgmt.module.ct.mapper.CtDeptMapper;
import com.chengtai.fashionmgmt.module.od.entity.OdOrder;
import com.chengtai.fashionmgmt.module.od.mapper.OdOrderMapper;
import com.chengtai.fashionmgmt.module.pl.dto.PlMatReqTemplateItem;
import com.chengtai.fashionmgmt.module.pl.dto.PlMaterialReqGroup;
import com.chengtai.fashionmgmt.module.pl.entity.PlMaterialReq;
import com.chengtai.fashionmgmt.module.pl.entity.PlProdPlan;
import com.chengtai.fashionmgmt.module.pl.mapper.PlMaterialReqMapper;
import com.chengtai.fashionmgmt.module.pl.mapper.PlProdPlanMapper;
import com.chengtai.fashionmgmt.module.pl.service.PlMaterialReqService;
import com.chengtai.fashionmgmt.module.st.entity.StFlow;
import com.chengtai.fashionmgmt.module.st.entity.StStock;
import com.chengtai.fashionmgmt.module.st.mapper.StFlowMapper;
import com.chengtai.fashionmgmt.module.st.mapper.StStockMapper;
import com.chengtai.fashionmgmt.module.st.service.StFlowService;
import com.chengtai.fashionmgmt.module.sys.service.CodeGeneratorService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 生产领料业务实现（复用 t_pl_material_req / t_st_flow / t_pl_task，不新增表）。
 * <p>
 * 下发生产按工序物料信息自动生成领料单，不生成出库单、不扣库存；
 * 组长/生产主管确认领料时才按批次生成 t_st_flow 出库单并扣库存；
 * 库存不足可修改领料单，也可按可用库存出库并登记欠料；欠料后续补发或核销。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PlMaterialReqServiceImpl implements PlMaterialReqService {

    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final PlMaterialReqMapper reqMapper;
    private final PlProdPlanMapper planMapper;
    private final OdOrderMapper orderMapper;
    private final StStockMapper stockMapper;
    private final StFlowMapper flowMapper;
    private final StFlowService flowService;
    private final CodeGeneratorService codeGeneratorService;
    private final AuthorizationService authorizationService;
    private final CtStaffMapper staffMapper;
    private final CtDeptMapper deptMapper;
    private final com.chengtai.fashionmgmt.module.pl.mapper.PlTaskMapper taskMapper;

    /** 查询某生产计划下的全部领料单，按 req_no 聚合成多张单。 */
    @Override
    public List<PlMaterialReqGroup> listByPlan(Long prodPlanId) {
        return group(reqMapper.listByPlan(prodPlanId));
    }

    /** 按计划关联订单的款式用料生成领料明细模板。 */
    @Override
    public List<PlMatReqTemplateItem> buildTemplate(Long prodPlanId) {
        PlProdPlan plan = planMapper.selectById(prodPlanId);
        if (plan == null) {
            throw new BusinessValidationException("生产计划不存在");
        }
        return reqMapper.selectTemplateByPlan(prodPlanId);
    }

    /**
     * 按生产计划工序对应的工序物料信息自动生成领料单。
     * 同一物料+部位+颜色+单位合并数量；不生成出库单、不扣库存。
     */
    @Override
    @Transactional
    public PlMaterialReqGroup generateFromProcess(Long prodPlanId) {
        PlProdPlan plan = planMapper.selectById(prodPlanId);
        if (plan == null) throw new BusinessValidationException("生产计划不存在");
        List<PlMaterialReq> active = activeRows(prodPlanId);
        if (!active.isEmpty()) {
            return group(active).stream().findFirst().orElse(null);
        }
        List<PlMatReqTemplateItem> templates = reqMapper.selectTemplateByPlan(prodPlanId);
        if (templates == null || templates.isEmpty()) {
            return null;
        }
        Long userId = currentUserId();
        String today = LocalDate.now().toString();
        String reqNo = codeGeneratorService.generate("MAT_REQUISITION").getPreviewCode();
        Map<String, PlMatReqTemplateItem> merged = new LinkedHashMap<>();
        Map<String, BigDecimal> qtyMap = new LinkedHashMap<>();
        for (PlMatReqTemplateItem item : templates) {
            if (item.getMaterialId() == null || item.getApplyQty() == null) continue;
            String key = item.getMaterialId() + "|" + safe(item.getPart()) + "|" + safe(item.getColor()) + "|" + safe(item.getUnit());
            merged.putIfAbsent(key, item);
            qtyMap.merge(key, item.getApplyQty(), BigDecimal::add);
        }
        int seq = 1;
        for (Map.Entry<String, PlMatReqTemplateItem> entry : merged.entrySet()) {
            PlMatReqTemplateItem src = entry.getValue();
            BigDecimal qty = qtyMap.get(entry.getKey()).setScale(2, RoundingMode.HALF_UP);
            PlMaterialReq row = new PlMaterialReq();
            row.setCompanyId(plan.getCompanyId());
            row.setDeptId(plan.getDeptId());
            row.setReqNo(reqNo);
            row.setSeqNo(seq++);
            row.setProdPlanId(plan.getId());
            row.setOrderId(plan.getOrderId());
            row.setOrderItemId(src.getOrderItemId());
            row.setStyleCode(src.getStyleCode());
            row.setProcessStage(src.getProcessStage() == null ? plan.getProdProcess() : src.getProcessStage());
            row.setReqType(Integer.valueOf(1).equals(src.getIsMain()) ? BizEnums.MaterialReqType.MAIN.getCode() : BizEnums.MaterialReqType.AUXILIARY.getCode());
            row.setItemType(row.getReqType());
            row.setReqDate(today);
            row.setApplicantId(userId);
            row.setStatus(BizEnums.MaterialReqStatus.NEW.getCode());
            row.setOrderSource(1);
            row.setMaterialId(src.getMaterialId());
            row.setPart(StringUtils.hasText(src.getPart()) ? src.getPart().trim() : "整件");
            row.setColor(StringUtils.hasText(src.getColor()) ? src.getColor().trim() : null);
            row.setUnit(StringUtils.hasText(src.getUnit()) ? src.getUnit().trim() : "米");
            row.setQtyReq(qty);
            row.setQtyIssued(BigDecimal.ZERO);
            row.setQtyShortage(BigDecimal.ZERO);
            row.setQtyShortageIssued(BigDecimal.ZERO);
            row.setQtyShortageClosed(BigDecimal.ZERO);
            row.setQtyReturned(BigDecimal.ZERO);
            row.setShortageStatus(0);
            BigDecimal price = src.getPrice() == null ? BigDecimal.ZERO : src.getPrice();
            row.setPrice(price);
            row.setAmount(BigDecimal.ZERO);
            row.setRemark("按工序物料信息自动生成");
            reqMapper.insertBusiness(row, userId);
        }
        log.info("[MATERIAL_REQ][AUTO_GENERATE] planId={} reqNo={} lines={}", prodPlanId, reqNo, merged.size());
        return group(reqMapper.listByReqNo(reqNo)).stream().findFirst().orElse(null);
    }

    /** 保存领料单：新增生成单号，覆盖复用原单号；计划下发后仍可调整，已领/欠料历史行保护。 */
    @Override
    @Transactional
    public PlMaterialReqGroup save(Long prodPlanId, PlMaterialReqGroup request) {
        PlProdPlan plan = planMapper.selectById(prodPlanId);
        if (plan == null) throw new BusinessValidationException("生产计划不存在");
        assertCanMaintain(plan);
        if (Integer.valueOf(BizEnums.ProdPlanStatus.DONE.getCode()).equals(plan.getStatus())
                || Integer.valueOf(BizEnums.ProdPlanStatus.CANCELED.getCode()).equals(plan.getStatus())) {
            throw new BusinessValidationException("已完工或已取消的生产计划不能修改领料单");
        }
        validate(request);
        Long userId = currentUserId();
        String today = LocalDate.now().toString();
        boolean creating = !StringUtils.hasText(request.getReqNo());
        String reqNo = creating
                ? codeGeneratorService.generate("MAT_REQUISITION").getPreviewCode()
                : request.getReqNo().trim();
        List<PlMaterialReq> oldRows = creating ? List.of() : reqMapper.listByReqNo(reqNo);
        String reqDate;
        Long applicantId;
        if (creating) {
            reqDate = today;
            applicantId = userId;
        } else {
            if (oldRows.isEmpty()) throw new BusinessValidationException("领料单不存在：" + reqNo);
            PlMaterialReq first = oldRows.get(0);
            if (!Objects.equals(first.getProdPlanId(), prodPlanId)) {
                throw new BusinessValidationException("领料单不属于该生产计划：" + reqNo);
            }
            if (Integer.valueOf(BizEnums.MaterialReqStatus.VOID.getCode()).equals(first.getStatus())) {
                throw new BusinessValidationException("领料单已作废，不能修改");
            }
            if (Integer.valueOf(BizEnums.MaterialReqStatus.PICKED.getCode()).equals(first.getStatus())) {
                throw new BusinessValidationException("领料单已领清；如需追加领料请使用「继续领料」");
            }
            reqDate = first.getReqDate();
            applicantId = first.getApplicantId();
        }
        List<PlMaterialReq> items = request.getItems();
        Map<Long, PlMaterialReq> oldById = new LinkedHashMap<>();
        for (PlMaterialReq old : oldRows) oldById.put(old.getId(), old);
        java.util.Set<Long> usedOldIds = new java.util.HashSet<>();
        for (int i = 0; i < items.size(); i++) {
            PlMaterialReq src = items.get(i);
            PlMaterialReq old = src.getId() == null ? null : oldById.get(src.getId());
            if (old != null && !usedOldIds.contains(old.getId())) {
                usedOldIds.add(old.getId());
                fill(old, reqNo, plan, request, src, old.getSeqNo(), reqDate, applicantId, true);
                reqMapper.updateBusiness(old);
            } else {
                if (i < oldRows.size() && !usedOldIds.contains(oldRows.get(i).getId())) {
                    old = oldRows.get(i);
                    usedOldIds.add(old.getId());
                    fill(old, reqNo, plan, request, src, old.getSeqNo(), reqDate, applicantId, true);
                    reqMapper.updateBusiness(old);
                } else {
                    PlMaterialReq row = new PlMaterialReq();
                    row.setCompanyId(plan.getCompanyId());
                    row.setSeqNo(reqMapper.nextSeqNo(reqNo));
                    fill(row, reqNo, plan, request, src, row.getSeqNo(), reqDate, applicantId, false);
                    if (row.getOrderSource() == null) row.setOrderSource(1);
                    reqMapper.insertBusiness(row, userId);
                }
            }
        }
        for (PlMaterialReq old : oldRows) {
            if (usedOldIds.contains(old.getId())) continue;
            if (zero(old.getQtyIssued()).signum() > 0 || zero(old.getQtyReturned()).signum() > 0
                    || zero(old.getQtyShortage()).signum() > 0) {
                throw new BusinessValidationException("第 " + old.getSeqNo() + " 行已有领料/退料/欠料记录，不能删除；可将需求数量调整为已领数量");
            }
            reqMapper.deleteById(old.getId());
        }
        log.info("[MATERIAL_REQ][SAVE] planId={} reqNo={} creating={} lines={}", prodPlanId, reqNo, creating, items.size());
        return group(reqMapper.listByReqNo(reqNo)).stream().findFirst().orElse(null);
    }

    /** 兼容旧调用：不允许欠料。 */
    @Override
    @Transactional
    public PlMaterialReqGroup confirmPick(Long prodPlanId, String reqNo) {
        return confirmPick(prodPlanId, reqNo, false);
    }

    /**
     * 确认领料并生成领料出库单。
     * 库存足够：一次性出库；库存不足且 allowShortage=false：整单拒绝并返回缺口，由组长修改领料单或选择欠料；
     * 库存不足且 allowShortage=true：有库存部分生成出库单并扣库存，不足部分登记为欠料，库存不为负。
     */
    @Override
    @Transactional
    public PlMaterialReqGroup confirmPick(Long prodPlanId, String reqNo, boolean allowShortage) {
        PlProdPlan plan = planMapper.selectById(prodPlanId);
        if (plan == null) throw new BusinessValidationException("生产计划不存在");
        assertCanOperate(plan);
        List<PlMaterialReq> rows = requireRows(prodPlanId, reqNo);
        Integer status = rows.get(0).getStatus();
        if (Integer.valueOf(BizEnums.MaterialReqStatus.VOID.getCode()).equals(status)) {
            throw new BusinessValidationException("领料单已作废");
        }
        if (Integer.valueOf(BizEnums.MaterialReqStatus.PICKED.getCode()).equals(status)) {
            throw new BusinessValidationException("领料单已领清，如需追加领料请使用「继续领料」");
        }
        for (PlMaterialReq row : rows) {
            if (zero(row.getQtyReq()).signum() <= 0) {
                throw new BusinessValidationException("第 " + row.getSeqNo() + " 行领料数量必须大于 0");
            }
            if (row.getWarehouseId() == null) {
                throw new BusinessValidationException("第 " + row.getSeqNo() + " 行未选择发料仓库");
            }
            if (zero(row.getQtyIssued()).signum() > 0 || zero(row.getQtyShortage()).signum() > 0) {
                throw new BusinessValidationException("领料单已确认过；有欠料请使用「补发欠料」，需追加领料请使用「继续领料」");
            }
        }
        // 先按 仓库+物料+颜色 汇总并逐行分配可用库存，模拟整单校验。
        Map<String, BigDecimal> available = new LinkedHashMap<>();
        for (PlMaterialReq row : rows) {
            String key = stockKey(row.getWarehouseId(), row.getMaterialId(), row.getColor());
            if (!available.containsKey(key)) {
                StStock stock = stockMapper.selectByWarehouseMaterialColor(row.getWarehouseId(), row.getMaterialId(), row.getColor());
                BigDecimal qty = stock == null ? BigDecimal.ZERO
                        : zero(stock.getQtyOnHand()).subtract(zero(stock.getLockedQty()));
                available.put(key, qty.max(BigDecimal.ZERO));
            }
        }
        Map<Long, BigDecimal> issueQty = new LinkedHashMap<>();
        Map<Long, BigDecimal> shortageQty = new LinkedHashMap<>();
        List<String> shortages = new ArrayList<>();
        Map<String, BigDecimal> remain = new LinkedHashMap<>(available);
        for (PlMaterialReq row : rows) {
            String key = stockKey(row.getWarehouseId(), row.getMaterialId(), row.getColor());
            BigDecimal can = remain.getOrDefault(key, BigDecimal.ZERO);
            BigDecimal need = zero(row.getQtyReq());
            BigDecimal issue = need.min(can).max(BigDecimal.ZERO);
            BigDecimal shortQty = need.subtract(issue);
            issueQty.put(row.getId(), issue);
            shortageQty.put(row.getId(), shortQty);
            remain.put(key, can.subtract(issue));
            if (shortQty.signum() > 0) {
                shortages.add(materialLabel(row) + " 需 " + plain(need) + "，可用 " + plain(can) + "，缺 " + plain(shortQty));
            }
        }
        if (!shortages.isEmpty() && !allowShortage) {
            throw new BusinessValidationException("库存不足：" + String.join("；", shortages)
                    + "。可修改领料单，或选择按可用库存领料并登记欠料。");
        }
        Long userId = currentUserId();
        String today = LocalDate.now().toString();
        String outboundNo = null;
        boolean hasIssued = issueQty.values().stream().anyMatch(q -> q.signum() > 0);
        if (hasIssued) {
            outboundNo = codeGeneratorService.generate("STOCK_FLOW").getPreviewCode();
            int seq = 1;
            for (PlMaterialReq row : rows) {
                BigDecimal q = issueQty.get(row.getId());
                if (q == null || q.signum() <= 0) continue;
                StFlow flow = buildFlow(plan, row, outboundNo, seq++, BizEnums.StockDirection.OUT,
                        BizEnums.StockBizType.PURCHASE_OR_PICK, q, "生产领料出库：" + row.getReqNo());
                flowMapper.insert(flow);
            }
            // 先生成待确认流水，再按既有库存确认逻辑扣减库存；不足会抛错并回滚整批。
            flowService.confirm(outboundNo);
        }
        for (PlMaterialReq row : rows) {
            BigDecimal issue = issueQty.get(row.getId());
            BigDecimal shortage = shortageQty.get(row.getId());
            row.setQtyIssued(zero(row.getQtyIssued()).add(issue));
            row.setAmount(zero(row.getQtyIssued()).multiply(zero(row.getPrice())).setScale(2, RoundingMode.HALF_UP));
            if (shortage.signum() > 0) {
                row.setQtyShortage(zero(row.getQtyShortage()).add(shortage));
                row.setShortageStatus(1);
                if (!StringUtils.hasText(row.getShortageRemark())) row.setShortageRemark("库存不足自动登记欠料");
            }
            if (outboundNo != null) {
                row.setStockOutNo(outboundNo);
                row.setIssueDate(today);
            }
            boolean settled = zero(row.getQtyIssued()).compareTo(zero(row.getQtyReq())) >= 0
                    && zero(row.getQtyShortage()).compareTo(zero(row.getQtyShortageIssued()).add(zero(row.getQtyShortageClosed()))) <= 0;
            row.setStatus(settled ? BizEnums.MaterialReqStatus.PICKED.getCode() : BizEnums.MaterialReqStatus.OUT.getCode());
            reqMapper.updateIssueItem(row);
        }
        // 领料确认即视为任务已领取，保留原组长领取时间；未领完/欠料不阻止后续开工。
        taskMapper.markClaimedByPlan(prodPlanId, userId, LocalDateTime.now().format(DT));
        markOrderProducing(prodPlanId, reqNo);
        log.info("[MATERIAL_REQ][CONFIRM_PICK] planId={} reqNo={} allowShortage={} shortageCount={} outboundNo={}",
                prodPlanId, reqNo, allowShortage, shortages.size(), outboundNo);
        return group(reqMapper.listByReqNo(reqNo)).stream().findFirst().orElse(null);
    }

    /** 批量确认领料。 */
    @Override
    @Transactional
    public List<PlMaterialReqGroup> confirmPickBatch(Long prodPlanId, List<String> reqNos) {
        if (reqNos == null || reqNos.isEmpty()) throw new BusinessValidationException("请选择要确认领料的领料单");
        List<String> targets = new ArrayList<>();
        for (String reqNo : reqNos) {
            if (StringUtils.hasText(reqNo) && !targets.contains(reqNo.trim())) targets.add(reqNo.trim());
        }
        if (targets.isEmpty()) throw new BusinessValidationException("请选择要确认领料的领料单");
        List<PlMaterialReqGroup> confirmed = new ArrayList<>();
        for (String reqNo : targets) confirmed.add(confirmPick(prodPlanId, reqNo, false));
        return confirmed;
    }

    /** 继续领料：复制原领料单明细生成新单，数量由操作人自行填写。 */
    @Override
    @Transactional
    public PlMaterialReqGroup continueReq(Long prodPlanId, String reqNo) {
        PlProdPlan plan = planMapper.selectById(prodPlanId);
        if (plan == null) throw new BusinessValidationException("生产计划不存在");
        assertCanMaintain(plan);
        List<PlMaterialReq> source = requireRows(prodPlanId, reqNo);
        if (Integer.valueOf(BizEnums.MaterialReqStatus.VOID.getCode()).equals(source.get(0).getStatus())) {
            throw new BusinessValidationException("已作废的领料单不能继续领料");
        }
        Long userId = currentUserId();
        String today = LocalDate.now().toString();
        String newReqNo = codeGeneratorService.generate("MAT_REQUISITION").getPreviewCode();
        int seq = 1;
        for (PlMaterialReq src : source) {
            PlMaterialReq row = new PlMaterialReq();
            row.setCompanyId(plan.getCompanyId());
            row.setDeptId(plan.getDeptId());
            row.setReqNo(newReqNo);
            row.setSeqNo(seq++);
            row.setProdPlanId(plan.getId());
            row.setOrderId(plan.getOrderId());
            row.setOrderItemId(src.getOrderItemId());
            row.setStyleCode(src.getStyleCode());
            row.setProcessStage(src.getProcessStage());
            row.setReqType(src.getReqType());
            row.setItemType(src.getItemType());
            row.setReqDate(today);
            row.setApplicantId(userId);
            row.setWarehouseId(src.getWarehouseId());
            row.setStatus(BizEnums.MaterialReqStatus.NEW.getCode());
            row.setOrderSource(2);
            row.setSourceReqNo(src.getReqNo());
            row.setMaterialId(src.getMaterialId());
            row.setPart(src.getPart());
            row.setColor(src.getColor());
            row.setUnit(src.getUnit());
            row.setQtyReq(BigDecimal.ZERO);
            row.setQtyIssued(BigDecimal.ZERO);
            row.setQtyShortage(BigDecimal.ZERO);
            row.setQtyShortageIssued(BigDecimal.ZERO);
            row.setQtyShortageClosed(BigDecimal.ZERO);
            row.setQtyReturned(BigDecimal.ZERO);
            row.setShortageStatus(0);
            row.setPrice(src.getPrice());
            row.setAmount(BigDecimal.ZERO);
            row.setRemark("继续领料，来源单 " + src.getReqNo());
            reqMapper.insertBusiness(row, userId);
        }
        log.info("[MATERIAL_REQ][CONTINUE] planId={} sourceReqNo={} newReqNo={} lines={}", prodPlanId, reqNo, newReqNo, source.size());
        return group(reqMapper.listByReqNo(newReqNo)).stream().findFirst().orElse(null);
    }

    /** 补发欠料：按领料单行补发出库，数量不能超过待处理欠料。 */
    @Override
    @Transactional
    public PlMaterialReqGroup issueShortage(Long prodPlanId, Long materialReqId, BigDecimal qty) {
        PlProdPlan plan = planMapper.selectById(prodPlanId);
        if (plan == null) throw new BusinessValidationException("生产计划不存在");
        assertCanOperate(plan);
        PlMaterialReq row = requireRow(planId(prodPlanId), materialReqId);
        BigDecimal pending = pendingShortage(row);
        if (pending.signum() <= 0) throw new BusinessValidationException("该领料行没有待补欠料");
        BigDecimal issueQty = zero(qty).setScale(2, RoundingMode.HALF_UP);
        if (issueQty.signum() <= 0) throw new BusinessValidationException("补发数量必须大于 0");
        if (issueQty.compareTo(pending) > 0) throw new BusinessValidationException("补发数量不能超过待处理欠料 " + plain(pending));
        if (row.getWarehouseId() == null) throw new BusinessValidationException("领料行未设置发料仓库");
        StStock stock = stockMapper.selectByWarehouseMaterialColor(row.getWarehouseId(), row.getMaterialId(), row.getColor());
        BigDecimal available = stock == null ? BigDecimal.ZERO : zero(stock.getQtyOnHand()).subtract(zero(stock.getLockedQty()));
        if (available.compareTo(issueQty) < 0) {
            throw new BusinessValidationException("库存不足，当前可用 " + plain(available.max(BigDecimal.ZERO)) + "，不能补发 " + plain(issueQty));
        }
        String flowNo = codeGeneratorService.generate("STOCK_FLOW").getPreviewCode();
        StFlow flow = buildFlow(plan, row, flowNo, 1, BizEnums.StockDirection.OUT,
                BizEnums.StockBizType.PURCHASE_OR_PICK, issueQty, "补发欠料：" + row.getReqNo());
        flowMapper.insert(flow);
        flowService.confirm(flowNo);
        String today = LocalDate.now().toString();
        row.setQtyIssued(zero(row.getQtyIssued()).add(issueQty));
        row.setQtyShortageIssued(zero(row.getQtyShortageIssued()).add(issueQty));
        row.setAmount(zero(row.getQtyIssued()).multiply(zero(row.getPrice())).setScale(2, RoundingMode.HALF_UP));
        row.setStockOutNo(flowNo);
        row.setIssueDate(today);
        BigDecimal pendingAfter = pendingShortage(row);
        row.setShortageStatus(pendingAfter.signum() <= 0 ? 3 : 2);
        row.setStatus(pendingAfter.signum() <= 0 ? BizEnums.MaterialReqStatus.PICKED.getCode() : BizEnums.MaterialReqStatus.OUT.getCode());
        reqMapper.updateIssueItem(row);
        log.info("[MATERIAL_REQ][ISSUE_SHORTAGE] planId={} reqId={} qty={} flowNo={}", prodPlanId, materialReqId, issueQty, flowNo);
        return group(reqMapper.listByReqNo(row.getReqNo())).stream().findFirst().orElse(null);
    }

    /** 核销/关闭欠料：不补发、不扣库存，记录关闭原因。 */
    @Override
    @Transactional
    public PlMaterialReqGroup closeShortage(Long prodPlanId, Long materialReqId, String remark) {
        PlProdPlan plan = planMapper.selectById(prodPlanId);
        if (plan == null) throw new BusinessValidationException("生产计划不存在");
        assertCanMaintain(plan);
        PlMaterialReq row = requireRow(planId(prodPlanId), materialReqId);
        BigDecimal pending = pendingShortage(row);
        if (pending.signum() <= 0) throw new BusinessValidationException("该领料行没有待处理欠料");
        row.setQtyShortageClosed(zero(row.getQtyShortageClosed()).add(pending));
        row.setShortageStatus(4);
        row.setShortageRemark(StringUtils.hasText(remark) ? remark.trim() : "生产主管核销关闭");
        reqMapper.updateIssueItem(row);
        log.info("[MATERIAL_REQ][CLOSE_SHORTAGE] planId={} reqId={} pending={}", prodPlanId, materialReqId, pending);
        return group(reqMapper.listByReqNo(row.getReqNo())).stream().findFirst().orElse(null);
    }

    /** 退料：生成退料入库单并回加库存。 */
    @Override
    @Transactional
    public PlMaterialReqGroup returnMaterial(Long prodPlanId, Long materialReqId, BigDecimal qty, String remark) {
        PlProdPlan plan = planMapper.selectById(prodPlanId);
        if (plan == null) throw new BusinessValidationException("生产计划不存在");
        assertCanOperate(plan);
        PlMaterialReq row = requireRow(prodPlanId, materialReqId);
        BigDecimal returnable = zero(row.getQtyIssued()).subtract(zero(row.getQtyReturned()));
        if (returnable.signum() <= 0) throw new BusinessValidationException("该领料行没有可退数量");
        BigDecimal returnQty = zero(qty).setScale(2, RoundingMode.HALF_UP);
        if (returnQty.signum() <= 0) throw new BusinessValidationException("退料数量必须大于 0");
        if (returnQty.compareTo(returnable) > 0) throw new BusinessValidationException("退料数量不能超过可退数量 " + plain(returnable));
        if (row.getWarehouseId() == null) throw new BusinessValidationException("领料行未设置退回仓库");
        String flowNo = codeGeneratorService.generate("STOCK_FLOW").getPreviewCode();
        StFlow flow = buildFlow(plan, row, flowNo, 1, BizEnums.StockDirection.IN,
                BizEnums.StockBizType.RETURN_OR_OUTSOURCE, returnQty, "生产退料入库：" + row.getReqNo()
                        + (StringUtils.hasText(remark) ? " " + remark.trim() : ""));
        flowMapper.insert(flow);
        flowService.confirm(flowNo);
        row.setQtyReturned(zero(row.getQtyReturned()).add(returnQty));
        row.setAmount(zero(row.getQtyIssued()).subtract(zero(row.getQtyReturned()))
                .multiply(zero(row.getPrice())).setScale(2, RoundingMode.HALF_UP));
        reqMapper.updateIssueItem(row);
        log.info("[MATERIAL_REQ][RETURN] planId={} reqId={} qty={} flowNo={}", prodPlanId, materialReqId, returnQty, flowNo);
        return group(reqMapper.listByReqNo(row.getReqNo())).stream().findFirst().orElse(null);
    }

    /** 作废：只有未确认(新建)的领料单可作废。 */
    @Override
    @Transactional
    public PlMaterialReqGroup voidReq(Long prodPlanId, String reqNo) {
        PlProdPlan plan = planMapper.selectById(prodPlanId);
        if (plan == null) throw new BusinessValidationException("生产计划不存在");
        assertCanMaintain(plan);
        List<PlMaterialReq> rows = requireRows(prodPlanId, reqNo);
        Integer status = rows.get(0).getStatus();
        if (Integer.valueOf(BizEnums.MaterialReqStatus.VOID.getCode()).equals(status)) {
            throw new BusinessValidationException("领料单已作废");
        }
        boolean hasBusiness = rows.stream().anyMatch(r -> zero(r.getQtyIssued()).signum() > 0
                || zero(r.getQtyShortage()).signum() > 0 || zero(r.getQtyReturned()).signum() > 0);
        if (hasBusiness || !Integer.valueOf(BizEnums.MaterialReqStatus.NEW.getCode()).equals(status)) {
            throw new BusinessValidationException("已领料、有欠料或已领清的领料单不能作废");
        }
        reqMapper.updateStatusByReqNo(prodPlanId, reqNo, BizEnums.MaterialReqStatus.VOID.getCode());
        log.info("[MATERIAL_REQ][VOID] planId={} reqNo={}", prodPlanId, reqNo);
        return group(reqMapper.listByReqNo(reqNo)).stream().findFirst().orElse(null);
    }

    private StFlow buildFlow(PlProdPlan plan, PlMaterialReq row, String flowNo, int seqNo,
                             BizEnums.StockDirection direction, BizEnums.StockBizType bizType,
                             BigDecimal qty, String remark) {
        StFlow flow = new StFlow();
        flow.setCompanyId(plan.getCompanyId());
        flow.setDeptId(plan.getDeptId());
        flow.setFlowNo(flowNo);
        flow.setSeqNo(seqNo);
        flow.setDirection(direction.getCode());
        flow.setBizType(bizType.getCode());
        flow.setWarehouseId(row.getWarehouseId());
        flow.setItemType(BizEnums.StockItemType.MATERIAL.getCode());
        flow.setItemId(row.getMaterialId());
        flow.setItemCode(row.getMaterialCode());
        flow.setItemName(materialLabel(row));
        flow.setColor(row.getColor() == null ? "" : row.getColor());
        flow.setSize("");
        flow.setUnit(StringUtils.hasText(row.getUnit()) ? row.getUnit() : "");
        flow.setQty(qty);
        flow.setPrice(zero(row.getPrice()));
        flow.setAmount(qty.multiply(zero(row.getPrice())).setScale(2, RoundingMode.HALF_UP));
        flow.setSourceType(BizEnums.StockSourceType.REQUISITION.getCode());
        flow.setSourceNo(row.getReqNo());
        flow.setSourceItemId(row.getId());
        flow.setFlowDate(LocalDate.now().toString());
        flow.setOperatorId(currentUserId());
        flow.setStatus(BizEnums.StockFlowStatus.WAIT_CONFIRM.getCode());
        flow.setRemark(remark);
        return flow;
    }

    private List<PlMaterialReq> activeRows(Long prodPlanId) {
        List<PlMaterialReq> rows = reqMapper.listByPlan(prodPlanId);
        rows.removeIf(row -> Integer.valueOf(BizEnums.MaterialReqStatus.VOID.getCode()).equals(row.getStatus()));
        return rows;
    }

    private List<PlMaterialReq> requireRows(Long prodPlanId, String reqNo) {
        if (!StringUtils.hasText(reqNo)) throw new BusinessValidationException("领料单号不能为空");
        List<PlMaterialReq> rows = reqMapper.listByReqNo(reqNo.trim());
        if (rows.isEmpty()) throw new BusinessValidationException("领料单不存在：" + reqNo);
        if (!Objects.equals(rows.get(0).getProdPlanId(), prodPlanId)) {
            throw new BusinessValidationException("领料单不属于该生产计划：" + reqNo);
        }
        return rows;
    }

    private PlMaterialReq requireRow(Long prodPlanId, Long materialReqId) {
        if (materialReqId == null) throw new BusinessValidationException("领料明细ID不能为空");
        PlMaterialReq row = reqMapper.selectById(materialReqId);
        if (row == null || (row.getIsDel() != null && row.getIsDel() != 0)) throw new BusinessValidationException("领料明细不存在");
        if (!Objects.equals(row.getProdPlanId(), prodPlanId)) throw new BusinessValidationException("领料明细不属于该生产计划");
        return row;
    }

    private Long planId(Long prodPlanId) { return prodPlanId; }

    private void assertCanMaintain(PlProdPlan plan) { assertCanOperate(plan, true); }

    private void assertCanOperate(PlProdPlan plan) { assertCanOperate(plan, false); }

    private void assertCanOperate(PlProdPlan plan, boolean allowPlanMaintain) {
        LoginUserContext.LoginUser login = LoginUserContext.get();
        if (login == null || login.id() == null) throw new com.chengtai.fashionmgmt.common.ForbiddenException("未登录，不能操作领料单");
        if (authorizationService.hasPermission(login.id(), "*", "*")) return;
        if (allowPlanMaintain && (authorizationService.hasPermission(login.id(), "/production", Constants.PermissionAction.ADD)
                || authorizationService.hasPermission(login.id(), "/production", Constants.PermissionAction.EDIT))) return;
        CtStaff staff = staffMapper.selectById(login.id());
        if (staff == null) throw new com.chengtai.fashionmgmt.common.ForbiddenException("当前员工不存在");
        if (Objects.equals(staff.getDeptId(), plan.getDeptId())) return;
        CtDept dept = plan.getDeptId() == null ? null : deptMapper.selectById(plan.getDeptId());
        if (dept != null && Objects.equals(dept.getLeaderStaffId(), staff.getId())) return;
        boolean groupLeader = taskMapper.listByPlanId(plan.getId()).stream()
                .anyMatch(task -> Objects.equals(task.getLeaderId(), staff.getId()));
        if (!groupLeader) throw new com.chengtai.fashionmgmt.common.ForbiddenException("仅主管部门和各工序组长可以操作领料单");
    }

    private void fill(PlMaterialReq row, String reqNo, PlProdPlan plan, PlMaterialReqGroup request,
                      PlMaterialReq src, Integer seqNo, String reqDate, Long applicantId, boolean existing) {
        BigDecimal qty = src.getQtyReq() == null ? BigDecimal.ZERO : src.getQtyReq();
        BigDecimal price = src.getPrice() == null ? BigDecimal.ZERO : src.getPrice();
        row.setDeptId(plan.getDeptId());
        row.setReqNo(reqNo);
        row.setSeqNo(seqNo);
        row.setProdPlanId(plan.getId());
        row.setOrderId(plan.getOrderId());
        row.setOrderItemId(src.getOrderItemId());
        row.setStyleCode(src.getStyleCode());
        row.setProcessStage(src.getProcessStage() == null ? plan.getProdProcess() : src.getProcessStage());
        row.setReqType(request.getReqType());
        row.setItemType(src.getItemType() == null ? request.getReqType() : src.getItemType());
        row.setReqDate(reqDate);
        row.setApplicantId(applicantId);
        row.setMaterialId(src.getMaterialId());
        row.setPart(StringUtils.hasText(src.getPart()) ? src.getPart().trim() : "整件");
        row.setColor(StringUtils.hasText(src.getColor()) ? src.getColor().trim() : null);
        row.setUnit(StringUtils.hasText(src.getUnit()) ? src.getUnit().trim() : "米");
        row.setPrice(price);
        row.setWarehouseId(src.getWarehouseId());
        row.setRemark(src.getRemark());
        if (!existing) {
            row.setStatus(BizEnums.MaterialReqStatus.NEW.getCode());
            row.setOrderSource(src.getOrderSource() == null ? 1 : src.getOrderSource());
            row.setSourceReqNo(src.getSourceReqNo());
            row.setQtyIssued(BigDecimal.ZERO);
            row.setQtyShortage(BigDecimal.ZERO);
            row.setQtyShortageIssued(BigDecimal.ZERO);
            row.setQtyShortageClosed(BigDecimal.ZERO);
            row.setQtyReturned(BigDecimal.ZERO);
            row.setShortageStatus(0);
            row.setShortageRemark(null);
            row.setStockOutNo(null);
            row.setIssueDate(null);
        }
        BigDecimal netIssued = zero(row.getQtyIssued()).subtract(zero(row.getQtyReturned()));
        if (qty.compareTo(netIssued) < 0) {
            throw new BusinessValidationException("第 " + seqNo + " 行需求数量不能小于已领净数量 " + plain(netIssued));
        }
        row.setQtyReq(qty);
        if (existing) row.setStatus(row.getStatus() == null ? BizEnums.MaterialReqStatus.NEW.getCode() : row.getStatus());
        BigDecimal amountBase = zero(row.getQtyIssued()).signum() > 0 ? zero(row.getQtyIssued()) : qty;
        row.setAmount(amountBase.multiply(price).setScale(2, RoundingMode.HALF_UP));
        if (!existing) row.setCompanyId(plan.getCompanyId());
    }

    /** 校验领料单：类型、明细非空、每行材料/数量必填；仓库允许保存后再选。 */
    private void validate(PlMaterialReqGroup request) {
        if (request.getReqType() == null
                || request.getReqType() < BizEnums.MaterialReqType.MAIN.getCode()
                || request.getReqType() > BizEnums.MaterialReqType.SUPPLEMENT.getCode()) {
            throw new BusinessValidationException("领料类型必须为主料、辅料或补料");
        }
        List<PlMaterialReq> items = request.getItems();
        if (items == null || items.isEmpty()) throw new BusinessValidationException("请至少添加一条领料明细");
        int seq = 1;
        for (PlMaterialReq item : items) {
            Integer itemType = item.getItemType() == null ? request.getReqType() : item.getItemType();
            if (itemType < BizEnums.MaterialReqType.MAIN.getCode() || itemType > BizEnums.MaterialReqType.SUPPLEMENT.getCode()) {
                throw new BusinessValidationException("第 " + seq + " 行主料/辅料只能选择主料、辅料或补料");
            }
            item.setItemType(itemType);
            if (item.getMaterialId() == null) throw new BusinessValidationException("第 " + seq + " 行未选择材料");
            if (item.getQtyReq() == null || item.getQtyReq().compareTo(BigDecimal.ZERO) <= 0) {
                throw new BusinessValidationException("第 " + seq + " 行申请数量必须大于 0");
            }
            BigDecimal qty = item.getQtyReq().setScale(2, RoundingMode.HALF_UP);
            if (qty.compareTo(BigDecimal.ZERO) <= 0) throw new BusinessValidationException("第 " + seq + " 行申请数量四舍五入后为 0，请调整");
            item.setQtyReq(qty);
            seq++;
        }
    }

    private List<PlMaterialReqGroup> group(List<PlMaterialReq> rows) {
        Map<String, PlMaterialReqGroup> map = new LinkedHashMap<>();
        for (PlMaterialReq row : rows) {
            PlMaterialReqGroup group = map.computeIfAbsent(row.getReqNo(), key -> {
                PlMaterialReqGroup g = new PlMaterialReqGroup();
                g.setReqNo(key);
                g.setReqType(row.getReqType());
                g.setReqDate(row.getReqDate());
                g.setApplicantId(row.getApplicantId());
                g.setProdPlanId(row.getProdPlanId());
                g.setOrderId(row.getOrderId());
                g.setStatus(row.getStatus());
                g.setOrderSource(row.getOrderSource());
                g.setSourceReqNo(row.getSourceReqNo());
                g.setStockOutNo(row.getStockOutNo());
                g.setIssueDate(row.getIssueDate());
                g.setRemark(row.getRemark());
                g.setItems(new ArrayList<>());
                return g;
            });
            group.getItems().add(row);
        }
        return new ArrayList<>(map.values());
    }

    private String materialLabel(PlMaterialReq row) {
        String name = StringUtils.hasText(row.getMaterialName()) ? row.getMaterialName() : "材料#" + row.getMaterialId();
        return StringUtils.hasText(row.getMaterialCode()) ? row.getMaterialCode() + " " + name : name;
    }

    private void markOrderProducing(Long prodPlanId, String reqNo) {
        PlProdPlan plan = planMapper.selectById(prodPlanId);
        if (plan == null || plan.getOrderId() == null) return;
        OdOrder order = orderMapper.selectActiveById(plan.getOrderId());
        if (order == null || BizEnums.OrderStatus.PRODUCING.matches(order.getStatus())) return;
        int changed = orderMapper.updateStatusIfCurrent(order.getId(),
                BizEnums.OrderStatus.WAIT_PRODUCING.getCode(), BizEnums.OrderStatus.PRODUCING.getCode());
        if (changed == 1) {
            orderMapper.insertStatusLog(order.getId(), order.getDeptId(),
                    BizEnums.OrderStatus.WAIT_PRODUCING.getCode(), BizEnums.OrderStatus.PRODUCING.getCode(),
                    currentUserId(), "领料确认：" + reqNo);
        }
    }

    private BigDecimal pendingShortage(PlMaterialReq row) {
        return zero(row.getQtyShortage()).subtract(zero(row.getQtyShortageIssued())).subtract(zero(row.getQtyShortageClosed()));
    }

    private String stockKey(Long warehouseId, Long materialId, String color) {
        return warehouseId + "|" + materialId + "|" + (color == null ? "" : color.trim());
    }

    private String safe(String value) { return value == null ? "" : value.trim(); }
    private String plain(BigDecimal value) { return zero(value).stripTrailingZeros().toPlainString(); }

    private Long currentUserId() {
        LoginUserContext.LoginUser user = LoginUserContext.get();
        return user == null ? null : user.id();
    }

    private BigDecimal zero(BigDecimal value) { return value == null ? BigDecimal.ZERO : value; }
}
