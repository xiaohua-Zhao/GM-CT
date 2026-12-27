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
import com.chengtai.fashionmgmt.module.st.entity.StStock;
import com.chengtai.fashionmgmt.module.st.mapper.StStockMapper;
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
 * 生产领料业务实现（单表 t_pl_material_req）。
 * <p>
 * 核心约束：保存只做登记，不扣减库存、不生成出库单；
 * 计划下发时按领料单生成"待确认"的出库流水，库存在出入库流水确认时才校验并扣减。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PlMaterialReqServiceImpl implements PlMaterialReqService {

    /** 生产计划状态：初始（新建未下发）。 */

    private final PlMaterialReqMapper reqMapper;
    private final PlProdPlanMapper planMapper;
    private final OdOrderMapper orderMapper;
    private final StStockMapper stockMapper;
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
        // 只带出计划选中的订单明细，并按计划工序类别过滤 BOM。
        return reqMapper.selectTemplateByPlan(prodPlanId);
    }

    /** 保存领料单草稿：新增生成单号，覆盖复用原单号；状态固定新建，不触碰库存。 */
    @Override
    @Transactional
    public PlMaterialReqGroup save(Long prodPlanId, PlMaterialReqGroup request) {
        PlProdPlan plan = planMapper.selectById(prodPlanId);
        if (plan == null) {
            throw new BusinessValidationException("生产计划不存在");
        }
        assertCanMaintain(plan);
        // 领料单只在计划未下发时维护；下发后流水已生成，再改会跟出库单对不上。
        if (!Integer.valueOf(BizEnums.ProdPlanStatus.DRAFT.getCode()).equals(plan.getStatus())) {
            throw new BusinessValidationException("计划已下发生产，不能再新增或修改领料单");
        }
        validate(request);

        Long userId = currentUserId();
        String today = LocalDate.now().toString();
        // 有 req_no 视为覆盖编辑，没有就新建并后台生成单号。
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
            if (oldRows.isEmpty()) {
                throw new BusinessValidationException("领料单不存在：" + reqNo);
            }
            PlMaterialReq first = oldRows.get(0);
            if (!Objects.equals(first.getProdPlanId(), prodPlanId)) {
                throw new BusinessValidationException("领料单不属于该生产计划：" + reqNo);
            }
            if (!Integer.valueOf(BizEnums.MaterialReqStatus.NEW.getCode()).equals(first.getStatus())) {
                throw new BusinessValidationException("计划已下发或领料单已作废，不能修改");
            }
            reqDate = first.getReqDate();
            applicantId = first.getApplicantId();
        }

        List<PlMaterialReq> items = request.getItems();
        // 单表存明细，uk(plan,req_no,seq_no) 决定了不能"先删后插"：
        // 覆盖编辑按行复用原主键与原行号，新增行取 MAX(seq_no)+1，多出的旧行逻辑删除，行号不回收。
        // 1) 复用已有行（保持原行号，避免唯一键冲突）。
        int reuse = Math.min(oldRows.size(), items.size());
        for (int i = 0; i < reuse; i++) {
            PlMaterialReq row = oldRows.get(i);
            fill(row, reqNo, plan, request, items.get(i), row.getSeqNo(), reqDate, applicantId);
            reqMapper.updateBusiness(row);
        }
        // 2) 多出来的新行按 MAX(seq_no)+1 追加。
        for (int i = oldRows.size(); i < items.size(); i++) {
            PlMaterialReq row = new PlMaterialReq();
            row.setCompanyId(plan.getCompanyId());
            row.setSeqNo(reqMapper.nextSeqNo(reqNo));
            fill(row, reqNo, plan, request, items.get(i), row.getSeqNo(), reqDate, applicantId);
            reqMapper.insertBusiness(row, userId);
        }
        // 3) 新明细比旧明细少的部分，逻辑删除多余旧行（行号不回收，避免撞唯一键）。
        for (int i = items.size(); i < oldRows.size(); i++) {
            reqMapper.deleteById(oldRows.get(i).getId());
        }

        log.info("[MATERIAL_REQ][SAVE] planId={} reqNo={} creating={} lines={}",
                prodPlanId, reqNo, creating, items.size());
        return group(reqMapper.listByReqNo(reqNo)).stream().findFirst().orElse(null);
    }

    /** 组长确认领料：已出库 → 已领料，并复核账面库存不为负。 */
    @Override
    @Transactional
    public PlMaterialReqGroup confirmPick(Long prodPlanId, String reqNo) {
        PlProdPlan plan = planMapper.selectById(prodPlanId);
        if (plan == null) throw new BusinessValidationException("生产计划不存在");
        assertCanOperate(plan);
        List<PlMaterialReq> rows = requireRows(prodPlanId, reqNo);
        // 只有在"已出库"的单才能确认领料，新建/待出库都还没有实发数量。
        if (!Integer.valueOf(BizEnums.MaterialReqStatus.OUT.getCode()).equals(rows.get(0).getStatus())) {
            throw new BusinessValidationException("仅已出库的领料单可确认领料");
        }
        // 出库确认时已扣库存，这里不再扣；但仍逐行回查库存行，账面缺失或为负时拒绝确认。
        List<String> problems = new ArrayList<>();
        for (PlMaterialReq row : rows) {
            StStock stock = stockMapper.selectByWarehouseMaterialColor(
                    row.getWarehouseId(), row.getMaterialId(), row.getColor());
            if (stock == null) {
                problems.add(materialLabel(row) + " 在该仓库已无库存记录");
            } else if (stock.getQtyOnHand() == null || stock.getQtyOnHand().compareTo(BigDecimal.ZERO) < 0) {
                problems.add(materialLabel(row) + " 现存量为负（"
                        + (stock.getQtyOnHand() == null ? "空" : stock.getQtyOnHand().toPlainString())
                        + "），请先处理库存差异");
            }
        }
        if (!problems.isEmpty()) {
            throw new BusinessValidationException("库存不足，不能确认领料：" + String.join("；", problems));
        }
        reqMapper.markPicked(prodPlanId, reqNo);
        // 领料确认即任务领取：领取人/领取时间取当前确认人与确认时间，待领取任务同步推进为已领取。
        taskMapper.markClaimedByPlan(prodPlanId, currentUserId(),
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        markOrderProducing(prodPlanId, reqNo);
        log.info("[MATERIAL_REQ][CONFIRM_PICK] planId={} reqNo={} lines={}", prodPlanId, reqNo, rows.size());
        return group(reqMapper.listByReqNo(reqNo)).stream().findFirst().orElse(null);
    }

    /**
     * 工序组长批量确认领料：逐张走 confirmPick 的完整校验（必须已出库 + 账面库存不为负），
     * 任一张不满足即抛业务异常，整个事务回滚，不会出现"部分确认"。
     */
    @Override
    @Transactional
    public List<PlMaterialReqGroup> confirmPickBatch(Long prodPlanId, List<String> reqNos) {
        if (reqNos == null || reqNos.isEmpty()) {
            throw new BusinessValidationException("请选择要确认领料的领料单");
        }
        List<String> targets = new ArrayList<>();
        for (String reqNo : reqNos) {
            if (StringUtils.hasText(reqNo) && !targets.contains(reqNo.trim())) {
                targets.add(reqNo.trim());
            }
        }
        if (targets.isEmpty()) {
            throw new BusinessValidationException("请选择要确认领料的领料单");
        }
        List<PlMaterialReqGroup> confirmed = new ArrayList<>();
        for (String reqNo : targets) {
            confirmed.add(confirmPick(prodPlanId, reqNo));
        }
        log.info("[MATERIAL_REQ][CONFIRM_PICK_BATCH] planId={} count={} reqNos={}",
                prodPlanId, targets.size(), targets);
        return confirmed;
    }

    /** 作废：已出库 / 已领料不可作废。 */
    @Override
    @Transactional
    public PlMaterialReqGroup voidReq(Long prodPlanId, String reqNo) {
        PlProdPlan plan = planMapper.selectById(prodPlanId);
        if (plan == null) throw new BusinessValidationException("生产计划不存在");
        assertCanMaintain(plan);
        List<PlMaterialReq> rows = requireRows(prodPlanId, reqNo);
        Integer status = rows.get(0).getStatus();
        // 作废四连挡：已出库/已领料有库存痕迹不能作废；已作废不重复；待出库的得先在流水作废出库单。
        if (Integer.valueOf(BizEnums.MaterialReqStatus.OUT.getCode()).equals(status)
                || Integer.valueOf(BizEnums.MaterialReqStatus.PICKED.getCode()).equals(status)) {
            throw new BusinessValidationException("已出库或已领料的领料单不能作废");
        }
        if (Integer.valueOf(BizEnums.MaterialReqStatus.VOID.getCode()).equals(status)) {
            throw new BusinessValidationException("领料单已作废");
        }
        if (Integer.valueOf(BizEnums.MaterialReqStatus.WAIT_OUT.getCode()).equals(status)) {
            throw new BusinessValidationException("领料单已生成出库单，请先在出入库流水作废该出库单");
        }
        reqMapper.updateStatusByReqNo(prodPlanId, reqNo, BizEnums.MaterialReqStatus.VOID.getCode());
        log.info("[MATERIAL_REQ][VOID] planId={} reqNo={}", prodPlanId, reqNo);
        return group(reqMapper.listByReqNo(reqNo)).stream().findFirst().orElse(null);
    }

    /** 读取指定计划的某张领料单，不存在或不属于该计划时抛出业务异常。 */
    private List<PlMaterialReq> requireRows(Long prodPlanId, String reqNo) {
        if (!StringUtils.hasText(reqNo)) {
            throw new BusinessValidationException("领料单号不能为空");
        }
        List<PlMaterialReq> rows = reqMapper.listByReqNo(reqNo.trim());
        if (rows.isEmpty()) {
            throw new BusinessValidationException("领料单不存在：" + reqNo);
        }
        if (!Objects.equals(rows.get(0).getProdPlanId(), prodPlanId)) {
            throw new BusinessValidationException("领料单不属于该生产计划：" + reqNo);
        }
        return rows;
    }

    /** 用提交行覆盖目标行的业务字段，数量按 2 位小数四舍五入，金额按 申请数量 × 单价 预置。 */
    /** 领料单维护（新增/修改/作废）：拥有「生产计划」新增或编辑权限即可操作，兼容主管部门、部门负责人、工序组长。 */
    private void assertCanMaintain(PlProdPlan plan) {
        assertCanOperate(plan, true);
    }

    /** 主管、部门负责人或该计划工序组长可执行领料确认等生产领用动作；计划维护权限不自动放开确认领料。 */
    private void assertCanOperate(PlProdPlan plan) {
        assertCanOperate(plan, false);
    }

    /** 主管部门成员、部门负责人或该计划工序组长均可操作领料单；计划维护权限可放开新增/修改/作废。 */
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
                      PlMaterialReq src, Integer seqNo, String reqDate, Long applicantId) {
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
        row.setStatus(BizEnums.MaterialReqStatus.NEW.getCode());
        row.setMaterialId(src.getMaterialId());
        row.setPart(StringUtils.hasText(src.getPart()) ? src.getPart().trim() : "整件");
        row.setColor(StringUtils.hasText(src.getColor()) ? src.getColor().trim() : null);
        row.setUnit(StringUtils.hasText(src.getUnit()) ? src.getUnit().trim() : "米");
        row.setQtyReq(qty);
        row.setPrice(price);
        row.setQtyIssued(BigDecimal.ZERO);
        row.setAmount(qty.multiply(price).setScale(2, RoundingMode.HALF_UP));
        row.setWarehouseId(src.getWarehouseId());
        row.setRemark(src.getRemark());
    }

    /** 校验领料单草稿：类型、明细非空、每行材料/数量/仓库必填，数量按 2 位小数归一。 */
    private void validate(PlMaterialReqGroup request) {
        if (request.getReqType() == null
                || request.getReqType() < BizEnums.MaterialReqType.MAIN.getCode()
                || request.getReqType() > BizEnums.MaterialReqType.SUPPLEMENT.getCode()) {
            throw new BusinessValidationException("领料类型必须为主料、辅料或补料");
        }
        List<PlMaterialReq> items = request.getItems();
        if (items == null || items.isEmpty()) {
            throw new BusinessValidationException("请至少添加一条领料明细");
        }
        int seq = 1;
        for (PlMaterialReq item : items) {
            Integer itemType = item.getItemType() == null ? request.getReqType() : item.getItemType();
            if (itemType < BizEnums.MaterialReqType.MAIN.getCode() || itemType > BizEnums.MaterialReqType.SUPPLEMENT.getCode()) {
                throw new BusinessValidationException("第 " + seq + " 行主料/辅料只能选择主料、辅料或补料");
            }
            item.setItemType(itemType);
            if (item.getMaterialId() == null) {
                throw new BusinessValidationException("第 " + seq + " 行未选择材料");
            }
            if (item.getQtyReq() == null || item.getQtyReq().compareTo(BigDecimal.ZERO) <= 0) {
                throw new BusinessValidationException("第 " + seq + " 行申请数量必须大于 0");
            }
            BigDecimal qty = item.getQtyReq().setScale(2, RoundingMode.HALF_UP);
            if (qty.compareTo(BigDecimal.ZERO) <= 0) {
                throw new BusinessValidationException("第 " + seq + " 行申请数量四舍五入后为 0，请调整");
            }
            item.setQtyReq(qty);
            if (item.getWarehouseId() == null) {
                throw new BusinessValidationException("第 " + seq + " 行未选择发料仓库");
            }
            seq++;
        }
    }

    /** 把按行返回的数据按 req_no 聚合成"一张单"，单头取同单第一行。 */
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

    /** 材料展示名：编码 + 名称，缺名称时退回 ID 或"材料"。 */
    private String materialLabel(PlMaterialReq row) {
        String name = StringUtils.hasText(row.getMaterialName()) ? row.getMaterialName() : "材料#" + row.getMaterialId();
        return StringUtils.hasText(row.getMaterialCode()) ? row.getMaterialCode() + " " + name : name;
    }

    /** 任一生产计划完成领料确认后，订单进入生产中。 */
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
            log.info("[MATERIAL_REQ][ORDER_PRODUCING] planId={} orderId={} reqNo={}",
                    prodPlanId, order.getId(), reqNo);
        }
    }

    /** 当前登录用户 ID。 */
    private Long currentUserId() {
        LoginUserContext.LoginUser user = LoginUserContext.get();
        return user == null ? null : user.id();
    }
}
