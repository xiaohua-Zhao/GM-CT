package com.chengtai.fashionmgmt.module.pl.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chengtai.fashionmgmt.common.AbstractBaseService;
import com.chengtai.fashionmgmt.common.BusinessLogJson;
import com.chengtai.fashionmgmt.common.BusinessValidationException;
import com.chengtai.fashionmgmt.common.BusinessValueUtils;
import com.chengtai.fashionmgmt.module.auth.context.LoginUserContext;
import com.chengtai.fashionmgmt.module.ct.entity.CtDept;
import com.chengtai.fashionmgmt.module.ct.mapper.CtDeptMapper;
import com.chengtai.fashionmgmt.module.od.entity.OdOrder;
import com.chengtai.fashionmgmt.module.od.mapper.OdOrderMapper;
import com.chengtai.fashionmgmt.module.od.service.OdOrderFlowService;
import com.chengtai.fashionmgmt.module.pl.entity.PlMaterialReq;
import com.chengtai.fashionmgmt.module.pl.entity.PlPlanProcess;
import com.chengtai.fashionmgmt.module.pl.entity.PlProdPlan;
import com.chengtai.fashionmgmt.module.pl.entity.PlTask;
import com.chengtai.fashionmgmt.module.pl.entity.PlTaskSub;
import com.chengtai.fashionmgmt.module.pl.dto.PlanProgress;
import com.chengtai.fashionmgmt.module.pl.mapper.PlMaterialReqMapper;
import com.chengtai.fashionmgmt.module.pl.mapper.PlPlanProcessMapper;
import com.chengtai.fashionmgmt.module.pl.mapper.PlProdPlanMapper;
import com.chengtai.fashionmgmt.module.pl.mapper.PlTaskMapper;
import com.chengtai.fashionmgmt.module.pl.mapper.PlTaskSubMapper;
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

    /** 计划状态：初始（新建未下发）。 */
    private static final int PLAN_STATUS_INITIAL = 1;
    /** 计划状态：待生产（已下发）。 */
    private static final int PLAN_STATUS_WAIT_PRODUCE = 2;
    /** 计划状态：已完工。 */
    private static final int PLAN_STATUS_FINISHED = 4;
    /** 计划状态：已取消。 */
    private static final int PLAN_STATUS_CANCELED = 6;
    /** 计划状态：已驳回（工序组长在工序页发起）。 */
    private static final int PLAN_STATUS_REJECTED = 7;
    /** 订单状态：生产中。 */
    private static final int ORDER_STATUS_PRODUCING = 3;

    /** 出入库流水方向：出库。 */
    private static final int FLOW_DIRECTION_OUT = 2;
    /** 出入库流水业务类型：采购/领料。 */
    private static final int FLOW_BIZ_TYPE_PICK = 1;
    /** 出入库流水来源类型：领料单。 */
    private static final int FLOW_SOURCE_TYPE_REQUISITION = 4;
    /** 库存物品类型：材料。 */
    private static final int STOCK_ITEM_TYPE_MATERIAL = 1;
    /** 出入库流水记账状态：待确认（出库单已生成，尚未扣库存）。 */
    private static final int FLOW_STATUS_WAIT = 0;
    /** 出入库流水记账状态：已记账。 */
    private static final int FLOW_STATUS_POSTED = 1;

    private final PlProdPlanMapper mapper;
    private final PlTaskMapper taskMapper;
    private final PlTaskSubMapper subMapper;
    private final PlPlanProcessMapper planProcessMapper;
    private final PlMaterialReqMapper materialReqMapper;
    private final StFlowMapper flowMapper;
    private final SysStyleProcessMapper styleProcessMapper;
    private final CodeGeneratorService codeGeneratorService;
    private final BusinessLogJson logJson;
    private final OdOrderFlowService orderFlowService;
    private final OdOrderMapper orderMapper;
    private final CtDeptMapper deptMapper;

    /**
     * 分页查询可创建生产计划的订单。
     * <p>
     * 业务筛选条件已全部下沉到 {@code PlProdPlanMapper.xml} 的 pageEligibleOrders：
     * 未删除、可做性评审通过、样衣已放行、待生产、未关闭，且尚未创建有效生产计划。
     */
    @Override
    public IPage<OdOrder> pageEligibleOrders(long current, long size, String keyword, Long unitId,
                                             String orderDateStart, String orderDateEnd,
                                             String deliveryDateStart, String deliveryDateEnd) {
        String normalizedKeyword = StringUtils.hasText(keyword) ? keyword.trim() : null;
        Page<OdOrder> page = new Page<>(current, size);
        return mapper.pageEligibleOrders(page, normalizedKeyword, unitId,
                orderDateStart, orderDateEnd, deliveryDateStart, deliveryDateEnd);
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
        // 生产计划单号一律后台生成，忽略客户端传入值。
        request.setProdPlanNo(codeGeneratorService.generate("PROD_PLAN").getPreviewCode());
        validate(request, true);
        if (mapper.countByPlanNo(request.getProdPlanNo(), null) > 0) {
            throw new BusinessValidationException("生产计划单号已存在：" + request.getProdPlanNo());
        }
        // 一个计划只走一道工序，同一订单同一工序不允许重复建档。
        if (mapper.countByOrderProcess(request.getOrderId(), request.getProdProcess(), null) > 0) {
            throw new BusinessValidationException("该订单的" + stageName(request.getProdProcess()) + "工序已存在生产计划");
        }
        int affected = mapper.insertBusiness(request, currentUserId());
        log.info("[PL_PROD_PLAN][CREATE][OUT] class={} method={} affected={} id={} planNo={}",
                "PlProdPlanServiceImpl", "create", affected, request.getId(), request.getProdPlanNo());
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
        if (!Integer.valueOf(PLAN_STATUS_INITIAL).equals(existing.getStatus())) {
            throw new BusinessValidationException("已下发的生产计划不允许修改数量和日期");
        }
        String originalPlanNo = existing.getProdPlanNo();
        Long originalOrderId = existing.getOrderId();
        BusinessValueUtils.copyNonNullProperties(request, existing);
        existing.setProdPlanNo(originalPlanNo);
        existing.setOrderId(originalOrderId);
        // 下达信息与状态只能由下发动作维护，编辑时不允许覆盖。
        existing.setReleaseBy(null);
        existing.setReleaseTime(null);
        existing.setStatus(PLAN_STATUS_INITIAL);
        normalize(existing);
        validate(existing, false);
        int affected = mapper.updateBusiness(existing);
        log.info("[PL_PROD_PLAN][UPDATE][OUT] class={} method={} affected={} id={} planNo={}",
                "PlProdPlanServiceImpl", "update", affected, existing.getId(), existing.getProdPlanNo());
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
        return planProcessMapper.selectList(new QueryWrapper<PlPlanProcess>()
                .eq("prod_plan_id", prodPlanId).eq("is_del", 0)
                .orderByAsc("seq_no", "plan_process_id"));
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
        // 只有没有报工进度的行会被物理删除，有进度的行上一步已拦截。
        planProcessMapper.deleteWithoutProgress(prodPlanId);
        Long userId = currentUserId();
        List<PlPlanProcess> saved = new ArrayList<>();
        int seq = 1;
        for (PlPlanProcess row : rows) {
            PlPlanProcess entity = new PlPlanProcess();
            entity.setProdPlanId(prodPlanId);
            entity.setOrderId(plan.getOrderId());
            entity.setProcessStage(plan.getProdProcess());
            entity.setSeqNo(seq++);
            entity.setProcessId(row.getProcessId());
            entity.setStyleProcessId(row.getStyleProcessId());
            entity.setProcessName(row.getProcessName().trim());
            entity.setQtyPlan(row.getQtyPlan());
            entity.setQtyDone(BigDecimal.ZERO);
            entity.setPrice(row.getPrice() == null ? BigDecimal.ZERO : row.getPrice());
            entity.setStatus(1);
            entity.setRemark("生产计划手工维护");
            planProcessMapper.insertBusiness(entity, userId);
            saved.add(entity);
        }
        return saved;
    }

    /**
     * 下发生产：生成"待确认"出库流水 → 领料单置待出库 → 生成五道工序任务 → 计划置待生产。
     * <p>
     * 下发阶段<b>不校验库存、不扣库存</b>，库存不足不再卡住排产；
     * 库存校验与扣减推迟到出入库流水页面"确认出库"时整单执行（不足则整单拒绝）。
     */
    @Override
    @Transactional
    public PlProdPlan release(Long prodPlanId) {
        PlProdPlan plan = findById(prodPlanId);
        if (plan == null) {
            throw new BusinessValidationException("生产计划不存在");
        }
        if (!Integer.valueOf(PLAN_STATUS_INITIAL).equals(plan.getStatus())) {
            throw new BusinessValidationException("该计划已下发，不可重复下发");
        }
        // 1. 必须存在未作废的领料单（已取消审核环节），按 req_no 聚合成多张单。
        List<PlMaterialReq> reqRows = materialReqMapper.listByPlan(prodPlanId);
        reqRows.removeIf(row -> Integer.valueOf(PlMaterialReq.STATUS_VOID).equals(row.getStatus()));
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
            int seqNo = 1;
            for (PlMaterialReq row : group.getValue()) {
                BigDecimal qty = zero(row.getQtyReq());
                BigDecimal price = zero(row.getPrice());
                BigDecimal amount = qty.multiply(price).setScale(2, RoundingMode.HALF_UP);
                // 4.1 写入出库流水（方向出库、业务类型领料、来源领料单），记账状态=待确认。
                StFlow flow = new StFlow();
                flow.setDeptId(plan.getDeptId());
                flow.setFlowNo(outboundNo);
                flow.setSeqNo(seqNo++);
                flow.setDirection(FLOW_DIRECTION_OUT);
                flow.setBizType(FLOW_BIZ_TYPE_PICK);
                flow.setWarehouseId(row.getWarehouseId());
                flow.setItemType(STOCK_ITEM_TYPE_MATERIAL);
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
                flow.setSourceType(FLOW_SOURCE_TYPE_REQUISITION);
                flow.setSourceNo(reqNo);
                flow.setFlowDate(today);
                flow.setOperatorId(userId);
                flow.setStatus(FLOW_STATUS_WAIT);
                flow.setRemark("生产计划 " + plan.getProdPlanNo() + " 领料单 " + reqNo + " 出库待确认");
                flowMapper.insert(flow);
            }
            // 4.2 领料单整体回写出库单号并置为待出库，库存等确认出库时才扣。
            materialReqMapper.markWaitOut(prodPlanId, reqNo, outboundNo);
        }

        // 5. 只生成"计划所选工序"的一条任务（一个计划只走一道工序），供对应工序流程页展示。
        if (plan.getProdProcess() == null) {
            throw new BusinessValidationException("生产计划未指定生产工序，无法下发");
        }
        if (taskMapper.countByPlanId(prodPlanId) == 0) {
            createProcessTasks(plan, List.of(plan.getProdProcess()), userId);
        }

        // 6. 更新计划：下达人、下达时间、状态置为待生产。
        plan.setStatus(PLAN_STATUS_WAIT_PRODUCE);
        plan.setReleaseBy(userId);
        plan.setReleaseTime(now);
        mapper.updateBusiness(plan);

        // 7. 订单随之下发进入生产中。
        markOrderProducing(plan, userId);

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
        if (status != null && (status == PLAN_STATUS_FINISHED || status == PLAN_STATUS_CANCELED)) {
            throw new BusinessValidationException("已完工或已取消的生产计划不能驳回");
        }
        if (status != null && status == PLAN_STATUS_REJECTED) {
            throw new BusinessValidationException("该计划已是驳回状态，如需继续请先撤销驳回");
        }
        Integer stage = processStage != null ? processStage : plan.getProdProcess();
        if (stage == null || stage < 1 || stage > 6) {
            throw new BusinessValidationException("驳回工序不合法");
        }
        // 已有报工进度的工序不允许驳回：驳回会把工序行/任务覆盖成驳回态，已报工和已领料的数据就对不上，
        // 这类情况应走计划取消或重排，而不是"驳回"。
        BigDecimal done = BigDecimal.ZERO;
        for (PlPlanProcess row : planProcessMapper.selectList(new QueryWrapper<PlPlanProcess>()
                .eq("prod_plan_id", prodPlanId).eq("process_stage", stage).eq("is_del", 0))) {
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

        plan.setStatus(PLAN_STATUS_REJECTED);
        plan.setRejectStage(stage);
        plan.setRejectReason(text);
        plan.setRejectBy(userId);
        plan.setRejectAt(now);
        log.info("[PL_PROD_PLAN][REJECT] planId={} planNo={} stage={} by={} reason={}",
                prodPlanId, plan.getProdPlanNo(), stage, userId, text);
        return plan;
    }

    /**
     * 撤销驳回：把计划拉回可生产状态，并按实际进度还原该计划的工序行与工序任务。
     * <p>
     * 已下达过的计划回"待生产 2"，从未下达过的回"待下发 1"；
     * 驳回时覆盖掉的状态按 qty_done / qty_plan 重新算回 1/2/3 与 1/4/5，不再丢失进度。
     */
    @Override
    @Transactional
    public PlProdPlan reopen(Long prodPlanId) {
        PlProdPlan plan = findById(prodPlanId);
        if (plan == null) {
            throw new BusinessValidationException("生产计划不存在");
        }
        if (!Integer.valueOf(PLAN_STATUS_REJECTED).equals(plan.getStatus())) {
            throw new BusinessValidationException("只有已驳回的生产计划可以撤销驳回");
        }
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
    private Long resolveStageDept(Integer stage, Long fallbackDeptId) {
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
        CtDept dept = deptMapper.selectOne(new QueryWrapper<CtDept>()
                .eq("dept_code", code).eq("is_del", 0).last("LIMIT 1"));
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
        QueryWrapper<PlProdPlan> query = new QueryWrapper<>();
        query.eq("is_del", 0);
        if (StringUtils.hasText(keyword)) {
            query.like(keywordColumn, keyword.trim());
        }
        if (prodProcess != null) {
            query.eq("prod_process", prodProcess);
        }
        query.orderByDesc("created_at");
        return page(new Page<>(current, size), query);
    }

    /** 按主键查询未删除的生产计划。 */
    @Override
    public PlProdPlan findById(Long id) {
        if (id == null) {
            return null;
        }
        return mapper.selectOne(new QueryWrapper<PlProdPlan>().eq("prod_plan_id", id).eq("is_del", 0));
    }

    /**
     * 逻辑删除生产计划；仅初始状态可取消，已出库发料的需先退料。
     */
    @Override
    @Transactional
    public boolean delete(Long id) {
        log.info("[PL_PROD_PLAN][DELETE][IN] class={} method={} id={}", "PlProdPlanServiceImpl", "delete", id);
        PlProdPlan existing = findById(id);
        if (existing == null) {
            return false;
        }
        if (!Integer.valueOf(PLAN_STATUS_INITIAL).equals(existing.getStatus())) {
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
        if (entity.getStatus() == null) entity.setStatus(PLAN_STATUS_INITIAL);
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
        if (creating) {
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
    }

    /**
     * 为生产计划生成指定工序的工序任务，供对应工序页面展示。
     *
     * @param plan   已下发的生产计划
     * @param stages 工序阶段集合
     * @param userId 当前登录用户 ID，用作任务创建人
     */
    private void createProcessTasks(PlProdPlan plan, List<Integer> stages, Long userId) {
        for (Integer stage : stages) {
            PlTask task = new PlTask();
            task.setProdPlanId(plan.getId());
            task.setTaskNo(codeGeneratorService.generate("PROD_TASK").getPreviewCode());
            task.setSeqNo(1);
            task.setProcessStage(stage);
            // 执行组按工序落到具体车间组（裁剪整烫/缝制车缝/剪线包装/质检），拿不到才回落到计划部门。
            task.setDeptId(resolveStageDept(stage, plan.getDeptId()));
            task.setStatus(PLAN_STATUS_INITIAL);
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
        int exists = Math.toIntExact(planProcessMapper.selectCount(new QueryWrapper<PlPlanProcess>()
                .eq("prod_plan_id", plan.getId()).eq("is_del", 0)));
        if (exists > 0) {
            return;
        }
        List<SysStyleProcess> matched = new ArrayList<>();
        for (SysStyleProcess row : styleProcessMapper.selectByOrderId(plan.getOrderId())) {
            if (matchStage(row.getProcessType(), row.getProcessName(), stage)) {
                matched.add(row);
            }
        }
        if (matched.isEmpty()) {
            PlPlanProcess row = new PlanProcessRow(plan, stage, 1, null, null,
                    stageName(stage), BigDecimal.ZERO).build();
            planProcessMapper.insertBusiness(row, userId);
            return;
        }
        int seq = 1;
        for (SysStyleProcess styleProcess : matched) {
            BigDecimal price = styleProcess.getPiecePrice() == null ? BigDecimal.ZERO : styleProcess.getPiecePrice();
            BigDecimal difficulty = styleProcess.getDifficultyRate() == null ? BigDecimal.ONE : styleProcess.getDifficultyRate();
            price = price.multiply(difficulty).setScale(4, RoundingMode.HALF_UP);
            PlPlanProcess row = new PlanProcessRow(plan, stage, seq++,
                    styleProcess.getProcessId(), styleProcess.getId(),
                    StringUtils.hasText(styleProcess.getProcessName())
                            ? styleProcess.getProcessName() : stageName(stage),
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
        private final BigDecimal price;

        private PlanProcessRow(PlProdPlan plan, Integer stage, Integer seqNo, Long processId,
                               Long styleProcessId, String name, BigDecimal price) {
            this.plan = plan;
            this.stage = stage;
            this.seqNo = seqNo;
            this.processId = processId;
            this.styleProcessId = styleProcessId;
            this.name = name;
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
            row.setQtyPlan(plan.getProdQty() == null ? BigDecimal.ZERO : plan.getProdQty());
            row.setQtyDone(BigDecimal.ZERO);
            row.setPrice(price);
            row.setStatus(1);
            row.setRemark("由生产计划 " + plan.getProdPlanNo() + " 下发自动生成");
            return row;
        }
    }

    /**
     * 按款式工序拆出小工序任务：同一工序阶段的款式工序多条时才拆，一条或没有就按整道工序报工。
     */
    private void createSubTasks(PlProdPlan plan, PlTask task, Integer stage, Long userId) {
        int exists = Math.toIntExact(subMapper.selectCount(new QueryWrapper<PlTaskSub>()
                .eq("task_id", task.getId()).eq("is_del", 0)));
        if (exists > 0) {
            return;
        }
        List<SysStyleProcess> matched = new ArrayList<>();
        for (SysStyleProcess row : styleProcessMapper.selectByOrderId(plan.getOrderId())) {
            if (matchStage(row.getProcessType(), row.getProcessName(), stage)) {
                matched.add(row);
            }
        }
        if (matched.isEmpty()) {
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
            sub.setStatus(1);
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
            List<PlTask> tasks = taskMapper.selectList(new QueryWrapper<PlTask>()
                    .eq("prod_plan_id", planId).eq("is_del", 0)
                    .orderByAsc("process_stage", "seq_no"));
            PlanProgress progress = new PlanProgress();
            progress.setProdPlanId(plan.getId());
            progress.setProdPlanNo(plan.getProdPlanNo());
            progress.setPlanStatus(plan.getStatus());
            // 计划工序表：报工与进度以它为准，计划总进度按工序件数汇总。
            List<PlanProgress.ProcessProgress> processes = new ArrayList<>();
            BigDecimal processPlan = BigDecimal.ZERO;
            BigDecimal processDone = BigDecimal.ZERO;
            List<PlPlanProcess> processRows = planProcessMapper.selectList(new QueryWrapper<PlPlanProcess>()
                    .eq("prod_plan_id", planId).eq("is_del", 0).orderByAsc("seq_no", "plan_process_id"));
            for (PlPlanProcess row : processRows) {
                PlanProgress.ProcessProgress pp = new PlanProgress.ProcessProgress();
                pp.setPlanProcessId(row.getId());
                pp.setSeqNo(row.getSeqNo());
                pp.setProcessStage(row.getProcessStage());
                pp.setProcessName(row.getProcessName());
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
                for (PlTaskSub sub : subMapper.selectList(new QueryWrapper<PlTaskSub>()
                        .eq("task_id", task.getId()).eq("is_del", 0).orderByAsc("sub_seq", "sub_id"))) {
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
                if (Integer.valueOf(5).equals(task.getStatus())) {
                    doneCount++;
                }
                taskProgresses.add(tp);
            }
            progress.setTasks(taskProgresses);
            // 有计划工序表时以工序件数汇总，否则回落到工序任务件数。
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

    /** 生产计划下发后，将关联订单推进为生产中并写入状态日志。 */
    private void markOrderProducing(PlProdPlan plan, Long userId) {
        OdOrder order = orderMapper.selectActiveById(plan.getOrderId());
        if (order == null) {
            return;
        }
        if (Objects.equals(order.getStatus(), ORDER_STATUS_PRODUCING)) {
            return;
        }
        orderMapper.updateStatus(order.getId(), ORDER_STATUS_PRODUCING);
        orderMapper.insertStatusLog(order.getId(), order.getDeptId(), order.getStatus(),
                ORDER_STATUS_PRODUCING, userId, "生产计划已下发：" + plan.getProdPlanNo());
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
