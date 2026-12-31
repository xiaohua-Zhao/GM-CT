package com.chengtai.fashionmgmt.module.pl.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chengtai.fashionmgmt.common.AbstractBaseService;
import com.chengtai.fashionmgmt.common.BusinessLogJson;
import com.chengtai.fashionmgmt.common.BusinessValidationException;
import com.chengtai.fashionmgmt.common.BusinessValueUtils;
import com.chengtai.fashionmgmt.common.ColumnNames;
import com.chengtai.fashionmgmt.common.enums.BizEnums;
import com.chengtai.fashionmgmt.module.auth.context.CompanyContext;
import com.chengtai.fashionmgmt.module.auth.context.LoginUserContext;
import com.chengtai.fashionmgmt.module.ct.entity.CtDept;
import com.chengtai.fashionmgmt.module.ct.mapper.CtDeptMapper;
import com.chengtai.fashionmgmt.module.ct.service.CompanyService;
import com.chengtai.fashionmgmt.module.od.entity.OdOrder;
import com.chengtai.fashionmgmt.module.od.entity.OdOrderItem;
import com.chengtai.fashionmgmt.module.od.mapper.OdOrderItemMapper;
import com.chengtai.fashionmgmt.module.od.mapper.OdOrderMapper;
import com.chengtai.fashionmgmt.module.od.service.OdOrderFlowService;
import com.chengtai.fashionmgmt.module.pl.entity.PlMaterialReq;
import com.chengtai.fashionmgmt.module.pl.entity.PlPlanProcess;
import com.chengtai.fashionmgmt.module.pl.entity.PlProdPlan;
import com.chengtai.fashionmgmt.module.pl.entity.PlTask;
import com.chengtai.fashionmgmt.module.pl.entity.PlTaskSub;
import com.chengtai.fashionmgmt.module.pl.dto.PlanProgress;
import com.chengtai.fashionmgmt.module.pl.dto.PlanStyleQty;
import com.chengtai.fashionmgmt.module.pl.mapper.PlMaterialReqMapper;
import com.chengtai.fashionmgmt.module.pl.mapper.PlPlanProcessMapper;
import com.chengtai.fashionmgmt.module.pl.mapper.PlProdPlanMapper;
import com.chengtai.fashionmgmt.module.pl.mapper.PlTaskMapper;
import com.chengtai.fashionmgmt.module.pl.mapper.PlTaskSubMapper;
import com.chengtai.fashionmgmt.module.pl.service.PlMaterialReqService;
import com.chengtai.fashionmgmt.module.pl.service.PlProdPlanService;
import com.chengtai.fashionmgmt.module.st.entity.StFlow;
import com.chengtai.fashionmgmt.module.st.mapper.StFlowMapper;
import com.chengtai.fashionmgmt.module.sys.entity.SysStyleProcess;
import com.chengtai.fashionmgmt.module.sys.mapper.SysStyleProcessMapper;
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
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** 生产计划业务服务，保存、修改和删除均使用自定义 SQL。 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PlProdPlanServiceImpl extends AbstractBaseService<PlProdPlanMapper, PlProdPlan> implements PlProdPlanService {
    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");


    private final PlProdPlanMapper mapper;
    private final PlTaskMapper taskMapper;
    private final PlTaskSubMapper subMapper;
    private final PlPlanProcessMapper planProcessMapper;
    private final PlMaterialReqMapper materialReqMapper;
    private final PlMaterialReqService materialReqService;
    private final StFlowMapper flowMapper;
    private final SysStyleProcessMapper styleProcessMapper;
    private final CodeGeneratorService codeGeneratorService;
    private final BusinessLogJson logJson;
    private final OdOrderFlowService orderFlowService;
    private final OdOrderMapper orderMapper;
    private final OdOrderItemMapper orderItemMapper;
    private final CtDeptMapper deptMapper;
    private final CompanyService companyService;

    /** 分页查询可创建生产计划的订单。 */
    @Override
    public IPage<OdOrder> pageEligibleOrders(long current, long size, String keyword, Long unitId,
                                             String orderDateStart, String orderDateEnd,
                                             String deliveryDateStart, String deliveryDateEnd,
                                             Integer prodProcess) {
        String normalizedKeyword = StringUtils.hasText(keyword) ? keyword.trim() : null;
        Page<OdOrder> page = new Page<>(current, size);
        // 可排产判定写在 mapper 的 pageEligibleOrders；同一订单同一工序可以分批建计划，
        // 这里按订单+当前生产工序汇总已下发数量，剩余数量由订单总数量减去已下发数量得出。
        IPage<OdOrder> result = mapper.pageEligibleOrders(page, normalizedKeyword, unitId,
                orderDateStart, orderDateEnd, deliveryDateStart, deliveryDateEnd, prodProcess);
        for (OdOrder order : result.getRecords()) {
            BigDecimal issued = zero(order.getIssuedQty());
            BigDecimal orderQty = zero(order.getQtyTotal());
            order.setIssuedQty(issued);
            order.setRemainingQty(orderQty.subtract(issued).max(BigDecimal.ZERO));
        }
        return result;
    }

    /**
     * 新增生产计划：仅登记计划本身（状态初始），不生成工序任务、不推进订单状态。
     * 工序任务与订单投产在"下发生产"时统一完成。
     */
    @Override
    @Transactional
    public boolean create(PlProdPlan request) {
        log.info("[PL_PROD_PLAN][CREATE][IN] class={} method={} request={}",
                "PlProdPlanServiceImpl", "create", logJson.toJson(request));
        request.setId(null);
        // 新建阶段不允许带入下达人/下达时间/已下发状态，统一由下发动作写入。
        request.setReleaseBy(null);
        request.setReleaseTime(null);
        normalize(request);
        // 生产计划继承订单所属公司；无来源订单时默认当前写入公司（跨公司全部视图默认本公司）
        OdOrder sourceOrder = request.getOrderId() == null ? null : orderMapper.selectById(request.getOrderId());
        if (request.getOrderId() != null && sourceOrder == null) {
            throw new BusinessValidationException("关联订单不存在或无权访问");
        }
        Long companyId;
        if (sourceOrder != null && sourceOrder.getCompanyId() != null && sourceOrder.getCompanyId() > 0) {
            companyId = sourceOrder.getCompanyId();
        } else {
            companyId = companyService.resolveCreateCompanyId(request.getCompanyId());
        }
        request.setCompanyId(companyId);
        if (request.getDeptId() != null && !companyService.deptBelongsToCompany(request.getDeptId(), companyId)) {
            throw new BusinessValidationException("归属部门必须属于订单所属公司");
        }
        if (request.getDeptId() == null || !companyService.deptBelongsToCompany(request.getDeptId(), companyId)) {
            request.setDeptId(companyService.resolveDeptForCompany(null,
                    sourceOrder == null ? null : sourceOrder.getDeptId(), companyId));
        }
        // 生产计划单号一律后台生成，忽略客户端传入值。
        request.setProdPlanNo(codeGeneratorService.generate("PROD_PLAN").getPreviewCode());
        validate(request, true);
        if (mapper.countByPlanNo(request.getProdPlanNo(), null) > 0) {
            throw new BusinessValidationException("生产计划单号已存在：" + request.getProdPlanNo());
        }
        // 同一订单同一工序允许分批建计划，不再因为“已存在计划”直接拦截，
        // 改为按款式校验累计下发数量，超出时明确报出计划单号和具体款式。
        validateQuota(request, request.getProcessRows(), null);
        int affected = mapper.insertBusiness(request, currentUserId());
        if (affected == 1) {
            // 新增弹框一次提交：计划头落库后，在同一事务内保存可编辑的工序清单与领料单。
            // 任一下游保存失败都会回滚计划头，避免留下只有计划头、无法下发的半成品。
            if (request.getProcessRows() != null && !request.getProcessRows().isEmpty()) {
                saveProcesses(request.getId(), request.getProcessRows());
            }
            if (request.getMaterialReq() != null) {
                materialReqService.save(request.getId(), request.getMaterialReq());
            }
            markOrderWaitProducing(request.getId(), request.getOrderId(), currentUserId(),
                    "新增生产计划：" + request.getProdPlanNo());
        }
        log.info("[PL_PROD_PLAN][CREATE][OUT] class={} method={} affected={} id={} planNo={} processRows={} materialRows={}",
                "PlProdPlanServiceImpl", "create", affected, request.getId(), request.getProdPlanNo(),
                request.getProcessRows() == null ? 0 : request.getProcessRows().size(),
                request.getMaterialReq() == null || request.getMaterialReq().getItems() == null
                        ? 0 : request.getMaterialReq().getItems().size());
        return affected == 1;
    }

    /**
     * 修改生产计划：仅初始状态可改；保护计划单号、关联订单、下达信息，重新校验日期和数量。
     */
    @Override
    @Transactional
    public boolean update(PlProdPlan request) {
        log.info("[PL_PROD_PLAN][UPDATE][IN] class={} method={} id={} request={}",
                "PlProdPlanServiceImpl", "update", request.getId(), logJson.toJson(request));
        PlProdPlan existing = findById(request.getId());
        if (existing == null) {
            throw new BusinessValidationException("生产计划不存在");
        }
        if (!Integer.valueOf(BizEnums.ProdPlanStatus.DRAFT.getCode()).equals(existing.getStatus())) {
            throw new BusinessValidationException("已下发的生产计划不允许修改数量和日期");
        }
        String originalPlanNo = existing.getProdPlanNo();
        Long originalOrderId = existing.getOrderId();
        Long originalCompanyId = existing.getCompanyId();
        BusinessValueUtils.copyNonNullProperties(request, existing);
        existing.setProdPlanNo(originalPlanNo);
        existing.setOrderId(originalOrderId);
        // 所属公司/订单归属创建后不允许修改，归属部门必须仍属于计划所属公司
        existing.setCompanyId(originalCompanyId);
        if (existing.getDeptId() != null && originalCompanyId != null && !companyService.deptBelongsToCompany(existing.getDeptId(), originalCompanyId)) {
            throw new BusinessValidationException("归属部门必须属于生产计划所属公司");
        }
        // 下达信息与状态只能由下发动作维护，编辑时不允许覆盖。
        existing.setReleaseBy(null);
        existing.setReleaseTime(null);
        existing.setStatus(BizEnums.ProdPlanStatus.DRAFT.getCode());
        normalize(existing);
        validate(existing, false);
        List<PlPlanProcess> quotaRows = request.getProcessRows();
        if (quotaRows == null || quotaRows.isEmpty()) {
            quotaRows = listProcesses(existing.getId());
        }
        validateQuota(existing, quotaRows, existing.getId());
        int affected = mapper.updateBusiness(existing);
        if (affected == 1) {
            // 编辑弹框与新增弹框保持一致：计划头、工序清单、领料单一次提交，
            // 任意后续保存失败都回滚计划头修改，避免界面显示成功但明细未更新。
            if (request.getProcessRows() != null && !request.getProcessRows().isEmpty()) {
                saveProcesses(existing.getId(), request.getProcessRows());
            }
            if (request.getMaterialReq() != null) {
                materialReqService.save(existing.getId(), request.getMaterialReq());
            }
        }
        log.info("[PL_PROD_PLAN][UPDATE][OUT] class={} method={} affected={} id={} planNo={} processRows={} materialRows={}",
                "PlProdPlanServiceImpl", "update", affected, existing.getId(), existing.getProdPlanNo(),
                request.getProcessRows() == null ? 0 : request.getProcessRows().size(),
                request.getMaterialReq() == null || request.getMaterialReq().getItems() == null
                        ? 0 : request.getMaterialReq().getItems().size());
        return affected == 1;
    }

    /**
     * 查询生产计划的工序清单（t_pl_plan_process）。
     */
    @Override
    public List<PlPlanProcess> listProcesses(Long prodPlanId) {
        if (prodPlanId == null) {
            return new ArrayList<>();
        }
        return planProcessMapper.listByPlanId(prodPlanId);
    }

    /**
     * 保存生产计划的工序清单：整体覆盖。
     * 已有报工进度的工序不允许调整，避免进度和工资对不上。
     */
    @Override
    @Transactional
    public List<PlPlanProcess> saveProcesses(Long prodPlanId, List<PlPlanProcess> rows) {
        PlProdPlan plan = findById(prodPlanId);
        if (plan == null) {
            throw new BusinessValidationException("生产计划不存在");
        }
        if (plan.getProdProcess() == null) {
            throw new BusinessValidationException("请先为生产计划选择生产工序");
        }
        if (rows == null || rows.isEmpty()) {
            throw new BusinessValidationException("请至少录入一条工序");
        }
        for (PlPlanProcess existing : listProcesses(prodPlanId)) {
            if (existing.getQtyDone() != null && existing.getQtyDone().signum() > 0) {
                throw new BusinessValidationException("工序「" + existing.getProcessName()
                        + "」已有报工进度，不允许调整工序清单");
            }
        }
        for (int i = 0; i < rows.size(); i++) {
            PlPlanProcess row = rows.get(i);
            if (!StringUtils.hasText(row.getProcessName())) {
                throw new BusinessValidationException("第 " + (i + 1) + " 行工序名称不能为空");
            }
            if (row.getQtyPlan() == null || row.getQtyPlan().signum() <= 0) {
                throw new BusinessValidationException("第 " + (i + 1) + " 行工序数量必须大于 0");
            }
        }
        validateQuota(plan, rows, plan.getId());
        // 只有没有报工进度的行会被物理删除，有进度的行上一步已拦截。
        planProcessMapper.deleteWithoutProgress(prodPlanId);
        Long userId = currentUserId();
        List<PlPlanProcess> saved = new ArrayList<>();
        int seq = 1;
        for (PlPlanProcess row : rows) {
            PlPlanProcess entity = new PlPlanProcess();
            entity.setProdPlanId(prodPlanId);
            entity.setOrderId(plan.getOrderId());
            entity.setOrderItemId(row.getOrderItemId());
            entity.setProcessStage(plan.getProdProcess());
            entity.setSeqNo(seq++);
            entity.setProcessId(row.getProcessId());
            entity.setStyleProcessId(row.getStyleProcessId());
            entity.setProcessName(row.getProcessName().trim());
            entity.setProcessDesc(row.getProcessDesc());
            entity.setQtyPlan(row.getQtyPlan());
            entity.setQtyDone(BigDecimal.ZERO);
            entity.setPrice(row.getPrice() == null ? BigDecimal.ZERO : row.getPrice());
            entity.setStatus(BizEnums.ProdProcessStatus.WAITING.getCode());
            entity.setRemark("生产计划手工维护");
            planProcessMapper.insertBusiness(entity, userId);
            saved.add(entity);
        }
        return saved;
    }

    /** 下发生产：生成待确认出库流水、领料单置待出库、生成工序任务、计划置待生产。 */
    @Override
    @Transactional
    public PlProdPlan release(Long prodPlanId) {
        PlProdPlan plan = findById(prodPlanId);
        if (plan == null) {
            throw new BusinessValidationException("生产计划不存在");
        }
        // 下发是一次性动作：只有"初始/待下发"能下发，重复点击直接拒绝，避免二次生成任务和流水。
        if (!Integer.valueOf(BizEnums.ProdPlanStatus.DRAFT.getCode()).equals(plan.getStatus())) {
            throw new BusinessValidationException("该计划已下发，不可重复下发");
        }
        // 1. 必须存在未作废的领料单（已取消审核环节），按 req_no 聚合成多张单。
        // 1. 领料单是下发的前置硬条件：作废的单先剔除，剩下的按 req_no 聚合成多张单，
        //    后面"一单一出库单号"就是按这个分组来的。
        List<PlMaterialReq> reqRows = materialReqMapper.listByPlan(prodPlanId);
        reqRows.removeIf(row -> Integer.valueOf(BizEnums.MaterialReqStatus.VOID.getCode()).equals(row.getStatus()));
        if (reqRows.isEmpty()) {
            throw new BusinessValidationException("请先新增领料单再下发生产");
        }
        Map<String, List<PlMaterialReq>> reqGroups = new LinkedHashMap<>();
        for (PlMaterialReq row : reqRows) {
            reqGroups.computeIfAbsent(row.getReqNo(), key -> new ArrayList<>()).add(row);
        }
        Long userId = currentUserId();
        String now = LocalDateTime.now().format(DT);
        String today = LocalDate.now().toString();

        // 2. 每张领料单必须已选发料仓库，否则出库时无法定位库存行。
        for (Map.Entry<String, List<PlMaterialReq>> group : reqGroups.entrySet()) {
            if (materialReqMapper.countMissingWarehouse(group.getKey()) > 0) {
                throw new BusinessValidationException("领料单 " + group.getKey() + " 存在未选择发料仓库的明细");
            }
        }
        // 3. 下发不做库存校验：库存是否足够推迟到出入库流水"确认出库"时整单校验，避免卡住排产。

        // 4. 逐张领料单（req_no）生成一个出库单号，写入"待确认"出库流水；此阶段不扣库存、不回写实发。
        for (Map.Entry<String, List<PlMaterialReq>> group : reqGroups.entrySet()) {
            String reqNo = group.getKey();
            String outboundNo = codeGeneratorService.generate("STOCK_FLOW").getPreviewCode();
            // 同一张领料单里相同仓库+物料+颜色+单位的行合并成一行出库流水，避免重复出库计划。
            Map<String, List<PlMaterialReq>> mergedRows = new LinkedHashMap<>();
            for (PlMaterialReq row : group.getValue()) {
                String mergeKey = row.getWarehouseId() + "|" + row.getMaterialId() + "|"
                        + (row.getColor() == null ? "" : row.getColor().trim()) + "|"
                        + (row.getUnit() == null ? "" : row.getUnit().trim());
                mergedRows.computeIfAbsent(mergeKey, key -> new ArrayList<>()).add(row);
            }
            int seqNo = 1;
            for (List<PlMaterialReq> lines : mergedRows.values()) {
                PlMaterialReq row = lines.get(0);
                BigDecimal qty = BigDecimal.ZERO;
                BigDecimal totalAmount = BigDecimal.ZERO;
                for (PlMaterialReq line : lines) {
                    BigDecimal lineQty = zero(line.getQtyReq());
                    qty = qty.add(lineQty);
                    totalAmount = totalAmount.add(lineQty.multiply(zero(line.getPrice())));
                }
                // 合并后单价按加权平均保留 4 位，金额按合并数量 × 单价保留 2 位。
                BigDecimal price = qty.signum() > 0
                        ? totalAmount.divide(qty, 4, RoundingMode.HALF_UP)
                        : zero(row.getPrice());
                BigDecimal amount = qty.multiply(price).setScale(2, RoundingMode.HALF_UP);
                // 4.1 写入出库流水（方向出库、业务类型领料、来源领料单），记账状态=待确认。
                StFlow flow = new StFlow();
                flow.setCompanyId(plan.getCompanyId());
                flow.setDeptId(plan.getDeptId());
                flow.setFlowNo(outboundNo);
                flow.setSeqNo(seqNo++);
                flow.setDirection(BizEnums.StockDirection.OUT.getCode());
                flow.setBizType(BizEnums.StockBizType.PURCHASE_OR_PICK.getCode());
                flow.setWarehouseId(row.getWarehouseId());
                flow.setItemType(BizEnums.StockItemType.MATERIAL.getCode());
                flow.setItemId(row.getMaterialId());
                flow.setItemCode(row.getMaterialCode());
                flow.setItemName(materialLabel(row));
                // 材料无颜色/尺码时写空串，避免 NOT NULL 列插入失败。
                flow.setColor(row.getColor() == null ? "" : row.getColor());
                flow.setSize("");
                flow.setUnit(row.getUnit());
                flow.setQty(qty);
                flow.setPrice(price);
                flow.setAmount(amount);
                flow.setSourceType(BizEnums.StockSourceType.REQUISITION.getCode());
                flow.setSourceNo(reqNo);
                flow.setFlowDate(today);
                flow.setOperatorId(userId);
                flow.setStatus(BizEnums.StockFlowStatus.WAIT_CONFIRM.getCode());
                flow.setRemark("生产计划 " + plan.getProdPlanNo() + " 领料单 " + reqNo + " 出库待确认"
                        + (lines.size() > 1 ? "（相同物料已合并 " + lines.size() + " 行）" : ""));
                flowMapper.insert(flow);
            }
            // 4.2 领料单整体回写出库单号并置为待出库，库存等确认出库时才扣。
            materialReqMapper.markWaitOut(prodPlanId, reqNo, outboundNo);
        }

        // 5. 先生成生产计划下达口径（下达人/下达时间），任务下发人/时间直接复用计划字段。
        plan.setReleaseBy(userId);
        plan.setReleaseTime(now);
        plan.setStatus(BizEnums.ProdPlanStatus.RELEASED.getCode());
        if (plan.getProdProcess() == null) {
            throw new BusinessValidationException("生产计划未指定生产工序，无法下发");
        }
        if (taskMapper.countByPlanId(prodPlanId) == 0) {
            createProcessTasks(plan, List.of(plan.getProdProcess()), userId);
        }

        // 6. 更新计划：下达人、下达时间、状态置为待生产。
        mapper.updateBusiness(plan);

        // 7. 下发计划只推进到待生产；生产中由领料确认触发。
        markOrderWaitProducing(plan.getId(), plan.getOrderId(), userId, "生产计划已下发：" + plan.getProdPlanNo());

        log.info("[PL_PROD_PLAN][RELEASE] planId={} planNo={} reqCount={} lines={}",
                prodPlanId, plan.getProdPlanNo(), reqGroups.size(), reqRows.size());
        return findById(prodPlanId);
    }

    /**
     * 驳回生产计划：工序组长在工序页发起。
     * 计划置 7 已驳回，该工序的计划工序行置 4、工序任务置 8，原因/驳回人/时间一并落库。
     */
    @Override
    @Transactional
    public PlProdPlan reject(Long prodPlanId, Integer processStage, String reason) {
        PlProdPlan plan = findById(prodPlanId);
        if (plan == null) {
            throw new BusinessValidationException("生产计划不存在");
        }
        String text = reason == null ? "" : reason.trim();
        if (!StringUtils.hasText(text)) {
            throw new BusinessValidationException("请填写驳回原因");
        }
        if (text.length() > 200) {
            throw new BusinessValidationException("驳回原因最多 200 字");
        }
        Integer status = plan.getStatus();
        if (status != null && (status == BizEnums.ProdPlanStatus.DONE.getCode() || status == BizEnums.ProdPlanStatus.CANCELED.getCode())) {
            throw new BusinessValidationException("已完工或已取消的生产计划不能驳回");
        }
        if (status != null && status == BizEnums.ProdPlanStatus.REJECTED.getCode()) {
            throw new BusinessValidationException("该计划已是驳回状态，如需继续请先撤销驳回");
        }
        Integer stage = processStage != null ? processStage : plan.getProdProcess();
        if (stage == null || stage < 1 || stage > 6) {
            throw new BusinessValidationException("驳回工序不合法");
        }
        // 已有报工进度的工序不允许驳回：驳回会把工序行/任务覆盖成驳回态，已报工和已领料的数据就对不上，
        // 这类情况应走计划取消或重排，而不是"驳回"。
        BigDecimal done = BigDecimal.ZERO;
        for (PlPlanProcess row : planProcessMapper.listByPlanStage(prodPlanId, stage)) {
            done = done.add(zero(row.getQtyDone()));
        }
        if (done.signum() > 0) {
            throw new BusinessValidationException("该工序已报工 " + done.stripTrailingZeros().toPlainString()
                    + " 件，不能驳回；如需终止请取消计划或重排");
        }
        Long userId = currentUserId();
        String now = LocalDateTime.now().format(DT);
        // 1. 计划级：状态 7 + 驳回工序/原因/驳回人/时间。
        mapper.markRejected(prodPlanId, stage, text, userId);
        // 2. 工序级：该大工序下的计划工序行全部置 4 已驳回。
        planProcessMapper.markRejectedByStage(prodPlanId, stage, text);
        // 3. 任务级：该计划该工序的工序任务置 8 已驳回，工序页据此标红。
        taskMapper.markRejectedByPlanStage(prodPlanId, stage, text, userId);

        plan.setStatus(BizEnums.ProdPlanStatus.REJECTED.getCode());
        plan.setRejectStage(stage);
        plan.setRejectReason(text);
        plan.setRejectBy(userId);
        plan.setRejectAt(now);
        log.info("[PL_PROD_PLAN][REJECT] planId={} planNo={} stage={} by={} reason={}",
                prodPlanId, plan.getProdPlanNo(), stage, userId, text);
        return plan;
    }

    /** 撤销驳回：把计划拉回可生产状态，并按实际进度还原工序行与工序任务。 */
    @Override
    @Transactional
    public PlProdPlan reopen(Long prodPlanId) {
        PlProdPlan plan = findById(prodPlanId);
        if (plan == null) {
            throw new BusinessValidationException("生产计划不存在");
        }
        // 只处理驳回态，别的状态撤销没有语义。
        if (!Integer.valueOf(BizEnums.ProdPlanStatus.REJECTED.getCode()).equals(plan.getStatus())) {
            throw new BusinessValidationException("只有已驳回的生产计划可以撤销驳回");
        }
        // 状态还原口径全部写在 SQL 里：计划按"是否下达过"回 2/1，工序行与任务按 qty_done/qty_plan
        // 重算回 1/2/3 与 1/4/5，Java 侧不重复算一套，避免两边口径分叉、丢掉已有进度。
        mapper.markReopened(prodPlanId);
        planProcessMapper.restoreByPlan(prodPlanId);
        taskMapper.restoreByPlan(prodPlanId);
        PlProdPlan reopened = findById(prodPlanId);
        log.info("[PL_PROD_PLAN][REOPEN] planId={} planNo={} status={}",
                prodPlanId, reopened == null ? null : reopened.getProdPlanNo(),
                reopened == null ? null : reopened.getStatus());
        return reopened;
    }

    /** 工序对应的车间组编码：裁剪/整烫→裁剪整烫组，缝制→缝制车缝组，剪线/包装→剪线包装组，质检→质检组。 */
    private Long resolveStageDept(Long companyId, Integer stage, Long fallbackDeptId) {
        String code = switch (stage == null ? 0 : stage) {
            case 1, 4 -> "D1-01";
            case 2 -> "D1-02";
            case 3, 5 -> "D1-03";
            case 6 -> "D1-04";
            default -> null;
        };
        if (code == null) {
            return fallbackDeptId;
        }
        CtDept dept = companyService.findEnabledDeptByCodeInCompany(companyId, code);
        return dept == null || dept.getId() == null ? fallbackDeptId : dept.getId();
    }

    /** 按当前分页和关键字查询未删除的生产计划。 */
    @Override
    public IPage<PlProdPlan> page(long current, long size, String keyword, String keywordColumn) {
        return page(current, size, keyword, keywordColumn, null);
    }

    /** 按当前分页、关键字和生产工序查询未删除的生产计划。 */
    @Override
    public IPage<PlProdPlan> page(long current, long size, String keyword, String keywordColumn,
                                  Integer prodProcess) {
        return page(current, size, keyword, keywordColumn, prodProcess, null);
    }

    /** 按列表筛选条件分页查询生产计划。 */
    @Override
    public IPage<PlProdPlan> page(long current, long size, String keyword, String keywordColumn,
                                  Integer prodProcess, Map<String, Object> filters) {
        return mapper.pagePlans(new Page<>(current, size),
                StringUtils.hasText(keyword) ? keyword.trim() : null,
                ColumnNames.check(keywordColumn), prodProcess,
                filterInt(filters, "quarter"),
                filterText(filters, "orderNo"),
                filterLong(filters, "unitId"),
                filterLong(filters, "deptId"),
                filterText(filters, "startDateStart"),
                filterText(filters, "startDateEnd"),
                filterText(filters, "endDateStart"),
                filterText(filters, "endDateEnd"),
                filterInt(filters, "status"),
                filterLong(filters, "releaseBy"),
                filterText(filters, "releaseTimeStart"),
                filterText(filters, "releaseTimeEnd"));
    }

    /** 生产计划新增弹框选择订单后，返回订单主表与明细，权限由接口统一校验生产计划新增。 */
    @Override
    public Map<String, Object> eligibleOrderDetail(Long orderId, Integer prodProcess) {
        var detail = orderFlowService.detail(orderId);
        OdOrder order = detail.getOrder();
        List<OdOrderItem> items = detail.getItems() == null ? new ArrayList<>() : detail.getItems();
        if (order != null) {
            if (prodProcess != null && prodProcess >= 1 && prodProcess <= 6) {
                Map<Long, BigDecimal> issuedByStyle = issuedStyleMap(orderId, prodProcess, null);
                Map<Long, BigDecimal> styleOrderQty = new LinkedHashMap<>();
                for (OdOrderItem item : items) {
                    if (item.getStyleId() != null) {
                        styleOrderQty.merge(item.getStyleId(), zero(item.getQty()), BigDecimal::add);
                    }
                }
                for (OdOrderItem item : items) {
                    if (item.getStyleId() != null) {
                        BigDecimal issued = zero(issuedByStyle.get(item.getStyleId()));
                        BigDecimal total = zero(styleOrderQty.get(item.getStyleId()));
                        item.setIssuedQty(issued);
                        item.setRemainingQty(total.subtract(issued).max(BigDecimal.ZERO));
                    } else {
                        item.setIssuedQty(BigDecimal.ZERO);
                        item.setRemainingQty(zero(item.getQty()));
                    }
                }
                BigDecimal issuedTotal = BigDecimal.ZERO;
                for (BigDecimal value : issuedByStyle.values()) {
                    issuedTotal = issuedTotal.add(zero(value));
                }
                order.setIssuedQty(issuedTotal);
                order.setRemainingQty(zero(order.getQtyTotal()).subtract(issuedTotal).max(BigDecimal.ZERO));
            } else {
                order.setIssuedQty(BigDecimal.ZERO);
                order.setRemainingQty(zero(order.getQtyTotal()));
                for (OdOrderItem item : items) {
                    item.setIssuedQty(BigDecimal.ZERO);
                    item.setRemainingQty(zero(item.getQty()));
                }
            }
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("order", order);
        result.put("items", items);
        return result;
    }

    /** 查询订单指定工序按款式汇总的已下发数量。 */
    private Map<Long, BigDecimal> issuedStyleMap(Long orderId, Integer prodProcess, Long excludePlanId) {
        Map<Long, BigDecimal> result = new HashMap<>();
        if (orderId == null || prodProcess == null) {
            return result;
        }
        for (PlanStyleQty row : mapper.listIssuedStyleQty(orderId, prodProcess, excludePlanId)) {
            if (row.getStyleId() != null && row.getQty() != null) {
                result.merge(row.getStyleId(), row.getQty(), BigDecimal::add);
            }
        }
        return result;
    }

    /**
     * 校验生产计划下发数量：同一订单同一工序允许分批建计划，但每个款式累计下发数量
     * 不能超过该款式订单数量；报错必须带计划单号和具体超量款式。
     */
    private void validateQuota(PlProdPlan plan, List<PlPlanProcess> rows, Long excludePlanId) {
        if (plan == null || plan.getOrderId() == null || plan.getProdProcess() == null) {
            return;
        }
        OdOrder order = orderMapper.selectActiveById(plan.getOrderId());
        if (order == null) {
            return;
        }
        String planNo = StringUtils.hasText(plan.getProdPlanNo()) ? plan.getProdPlanNo() : "新增计划";
        List<OdOrderItem> orderItems = orderItemMapper.listByOrderId(plan.getOrderId());
        Map<Long, OdOrderItem> itemById = new HashMap<>();
        Map<Long, BigDecimal> styleOrderQty = new LinkedHashMap<>();
        for (OdOrderItem item : orderItems) {
            if (item.getId() != null) {
                itemById.put(item.getId(), item);
            }
            if (item.getStyleId() != null) {
                styleOrderQty.merge(item.getStyleId(), zero(item.getQty()), BigDecimal::add);
            }
        }
        if (rows != null && !rows.isEmpty()) {
            Map<Long, BigDecimal> incomingByStyle = new LinkedHashMap<>();
            Map<Long, String> labelByStyle = new HashMap<>();
            for (PlPlanProcess row : rows) {
                OdOrderItem item = row.getOrderItemId() == null ? null : itemById.get(row.getOrderItemId());
                if (item == null || item.getStyleId() == null) {
                    continue;
                }
                incomingByStyle.merge(item.getStyleId(), zero(row.getQtyPlan()), BigDecimal::max);
                labelByStyle.putIfAbsent(item.getStyleId(), orderItemStyleLabel(item));
            }
            Map<Long, BigDecimal> issuedByStyle = issuedStyleMap(plan.getOrderId(), plan.getProdProcess(), excludePlanId);
            for (Map.Entry<Long, BigDecimal> entry : incomingByStyle.entrySet()) {
                Long styleId = entry.getKey();
                BigDecimal incoming = zero(entry.getValue());
                BigDecimal orderQty = zero(styleOrderQty.get(styleId));
                BigDecimal issued = zero(issuedByStyle.get(styleId));
                BigDecimal remaining = orderQty.subtract(issued).max(BigDecimal.ZERO);
                if (incoming.compareTo(remaining) > 0) {
                    String label = labelByStyle.getOrDefault(styleId, "款式#" + styleId);
                    throw new BusinessValidationException("生产计划【" + planNo + "】款式「" + label + "」下发数量 "
                            + qtyText(incoming) + " 件，超过该工序剩余可下发数量 " + qtyText(remaining)
                            + " 件（订单数量 " + qtyText(orderQty) + " 件，已下发 " + qtyText(issued) + " 件）");
                }
            }
        }
        BigDecimal existingTotal = zero(mapper.sumPlanQtyByOrderProcess(plan.getOrderId(), plan.getProdProcess(), excludePlanId));
        BigDecimal orderTotal = zero(order.getQtyTotal());
        BigDecimal remainingTotal = orderTotal.subtract(existingTotal).max(BigDecimal.ZERO);
        BigDecimal planQty = zero(plan.getProdQty());
        if (orderTotal.signum() > 0 && planQty.compareTo(remainingTotal) > 0) {
            throw new BusinessValidationException("生产计划【" + planNo + "】生产数量 " + qtyText(planQty)
                    + " 件，超过该工序剩余可下发数量 " + qtyText(remainingTotal)
                    + " 件（订单数量 " + qtyText(orderTotal) + " 件，已下发 " + qtyText(existingTotal) + " 件）");
        }
    }

    private String orderItemStyleLabel(OdOrderItem item) {
        String style = StringUtils.hasText(item.getStyleCode()) ? item.getStyleCode() : "款式#" + item.getStyleId();
        String spec = java.util.stream.Stream.of(item.getColor(), item.getSize())
                .filter(StringUtils::hasText).reduce((a, b) -> a + "/" + b).orElse("");
        return spec.isEmpty() ? style : style + "（" + spec + "）";
    }

    private String qtyText(BigDecimal value) {
        return zero(value).stripTrailingZeros().toPlainString();
    }

    private String filterText(Map<String, Object> filters, String key) {
        if (filters == null || filters.get(key) == null) {
            return null;
        }
        String value = String.valueOf(filters.get(key)).trim();
        return value.isEmpty() ? null : value;
    }

    private Long filterLong(Map<String, Object> filters, String key) {
        String text = filterText(filters, key);
        if (text == null) {
            return null;
        }
        try {
            return Long.valueOf(text);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private Integer filterInt(Map<String, Object> filters, String key) {
        Long value = filterLong(filters, key);
        return value == null ? null : value.intValue();
    }

    /** 生产计划归属部门选项：只返回生产部下面的启用子部门，跨公司全部视图汇总各公司生产部子树。 */
    @Override
    public List<CtDept> listProductionDeptOptions(Long companyId) {
        List<Long> companyIds = new ArrayList<>();
        if (companyId != null && companyId > 0) {
            companyIds.add(companyId);
        } else {
            Long filterCompanyId = CompanyContext.available() ? CompanyContext.filterCompanyId() : null;
            if (filterCompanyId != null && filterCompanyId > 0) {
                companyIds.add(filterCompanyId);
            } else {
                for (CtDept company : companyService.listCompanies()) {
                    companyIds.add(company.getId());
                }
            }
        }
        Map<Long, CtDept> result = new LinkedHashMap<>();
        for (Long targetCompanyId : companyIds) {
            CtDept productionRoot = findProductionRootDept(targetCompanyId);
            if (productionRoot == null) continue;
            List<Long> subtreeIds = companyService.deptSubtreeIds(productionRoot.getId());
            if (subtreeIds.size() <= 1) continue;
            for (CtDept dept : deptMapper.selectBatchIds(subtreeIds)) {
                if (Objects.equals(dept.getId(), productionRoot.getId())) continue;
                if (!Integer.valueOf(1).equals(dept.getStatus()) || Integer.valueOf(1).equals(dept.getIsDel())) continue;
                if (dept.getCompanyId() == null || !Objects.equals(dept.getCompanyId(), targetCompanyId)) continue;
                result.put(dept.getId(), dept);
            }
        }
        List<CtDept> rows = new ArrayList<>(result.values());
        rows.sort(Comparator.comparing(CtDept::getDeptLevel, Comparator.nullsLast(Integer::compareTo))
                .thenComparing(CtDept::getSortNo, Comparator.nullsLast(Integer::compareTo))
                .thenComparing(CtDept::getId, Comparator.nullsLast(Long::compareTo)));
        return rows;
    }

    /** 当前公司下的生产部根节点：按名称「生产部」查找，兼容历史编码 D21 / D1。 */
    private CtDept findProductionRootDept(Long companyId) {
        if (companyId == null || companyId <= 0) return null;
        CtDept dept = companyService.findEnabledDeptByNameInCompany(companyId, "生产部");
        if (dept == null) dept = companyService.findEnabledDeptByCodeInCompany(companyId, "D21");
        if (dept == null) dept = companyService.findEnabledDeptByCodeInCompany(companyId, "D1");
        return dept;
    }

    /** 校验生产计划归属部门必须是生产部本身或其下级部门，避免排到财务、经营等非生产部门。 */
    private void validateProductionDept(PlProdPlan entity) {
        if (entity.getDeptId() == null || entity.getCompanyId() == null || entity.getCompanyId() <= 0) return;
        CtDept productionRoot = findProductionRootDept(entity.getCompanyId());
        if (productionRoot == null) return;
        List<Long> allowedDeptIds = companyService.deptSubtreeIds(productionRoot.getId());
        if (!allowedDeptIds.contains(entity.getDeptId())) {
            throw new BusinessValidationException("归属部门只能选择生产部下面的部门");
        }
    }

    /** 按主键查询未删除的生产计划。 */
    @Override
    public PlProdPlan findById(Long id) {
        if (id == null) {
            return null;
        }
        return mapper.findByIdForBusiness(id);
    }

    /** 逻辑删除生产计划；仅初始状态可取消，已出库发料的需先退料。 */
    @Override
    @Transactional
    public boolean delete(Long id) {
        log.info("[PL_PROD_PLAN][DELETE][IN] class={} method={} id={}", "PlProdPlanServiceImpl", "delete", id);
        PlProdPlan existing = findById(id);
        if (existing == null) {
            return false;
        }
        // 取消的三道门：只有未下发的初始计划、没发过料、没生成过工序任务，才允许逻辑删除。
        if (!Integer.valueOf(BizEnums.ProdPlanStatus.DRAFT.getCode()).equals(existing.getStatus())) {
            throw new BusinessValidationException("已下发的生产计划不允许取消");
        }
        if (materialReqMapper.countIssuedByPlan(id) > 0) {
            throw new BusinessValidationException("该计划已出库发料，请先退料再取消");
        }
        if (taskMapper.countByPlanId(id) > 0) {
            throw new BusinessValidationException("该生产计划下已有工序任务，请先删除工序任务");
        }
        boolean success = mapper.logicalDelete(id) == 1;
        log.info("[PL_PROD_PLAN][DELETE][OUT] class={} method={} id={} success={}",
                "PlProdPlanServiceImpl", "delete", id, success);
        return success;
    }

    /** 补齐生产计划默认状态和数量，下达信息保持为空。 */
    private void normalize(PlProdPlan entity) {
        entity.setProdQty(BusinessValueUtils.zero(entity.getProdQty()));
        if (entity.getStatus() == null) entity.setStatus(BizEnums.ProdPlanStatus.DRAFT.getCode());
    }

    /** 校验生产计划的关联订单、开工完工日期和数量（>0 且不超过订单数量）。 */
    private void validate(PlProdPlan entity, boolean creating) {
        if (creating && !StringUtils.hasText(entity.getProdPlanNo())) {
            throw new BusinessValidationException("生产计划单号不能为空");
        }
        if (entity.getOrderId() == null) {
            throw new BusinessValidationException("请选择订单");
        }
        if (entity.getProdProcess() == null) {
            throw new BusinessValidationException("请选择生产工序");
        }
        if (entity.getProdProcess() < 1 || entity.getProdProcess() > 6) {
            throw new BusinessValidationException("生产工序只能是裁剪、缝制、剪线、整烫、包装或质检");
        }
        if (entity.getQuarter() != null && (entity.getQuarter() < 1 || entity.getQuarter() > 4)) {
            throw new BusinessValidationException("季度只能是1季度、2季度、3季度或4季度");
        }
        if (creating) {
            // 新建时额外走订单侧排产校验（评审通过 + 样衣放行 + 待生产/生产中）；
            // 修改时不重复校验，避免历史计划被新规则卡住无法改数量。
            orderFlowService.assertCanCreatePlan(entity.getOrderId());
        }
        if (!StringUtils.hasText(entity.getStartDate()) || !StringUtils.hasText(entity.getEndDate())) {
            throw new BusinessValidationException("请选择计划开工日和完工日");
        }
        if (entity.getEndDate().compareTo(entity.getStartDate()) < 0) {
            throw new BusinessValidationException("计划完工日不能早于开工日");
        }
        if (entity.getProdQty().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessValidationException("生产数量必须大于 0");
        }
        if (entity.getProdQty().stripTrailingZeros().scale() > 0) {
            throw new BusinessValidationException("生产数量必须为整数");
        }
        // 生产数量允许改小，但不能大于订单数量。
        OdOrder order = orderMapper.selectActiveById(entity.getOrderId());
        if (order != null && order.getQtyTotal() != null
                && entity.getProdQty().compareTo(order.getQtyTotal()) > 0) {
            throw new BusinessValidationException("生产数量不能大于订单数量 " + order.getQtyTotal());
        }
        validateProductionDept(entity);
    }

    /**
     * 为生产计划生成指定工序的工序任务，供对应工序页面展示。
     *
     * @param plan   已下发的生产计划
     * @param stages 工序阶段集合
     * @param userId 当前登录用户 ID，用作任务创建人
     */
    private void createProcessTasks(PlProdPlan plan, List<Integer> stages, Long userId) {
        String issuedAt = StringUtils.hasText(plan.getReleaseTime())
                ? plan.getReleaseTime() : LocalDateTime.now().format(DT);
        Long issuedBy = plan.getReleaseBy() != null ? plan.getReleaseBy() : userId;
        for (Integer stage : stages) {
            PlTask task = new PlTask();
            task.setCompanyId(plan.getCompanyId());
            task.setProdPlanId(plan.getId());
            task.setTaskNo(codeGeneratorService.generate("PROD_TASK").getPreviewCode());
            task.setSeqNo(1);
            task.setProcessStage(stage);
            // 下发人/任务下发时间与生产计划保持一致。
            task.setIssuedBy(issuedBy);
            task.setIssuedAt(issuedAt);
            // 执行组按工序落到具体车间组（裁剪整烫/缝制车缝/剪线包装/质检），拿不到才回落到计划部门。
            Long stageDeptId = resolveStageDept(plan.getCompanyId(), stage, plan.getDeptId());
            task.setDeptId(stageDeptId);
            if (stageDeptId != null) {
                CtDept stageDept = deptMapper.selectById(stageDeptId);
                if (stageDept != null && stageDept.getLeaderStaffId() != null) {
                    task.setLeaderId(stageDept.getLeaderStaffId());
                }
            }
            task.setStatus(BizEnums.ProdTaskStatus.DRAFT.getCode());
            task.setQtyPlan(plan.getProdQty());
            task.setQtyDone(BigDecimal.ZERO);
            task.setStartDatePlan(plan.getStartDate());
            task.setEndDatePlan(plan.getEndDate());
            task.setQcNeed(1);
            task.setQcStatus(0);
            task.setQcType(2);
            task.setQcQtyCheck(BigDecimal.ZERO);
            task.setQcQtyPass(BigDecimal.ZERO);
            task.setQcQtyReject(BigDecimal.ZERO);
            task.setRemark("由生产计划 " + plan.getProdPlanNo() + " 下发自动生成");
            taskMapper.insertBusiness(task, userId);
            // 6.1 款式工序里这道工序有多道小工序时，同步拆成小工序任务；没有配置就不拆。
            createSubTasks(plan, task, stage, userId);
            // 6.2 同步生成计划工序表记录，报工与进度以它为准。
            createPlanProcesses(plan, stage, userId);
        }
    }

    /**
     * 按款式工序生成计划工序行：同一大工序下有几道工序就生成几行。
     * 款式工艺没配置该工序时，退化成一行以工序名命名的默认记录，保证报工始终有可选工序。
     */
    private void createPlanProcesses(PlProdPlan plan, Integer stage, Long userId) {
        // 已有工序行直接跳过：下发自动生成与页面手工维护都会调到这里，重复插入会让报工数据翻倍。
        int exists = planProcessMapper.countByPlanId(plan.getId());
        if (exists > 0) {
            return;
        }
        List<SysStyleProcess> matched = new ArrayList<>();
        // 只取属于本大工序的款式工艺行（matchStage 先按字典类别、再按名称兜底）。
        for (SysStyleProcess row : styleProcessMapper.selectByOrderId(plan.getOrderId())) {
            if (matchStage(row, stage)) {
                matched.add(row);
            }
        }
        if (matched.isEmpty()) {
            // 款式工艺没配这道工序时退化成一行整道工序，保证报工页面总有可选工序。
            PlPlanProcess row = new PlanProcessRow(plan, stage, 1, null, null,
                    stageName(stage), null, BigDecimal.ZERO).build();
            planProcessMapper.insertBusiness(row, userId);
            return;
        }
        int seq = 1;
        for (SysStyleProcess styleProcess : matched) {
            BigDecimal price = styleProcess.getPiecePrice() == null ? BigDecimal.ZERO : styleProcess.getPiecePrice();
            BigDecimal difficulty = styleProcess.getDifficultyRate() == null ? BigDecimal.ONE : styleProcess.getDifficultyRate();
            // 落库工价 = 单件工价 × 难度系数，保留 4 位小数，计件工资按这个价算。
            price = price.multiply(difficulty).setScale(4, RoundingMode.HALF_UP);
            PlPlanProcess row = new PlanProcessRow(plan, stage, seq++,
                    styleProcess.getProcessId(), styleProcess.getId(),
                    StringUtils.hasText(styleProcess.getProcessName())
                            ? styleProcess.getProcessName() : stageName(stage),
                    styleProcess.getProcessDesc(),
                    price).build();
            planProcessMapper.insertBusiness(row, userId);
        }
    }

    /** 计划工序行的构造模板，字段一次对齐，避免各处重复赋值。 */
    private static final class PlanProcessRow {
        private final PlProdPlan plan;
        private final Integer stage;
        private final Integer seqNo;
        private final Long processId;
        private final Long styleProcessId;
        private final String name;
        private final String processDesc;
        private final BigDecimal price;

        private PlanProcessRow(PlProdPlan plan, Integer stage, Integer seqNo, Long processId,
                               Long styleProcessId, String name, String processDesc, BigDecimal price) {
            this.plan = plan;
            this.stage = stage;
            this.seqNo = seqNo;
            this.processId = processId;
            this.styleProcessId = styleProcessId;
            this.name = name;
            this.processDesc = processDesc;
            this.price = price;
        }

        private PlPlanProcess build() {
            PlPlanProcess row = new PlPlanProcess();
            row.setProdPlanId(plan.getId());
            row.setOrderId(plan.getOrderId());
            row.setProcessStage(stage);
            row.setSeqNo(seqNo);
            row.setProcessId(processId);
            row.setStyleProcessId(styleProcessId);
            row.setProcessName(name);
            row.setProcessDesc(processDesc);
            row.setQtyPlan(plan.getProdQty() == null ? BigDecimal.ZERO : plan.getProdQty());
            row.setQtyDone(BigDecimal.ZERO);
            row.setPrice(price);
            row.setStatus(BizEnums.ProdProcessStatus.WAITING.getCode());
            row.setRemark("由生产计划 " + plan.getProdPlanNo() + " 下发自动生成");
            return row;
        }
    }

    /**
     * 按款式工序拆出小工序任务：同一工序阶段的款式工序多条时才拆，一条或没有就按整道工序报工。
     */
    private void createSubTasks(PlProdPlan plan, PlTask task, Integer stage, Long userId) {
        // 已有小工序任务就跳过，避免下发/重开时重复生成。
        int exists = subMapper.countByTaskId(task.getId());
        if (exists > 0) {
            return;
        }
        // 新流程以新增弹框保存的计划工序为准：只拆所选订单明细对应、且允许人工修改过的工序。
        List<PlPlanProcess> plannedRows = planProcessMapper.listByPlanStage(plan.getId(), stage);
        if (!plannedRows.isEmpty()) {
            int plannedSeq = 1;
            for (PlPlanProcess planned : plannedRows) {
                PlTaskSub sub = new PlTaskSub();
                sub.setTaskId(task.getId());
                sub.setProdPlanId(plan.getId());
                sub.setStyleProcessId(planned.getStyleProcessId());
                sub.setSubSeq(plannedSeq++);
                sub.setSubName(StringUtils.hasText(planned.getProcessName())
                        ? planned.getProcessName() : "小工序" + plannedSeq);
                sub.setProcessStage(stage);
                sub.setQtyPlan(planned.getQtyPlan() == null ? plan.getProdQty() : planned.getQtyPlan());
                sub.setQtyDone(BigDecimal.ZERO);
                sub.setPrice(planned.getPrice() == null ? BigDecimal.ZERO : planned.getPrice());
                sub.setStatus(BizEnums.TaskSubStatus.WAIT.getCode());
                sub.setRemark("由生产计划工序生成");
                subMapper.insertBusiness(sub, userId);
            }
            return;
        }
        // 兼容历史计划：没有计划工序表记录时，仍按订单款式工序兜底生成。
        List<SysStyleProcess> matched = new ArrayList<>();
        for (SysStyleProcess row : styleProcessMapper.selectByOrderId(plan.getOrderId())) {
            if (matchStage(row.getProcessType(), row.getProcessName(), stage)) {
                matched.add(row);
            }
        }
        if (matched.isEmpty()) {
            // 款式工艺一条都没配（只有一行整道工序的情况），不拆小工序，按整道工序报工。
            return;
        }
        int subSeq = 1;
        for (SysStyleProcess row : matched) {
            PlTaskSub sub = new PlTaskSub();
            sub.setTaskId(task.getId());
            sub.setProdPlanId(plan.getId());
            sub.setStyleProcessId(row.getId());
            sub.setSubSeq(subSeq++);
            sub.setSubName(StringUtils.hasText(row.getProcessName()) ? row.getProcessName() : "小工序" + subSeq);
            sub.setProcessStage(stage);
            sub.setQtyPlan(plan.getProdQty());
            sub.setQtyDone(BigDecimal.ZERO);
            sub.setPrice(row.getPiecePrice() == null ? BigDecimal.ZERO : row.getPiecePrice());
            sub.setStatus(BizEnums.TaskSubStatus.WAIT.getCode());
            sub.setRemark("由款式工序自动生成");
            subMapper.insertBusiness(sub, userId);
        }
    }

    /** 工序归类：优先按工序字典的类别（裁剪1/车缝2/整烫4/包装5/检验6），再按名称兜底（剪线等）。 */
    private boolean matchStage(Integer processType, String processName, Integer stage) {
        if (stage == null) {
            return false;
        }
        int mapped = processType == null ? 0 : switch (processType) {
            case 1 -> 1;
            case 2, 3 -> 2;
            case 4 -> 4;
            case 5 -> 5;
            case 6 -> 6;
            default -> 0;
        };
        if (mapped == stage) {
            return true;
        }
        if (!StringUtils.hasText(processName)) {
            return false;
        }
        String name = processName.replace(" ", "");
        return switch (stage) {
            case 1 -> name.contains("裁剪") || name.contains("裁床");
            case 2 -> name.contains("缝") || name.contains("锁边");
            case 3 -> name.contains("剪线") || name.contains("修线");
            case 4 -> name.contains("烫");
            case 5 -> name.contains("包装");
            case 6 -> name.contains("质检") || name.contains("检验");
            default -> false;
        };
    }

    /** 统一工序阶段优先用于任务过滤。 */
    private boolean matchStage(SysStyleProcess row, Integer stage) {
        if (row == null || stage == null) return false;
        if (row.getProcessStage() != null && row.getProcessStage().equals(stage)) return true;
        return matchStage(row.getProcessType(), row.getProcessName(), stage);
    }

    /**
     * 批量汇总计划进度：计划完成率 = Σ工序已完成件数 / Σ工序计划件数，工序完成率同口径；
     * 有小工序时任务完成量已经按齐套最小值回写，这里直接展示各小工序进度。
     */
    @Override
    public List<PlanProgress> progressBatch(List<Long> prodPlanIds) {
        List<PlanProgress> result = new ArrayList<>();
        if (prodPlanIds == null || prodPlanIds.isEmpty()) {
            return result;
        }
        for (Long planId : prodPlanIds) {
            PlProdPlan plan = findById(planId);
            if (plan == null) {
                continue;
            }
            List<PlTask> tasks = taskMapper.listByPlanId(planId);
            PlanProgress progress = new PlanProgress();
            progress.setProdPlanId(plan.getId());
            progress.setProdPlanNo(plan.getProdPlanNo());
            progress.setPlanStatus(plan.getStatus());
            // 计划工序表：报工与进度以它为准，计划总进度按工序件数汇总。
            List<PlanProgress.ProcessProgress> processes = new ArrayList<>();
            Map<Long, String> processDescCache = new HashMap<>();
            BigDecimal processPlan = BigDecimal.ZERO;
            BigDecimal processDone = BigDecimal.ZERO;
            List<PlPlanProcess> processRows = planProcessMapper.listByPlanId(planId);
            for (PlPlanProcess row : processRows) {
                PlanProgress.ProcessProgress pp = new PlanProgress.ProcessProgress();
                pp.setPlanProcessId(row.getId());
                pp.setSeqNo(row.getSeqNo());
                pp.setProcessStage(row.getProcessStage());
                pp.setProcessName(row.getProcessName());
                pp.setProcessDesc(resolveProcessDesc(row.getProcessDesc(), row.getStyleProcessId(), processDescCache));
                pp.setStatus(row.getStatus());
                pp.setQtyPlan(BusinessValueUtils.zero(row.getQtyPlan()));
                pp.setQtyDone(BusinessValueUtils.zero(row.getQtyDone()));
                pp.setRate(rate(pp.getQtyDone(), pp.getQtyPlan()));
                pp.setPrice(BusinessValueUtils.zero(row.getPrice()));
                processPlan = processPlan.add(pp.getQtyPlan());
                processDone = processDone.add(pp.getQtyDone());
                processes.add(pp);
            }
            progress.setProcesses(processes);

            List<PlanProgress.TaskProgress> taskProgresses = new ArrayList<>();
            BigDecimal planTotal = BigDecimal.ZERO;
            BigDecimal doneTotal = BigDecimal.ZERO;
            int doneCount = 0;
            // 任务层：每个工序任务带自己的小工序列表；小工序的 qty_done 已按"齐套最小值"回写过，
            // 这里只做展示，不再二次推算，避免和报工写入的口径不一致。
            for (PlTask task : tasks) {
                PlanProgress.TaskProgress tp = new PlanProgress.TaskProgress();
                tp.setTaskId(task.getId());
                tp.setProcessStage(task.getProcessStage());
                tp.setStageName(stageName(task.getProcessStage()));
                tp.setStatus(task.getStatus());
                tp.setQtyPlan(BusinessValueUtils.zero(task.getQtyPlan()));
                tp.setQtyDone(BusinessValueUtils.zero(task.getQtyDone()));
                tp.setRate(rate(tp.getQtyDone(), tp.getQtyPlan()));
                List<PlanProgress.SubProgress> subs = new ArrayList<>();
                for (PlTaskSub sub : subMapper.listByTaskId(task.getId())) {
                    PlanProgress.SubProgress sp = new PlanProgress.SubProgress();
                    sp.setSubId(sub.getId());
                    sp.setSubName(sub.getSubName());
                    sp.setSubSeq(sub.getSubSeq());
                    sp.setStatus(sub.getStatus());
                    sp.setQtyPlan(BusinessValueUtils.zero(sub.getQtyPlan()));
                    sp.setQtyDone(BusinessValueUtils.zero(sub.getQtyDone()));
                    sp.setRate(rate(sp.getQtyDone(), sp.getQtyPlan()));
                    sp.setPrice(BusinessValueUtils.zero(sub.getPrice()));
                    subs.add(sp);
                }
                tp.setSubs(subs);
                planTotal = planTotal.add(tp.getQtyPlan());
                doneTotal = doneTotal.add(tp.getQtyDone());
                if (BizEnums.ProdTaskStatus.DONE.matches(task.getStatus())) {
                    doneCount++;
                }
                taskProgresses.add(tp);
            }
            progress.setTasks(taskProgresses);
            // 两套口径二选一：有计划工序表就用工序件数汇总（报工以它为准），没有才回落到任务件数。
            if (!processes.isEmpty()) {
                planTotal = processPlan;
                doneTotal = processDone;
            }
            progress.setQtyPlan(planTotal);
            progress.setQtyDone(doneTotal);
            progress.setRate(rate(doneTotal, planTotal));
            progress.setTaskCount(tasks.size());
            progress.setTaskDone(doneCount);
            result.add(progress);
        }
        return result;
    }

    /** 工序说明兜底：计划工序快照为空时按款式工序取，确保小程序查看工序能看到维护好的说明。 */
    private String resolveProcessDesc(String desc, Long styleProcessId, Map<Long, String> cache) {
        if (StringUtils.hasText(desc)) return desc.trim();
        if (styleProcessId == null) return "";
        if (cache != null && cache.containsKey(styleProcessId)) return cache.get(styleProcessId);
        SysStyleProcess styleProcess = styleProcessMapper.selectById(styleProcessId);
        String value = styleProcess != null && StringUtils.hasText(styleProcess.getProcessDesc())
                ? styleProcess.getProcessDesc().trim() : "";
        if (cache != null) cache.put(styleProcessId, value);
        return value;
    }

    /** 完成率，0~100，保留两位。 */
    private BigDecimal rate(BigDecimal done, BigDecimal plan) {
        if (plan == null || plan.signum() <= 0) {
            return BigDecimal.ZERO;
        }
        BigDecimal value = done.multiply(BigDecimal.valueOf(100))
                .divide(plan, 2, RoundingMode.HALF_UP);
        return value.min(BigDecimal.valueOf(100));
    }

    /** 工序阶段名称。 */
    private String stageName(Integer stage) {
        if (stage == null) {
            return "";
        }
        return switch (stage) {
            case 1 -> "裁剪";
            case 2 -> "缝制";
            case 3 -> "剪线";
            case 4 -> "整烫";
            case 5 -> "包装";
            case 6 -> "质检";
            default -> "工序" + stage;
        };
    }

    /** 新增或下发计划后，将订单从样衣已完成推进到待生产。 */
    private void markOrderWaitProducing(Long prodPlanId, Long orderId, Long userId, String remark) {
        OdOrder order = orderMapper.selectActiveById(orderId);
        if (order == null) {
            throw new BusinessValidationException("订单不存在");
        }
        if (BizEnums.OrderStatus.WAIT_PRODUCING.matches(order.getStatus())
                || BizEnums.OrderStatus.PRODUCING.matches(order.getStatus())) {
            return;
        }
        if (!BizEnums.OrderStatus.SAMPLE_COMPLETED.matches(order.getStatus())) {
            throw new BusinessValidationException("订单状态已变更，请刷新页面");
        }
        int changed = orderMapper.updateStatusIfCurrent(orderId,
                BizEnums.OrderStatus.SAMPLE_COMPLETED.getCode(), BizEnums.OrderStatus.WAIT_PRODUCING.getCode());
        if (changed != 1) {
            throw new BusinessValidationException("订单状态已变更，请刷新页面");
        }
        orderMapper.insertStatusLog(orderId, order.getDeptId(), order.getStatus(),
                BizEnums.OrderStatus.WAIT_PRODUCING.getCode(), userId, remark);
        log.info("[PL_PROD_PLAN][ORDER_WAIT_PRODUCING] planId={} orderId={} from={} to={}",
                prodPlanId, orderId, order.getStatus(), BizEnums.OrderStatus.WAIT_PRODUCING.getCode());
    }

    /** 领料行的材料展示名：优先材料名称，其次材料编码，最后按 ID 兜底。 */
    private String materialLabel(PlMaterialReq row) {
        if (StringUtils.hasText(row.getMaterialName())) {
            return row.getMaterialName();
        }
        if (StringUtils.hasText(row.getMaterialCode())) {
            return row.getMaterialCode();
        }
        return "材料#" + row.getMaterialId();
    }

    /** 空值安全的 BigDecimal 归一化。 */
    private BigDecimal zero(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    /** 获取当前登录用户 ID。 */
    private Long currentUserId() {
        LoginUserContext.LoginUser user = LoginUserContext.get();
        return user == null ? null : user.id();
    }
}
