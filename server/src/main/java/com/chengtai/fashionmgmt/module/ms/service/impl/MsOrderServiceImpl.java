package com.chengtai.fashionmgmt.module.ms.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chengtai.fashionmgmt.common.AbstractBaseService;
import com.chengtai.fashionmgmt.common.BusinessLogJson;
import com.chengtai.fashionmgmt.common.BusinessValidationException;
import com.chengtai.fashionmgmt.common.BusinessValueUtils;
import com.chengtai.fashionmgmt.common.ColumnNames;
import com.chengtai.fashionmgmt.common.ForbiddenException;
import com.chengtai.fashionmgmt.common.enums.BizEnums;
import com.chengtai.fashionmgmt.module.auth.context.LoginUserContext;
import com.chengtai.fashionmgmt.module.auth.security.AuthorizationService;
import com.chengtai.fashionmgmt.module.ct.entity.CtStaff;
import com.chengtai.fashionmgmt.module.ct.mapper.CtStaffMapper;
import com.chengtai.fashionmgmt.module.ct.service.CompanyService;
import com.chengtai.fashionmgmt.module.fin.entity.FinFlow;
import com.chengtai.fashionmgmt.module.fin.entity.FinReimburse;
import com.chengtai.fashionmgmt.module.fin.entity.FinReimburseRelation;
import com.chengtai.fashionmgmt.module.fin.mapper.FinFlowMapper;
import com.chengtai.fashionmgmt.module.fin.mapper.FinReimburseMapper;
import com.chengtai.fashionmgmt.module.fin.mapper.FinReimburseRelationMapper;
import com.chengtai.fashionmgmt.module.ms.dto.MatterRelationOption;
import com.chengtai.fashionmgmt.module.ms.dto.MatterRelationRequest;
import com.chengtai.fashionmgmt.module.ms.entity.MsOrder;
import com.chengtai.fashionmgmt.module.ms.entity.MsOrderFinRelation;
import com.chengtai.fashionmgmt.module.ms.entity.MsOrderViewer;
import com.chengtai.fashionmgmt.module.ms.mapper.MsOrderFinRelationMapper;
import com.chengtai.fashionmgmt.module.ms.mapper.MsOrderItemMapper;
import com.chengtai.fashionmgmt.module.ms.mapper.MsOrderMapper;
import com.chengtai.fashionmgmt.module.ms.mapper.MsOrderViewerMapper;
import com.chengtai.fashionmgmt.module.ms.service.MsOrderService;
import com.chengtai.fashionmgmt.module.sys.service.CodeGeneratorService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/** 其他事项业务服务：事项台账、年度固定消费、风险事项、可见人员与财务单据关联。 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MsOrderServiceImpl extends AbstractBaseService<MsOrderMapper, MsOrder> implements MsOrderService {
    private static final int RELATED_TYPE_MATTER = 3;

    private final MsOrderMapper mapper;
    private final MsOrderItemMapper itemMapper;
    private final MsOrderViewerMapper viewerMapper;
    private final MsOrderFinRelationMapper finRelationMapper;
    private final FinReimburseMapper reimburseMapper;
    private final FinReimburseRelationMapper reimburseRelationMapper;
    private final FinFlowMapper finFlowMapper;
    private final CtStaffMapper staffMapper;
    private final AuthorizationService authorizationService;
    private final CodeGeneratorService codeGeneratorService;
    private final CompanyService companyService;
    private final BusinessLogJson logJson;

    /** 新增其他事项：自动生成单号、补齐默认值、同步可见人员并校验业务规则。 */
    @Override
    @Transactional
    public boolean create(MsOrder request) {
        log.info("[MS_ORDER][CREATE][IN] class={} method={} request={}", "MsOrderServiceImpl", "create", logJson.toJson(request));
        request.setId(null);
        normalize(request);
        request.setMiscNo(codeGeneratorService.generate("MISC").getPreviewCode());
        validate(request, true);
        if (mapper.countByMiscNo(request.getMiscNo(), null) > 0) {
            throw new BusinessValidationException("事项单号已存在：" + request.getMiscNo());
        }
        request.setCompanyId(companyService.resolveCreateCompanyId(request.getCompanyId()));
        int affected = mapper.insertBusiness(request, currentUserId());
        syncViewers(request.getId(), request.getViewerIds());
        log.info("[MS_ORDER][CREATE][OUT] class={} method={} affected={} id={} miscNo={}",
                "MsOrderServiceImpl", "create", affected, request.getId(), request.getMiscNo());
        return affected == 1;
    }

    /** 修改其他事项：保护单号与所属公司，保存可见人员并重新校验。 */
    @Override
    @Transactional
    public boolean update(MsOrder request) {
        log.info("[MS_ORDER][UPDATE][IN] class={} method={} id={} request={}",
                "MsOrderServiceImpl", "update", request.getId(), logJson.toJson(request));
        MsOrder existing = findById(request.getId());
        if (existing == null) {
            throw new BusinessValidationException("其他事项不存在或无权操作");
        }
        List<Long> requestedViewerIds = request.getViewerIds();
        String originalMiscNo = existing.getMiscNo();
        Long originalCompanyId = existing.getCompanyId();
        BusinessValueUtils.copyNonNullProperties(request, existing);
        existing.setMiscNo(originalMiscNo);
        existing.setCompanyId(originalCompanyId);
        if (requestedViewerIds != null) {
            existing.setViewerIds(requestedViewerIds);
        }
        normalize(existing);
        validate(existing, false);
        int affected = mapper.updateBusiness(existing);
        syncViewers(existing.getId(), existing.getViewerIds());
        log.info("[MS_ORDER][UPDATE][OUT] class={} method={} affected={} id={} miscNo={}",
                "MsOrderServiceImpl", "update", affected, existing.getId(), existing.getMiscNo());
        return affected == 1;
    }

    /** 按当前分页和关键字查询未删除的其他事项。 */
    @Override
    public IPage<MsOrder> page(long current, long size, String keyword, String keywordColumn) {
        return pageMatters(current, size, keyword, Collections.emptyMap());
    }

    /** 按事项类型、是否固定消费、风险等级、状态分页查询，并按可见人员过滤。 */
    @Override
    public IPage<MsOrder> pageMatters(long current, long size, String keyword, Map<String, Object> filters) {
        Map<String, Object> safeFilters = filters == null ? Collections.emptyMap() : filters;
        Long userId = currentUserId();
        boolean admin = isAdmin(userId);
        String normalizedKeyword = StringUtils.hasText(keyword) ? keyword.trim() : null;
        Page<MsOrder> page = new Page<>(current, size);
        IPage<MsOrder> result = mapper.pageOrders(page,
                normalizedKeyword,
                "misc_no",
                parseInt(safeFilters.get("matterType")),
                parseInt(safeFilters.get("fixedExpense")),
                parseInt(safeFilters.get("riskLevel")),
                parseInt(safeFilters.get("status")),
                parseInt(safeFilters.get("rectifyStatus")),
                parseLong(safeFilters.get("rectifyDeptId")),
                userId,
                admin);
        fillDerivedFields(result.getRecords());
        return result;
    }

    /** 按主键查询未删除的其他事项；非可见人员返回空。 */
    @Override
    public MsOrder findById(Long id) {
        if (id == null) return null;
        MsOrder order = mapper.findByIdForBusiness(id);
        if (order == null) return null;
        fillDerivedFields(Collections.singletonList(order));
        if (!isVisibleToCurrent(order)) return null;
        return order;
    }

    /** 逻辑删除其他事项及其明细、可见人员和关联关系。 */
    @Override
    @Transactional
    public boolean delete(Long id) {
        log.info("[MS_ORDER][DELETE][IN] class={} method={} id={}", "MsOrderServiceImpl", "delete", id);
        if (findById(id) == null) return false;
        itemMapper.logicalDeleteByMsOrderId(id);
        viewerMapper.delete(new QueryWrapper<MsOrderViewer>().eq("ms_order_id", id));
        finRelationMapper.delete(new QueryWrapper<MsOrderFinRelation>().eq("ms_order_id", id));
        reimburseRelationMapper.delete(new QueryWrapper<FinReimburseRelation>()
                .eq("related_type", RELATED_TYPE_MATTER).eq("related_id", id));
        boolean success = mapper.logicalDelete(id) == 1;
        log.info("[MS_ORDER][DELETE][OUT] class={} method={} id={} success={}", "MsOrderServiceImpl", "delete", id, success);
        return success;
    }

    /** 查询可关联的报账单、应收单、应付单候选（财务科按单号/往来对象/说明搜索）。 */
    @Override
    public List<MatterRelationOption> relationOptions(Integer targetType, String keyword) {
        int type = targetType == null ? 1 : targetType;
        if (type < 1 || type > 3) throw new BusinessValidationException("不支持的关联单据类型");
        String kw = StringUtils.hasText(keyword) ? keyword.trim() : null;
        List<MatterRelationOption> result = new ArrayList<>();
        if (type == 1) {
            QueryWrapper<FinReimburse> wrapper = new QueryWrapper<>();
            wrapper.eq("is_del", 0).orderByDesc("created_at").last("LIMIT 100");
            if (kw != null) {
                wrapper.and(w -> w.like("reimburse_no", kw).or().like("item", kw)
                        .or().like("reason", kw).or().like("applicant_name", kw));
            }
            for (FinReimburse r : reimburseMapper.selectList(wrapper)) {
                MatterRelationOption option = new MatterRelationOption();
                option.setTargetType(1);
                option.setTargetId(r.getId());
                option.setTargetNo(r.getReimburseNo());
                option.setTargetName(StringUtils.hasText(r.getItem()) ? r.getItem() : r.getReason());
                option.setAmount(r.getAmount());
                option.setExtra("报账单 · 报账人：" + valueOrDash(r.getApplicantName()) + " · 金额：" + moneyText(r.getAmount()));
                result.add(option);
            }
        } else {
            QueryWrapper<FinFlow> wrapper = new QueryWrapper<>();
            wrapper.eq("is_del", 0).eq("flow_type", type == 2 ? 1 : 2).ne("status", 3)
                    .orderByDesc("biz_date").orderByDesc("created_at").last("LIMIT 100");
            if (kw != null) {
                wrapper.and(w -> w.like("flow_no", kw).or().like("partner_name", kw)
                        .or().like("description", kw).or().like("source_no", kw));
            }
            for (FinFlow flow : finFlowMapper.selectList(wrapper)) {
                MatterRelationOption option = new MatterRelationOption();
                option.setTargetType(type);
                option.setTargetId(flow.getId());
                option.setTargetNo(flow.getFlowNo());
                option.setTargetName(StringUtils.hasText(flow.getDescription()) ? flow.getDescription()
                        : (StringUtils.hasText(flow.getPartnerName()) ? flow.getPartnerName() : (type == 2 ? "应收单" : "应付单")));
                option.setAmount(flow.getAmount());
                option.setExtra((type == 2 ? "应收单" : "应付单") + " · 往来：" + valueOrDash(flow.getPartnerName())
                        + " · 日期：" + valueOrDash(flow.getBizDate()) + " · 金额：" + moneyText(flow.getAmount()));
                result.add(option);
            }
        }
        return result;
    }

    /** 查询某事项已关联的报账单、应收单、应付单。报账单同时兼容报账管理手工关联的数据。 */
    @Override
    public List<MatterRelationOption> listRelations(Long matterId) {
        MsOrder matter = requireVisibleMatter(matterId);
        Map<String, MatterRelationOption> merged = new LinkedHashMap<>();
        // 报账单关联：来自 t_fin_reimburse_relation，报账管理手工关联后在这里同样可见。
        List<FinReimburseRelation> reimburseRelations = reimburseRelationMapper.selectList(
                new QueryWrapper<FinReimburseRelation>().eq("related_type", RELATED_TYPE_MATTER).eq("related_id", matterId));
        if (!reimburseRelations.isEmpty()) {
            Set<Long> reimburseIds = reimburseRelations.stream().map(FinReimburseRelation::getReimburseId)
                    .filter(Objects::nonNull).collect(Collectors.toSet());
            Map<Long, FinReimburse> reimburseMap = reimburseIds.isEmpty() ? Collections.emptyMap()
                    : reimburseMapper.selectBatchIds(reimburseIds).stream()
                    .collect(Collectors.toMap(FinReimburse::getId, r -> r, (a, b) -> a));
            for (FinReimburseRelation rel : reimburseRelations) {
                FinReimburse r = reimburseMap.get(rel.getReimburseId());
                if (r == null) continue;
                MatterRelationOption option = new MatterRelationOption();
                option.setTargetType(1);
                option.setTargetId(r.getId());
                option.setTargetNo(r.getReimburseNo());
                option.setTargetName(StringUtils.hasText(r.getItem()) ? r.getItem() : r.getReason());
                option.setAmount(r.getAmount());
                option.setExtra("报账单 · 报账人：" + valueOrDash(r.getApplicantName()) + " · 金额：" + moneyText(r.getAmount()));
                merged.put("1:" + r.getId(), option);
            }
        }
        // 应收应付关联：来自 t_ms_order_fin_relation。
        List<MsOrderFinRelation> finRelations = finRelationMapper.selectList(
                new QueryWrapper<MsOrderFinRelation>().eq("ms_order_id", matterId));
        for (MsOrderFinRelation rel : finRelations) {
            MatterRelationOption option = new MatterRelationOption();
            option.setTargetType(rel.getTargetType());
            option.setTargetId(rel.getTargetId());
            option.setTargetNo(rel.getTargetNo());
            option.setTargetName(rel.getTargetName());
            option.setAmount(rel.getTargetAmount());
            option.setExtra((rel.getTargetType() == 2 ? "应收单" : "应付单") + " · 金额：" + moneyText(rel.getTargetAmount()));
            merged.put(rel.getTargetType() + ":" + rel.getTargetId(), option);
        }
        log.info("[MS_ORDER][RELATIONS][OUT] matterId={} miscNo={} count={}", matterId, matter.getMiscNo(), merged.size());
        return new ArrayList<>(merged.values());
    }

    /** 保存某事项关联的财务单据：报账单写报账关联表，应收应付写照会事项关联表。 */
    @Override
    @Transactional
    public List<MatterRelationOption> saveRelations(Long matterId, List<MatterRelationRequest> requests) {
        MsOrder matter = requireVisibleMatter(matterId);
        List<MatterRelationRequest> safeRequests = requests == null ? Collections.emptyList() : requests;
        Set<String> keys = new HashSet<>();
        reimburseRelationMapper.delete(new QueryWrapper<FinReimburseRelation>()
                .eq("related_type", RELATED_TYPE_MATTER).eq("related_id", matterId));
        finRelationMapper.delete(new QueryWrapper<MsOrderFinRelation>().eq("ms_order_id", matterId));
        Long userId = currentUserId();
        int saved = 0;
        for (MatterRelationRequest request : safeRequests) {
            if (request == null || request.getTargetType() == null || request.getTargetId() == null) continue;
            String key = request.getTargetType() + ":" + request.getTargetId();
            if (!keys.add(key)) continue;
            if (request.getTargetType() == 1) {
                FinReimburse r = reimburseMapper.selectById(request.getTargetId());
                if (r == null) throw new BusinessValidationException("所选报账单不存在或已删除");
                FinReimburseRelation rel = new FinReimburseRelation();
                rel.setReimburseId(r.getId());
                rel.setRelatedType(RELATED_TYPE_MATTER);
                rel.setRelatedId(matterId);
                rel.setRelatedNo(matter.getMiscNo());
                rel.setRelatedName(matter.getTitle());
                rel.setCreatedBy(userId);
                reimburseRelationMapper.insert(rel);
                saved++;
            } else if (request.getTargetType() == 2 || request.getTargetType() == 3) {
                FinFlow flow = finFlowMapper.selectById(request.getTargetId());
                int expectedFlowType = request.getTargetType() == 2 ? 1 : 2;
                if (flow == null || !Integer.valueOf(expectedFlowType).equals(flow.getFlowType())) {
                    throw new BusinessValidationException("所选" + (request.getTargetType() == 2 ? "应收单" : "应付单") + "不存在或类型不匹配");
                }
                MsOrderFinRelation rel = new MsOrderFinRelation();
                rel.setMsOrderId(matterId);
                rel.setTargetType(request.getTargetType());
                rel.setTargetId(flow.getId());
                rel.setTargetNo(flow.getFlowNo());
                rel.setTargetName(StringUtils.hasText(flow.getDescription()) ? flow.getDescription()
                        : (StringUtils.hasText(flow.getPartnerName()) ? flow.getPartnerName() : flow.getFlowNo()));
                rel.setTargetAmount(flow.getAmount());
                rel.setCreatedBy(userId);
                finRelationMapper.insert(rel);
                saved++;
            }
        }
        log.info("[MS_ORDER][RELATIONS][SAVE] matterId={} miscNo={} saved={}", matterId, matter.getMiscNo(), saved);
        return listRelations(matterId);
    }

    /** 其他事项首页概览：基于当前用户可见数据汇总。 */
    @Override
    public Map<String, Object> overview() {
        IPage<MsOrder> page = pageMatters(1, 5000, null, Collections.emptyMap());
        List<MsOrder> list = page.getRecords();
        LocalDate today = LocalDate.now();
        LocalDate threshold = today.plusDays(30);
        BigDecimal fixedAmount = BigDecimal.ZERO;
        long fixedCount = 0;
        long riskCount = 0;
        long dueSoonCount = 0;
        long overdueCount = 0;
        long firePendingCount = 0;
        long fireOverdueCount = 0;
        long fireAcceptanceCount = 0;
        for (MsOrder item : list) {
            if (Integer.valueOf(1).equals(item.getFixedExpense())) {
                fixedCount++;
                BigDecimal amount = item.getAmountTax() != null ? item.getAmountTax() : item.getAmount();
                if (amount != null) fixedAmount = fixedAmount.add(amount);
            }
            boolean fireMatter = Integer.valueOf(BizEnums.MatterType.FIRE_INSPECTION.getCode()).equals(item.getMatterType());
            boolean closed = Integer.valueOf(4).equals(item.getStatus()) || Integer.valueOf(5).equals(item.getStatus());
            if (fireMatter && !closed) {
                firePendingCount++;
                if (Integer.valueOf(2).equals(item.getRectifyStatus())) fireAcceptanceCount++;
                String deadlineText = StringUtils.hasText(item.getRectifyDeadline()) ? item.getRectifyDeadline() : item.getNextDueDate();
                if (StringUtils.hasText(deadlineText)) {
                    try {
                        LocalDate deadline = LocalDate.parse(deadlineText.trim());
                        if (deadline.isBefore(today)) fireOverdueCount++;
                    } catch (Exception ignored) {
                        // 非标准日期不纳入逾期统计。
                    }
                }
            }
            boolean riskMatter = Integer.valueOf(4).equals(item.getMatterType())
                    || (!fireMatter && item.getRiskLevel() != null && item.getRiskLevel() > 0);
            if (riskMatter && !Integer.valueOf(5).equals(item.getStatus())) riskCount++;
            if (StringUtils.hasText(item.getNextDueDate()) && !Integer.valueOf(4).equals(item.getStatus())
                    && !Integer.valueOf(5).equals(item.getStatus())) {
                try {
                    LocalDate due = LocalDate.parse(item.getNextDueDate().trim());
                    if (due.isBefore(today)) overdueCount++;
                    else if (!due.isAfter(threshold)) dueSoonCount++;
                } catch (Exception ignored) {
                    // 非标准日期不纳入提醒统计。
                }
            }
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("total", page.getTotal());
        result.put("fixedExpenseCount", fixedCount);
        result.put("fixedExpenseAmount", fixedAmount);
        result.put("riskCount", riskCount);
        result.put("dueSoonCount", dueSoonCount);
        result.put("overdueCount", overdueCount);
        result.put("firePendingCount", firePendingCount);
        result.put("fireOverdueCount", fireOverdueCount);
        result.put("fireAcceptanceCount", fireAcceptanceCount);
        return result;
    }

    /** 补齐事项默认状态、固定消费联动，并重算不含税金额与价税合计。 */
    private void normalize(MsOrder entity) {
        if (entity.getMatterType() == null) entity.setMatterType(BizEnums.MatterType.OTHER.getCode());
        boolean fixedExpenseMatter = Integer.valueOf(BizEnums.MatterType.FIXED_EXPENSE.getCode()).equals(entity.getMatterType());
        entity.setFixedExpense(fixedExpenseMatter ? 1 : 0);
        if (entity.getRecurCycle() == null) entity.setRecurCycle(0);
        if (fixedExpenseMatter && Integer.valueOf(0).equals(entity.getRecurCycle())) {
            entity.setRecurCycle(BizEnums.MatterRecurCycle.YEARLY.getCode());
        }
        if (entity.getRiskLevel() == null) entity.setRiskLevel(0);
        boolean fireMatter = Integer.valueOf(BizEnums.MatterType.FIRE_INSPECTION.getCode()).equals(entity.getMatterType());
        if (fireMatter) {
            if (!StringUtils.hasText(entity.getRectifyDeadline()) && StringUtils.hasText(entity.getNextDueDate())) {
                entity.setRectifyDeadline(entity.getNextDueDate().trim());
            }
            if (StringUtils.hasText(entity.getRectifyDeadline())) {
                entity.setRectifyDeadline(entity.getRectifyDeadline().trim());
                entity.setNextDueDate(entity.getRectifyDeadline());
            }
            if (entity.getRectifyStatus() == null) entity.setRectifyStatus(0);
            int rectifyStatus = entity.getRectifyStatus();
            if (rectifyStatus == 3) {
                entity.setStatus(BizEnums.MsOrderStatus.DONE.getCode());
                if (!StringUtils.hasText(entity.getFinishDate())) entity.setFinishDate(LocalDate.now().toString());
            } else if (rectifyStatus == 0) {
                entity.setStatus(BizEnums.MsOrderStatus.DRAFT.getCode());
            } else {
                entity.setStatus(BizEnums.MsOrderStatus.RUNNING.getCode());
            }
        } else {
            entity.setInspectionUnit(null);
            entity.setInspectionDate(null);
            entity.setRectifyDeadline(null);
            entity.setHazardLocation(null);
            entity.setRectifyOwnerId(null);
            entity.setRectifyDeptId(null);
            entity.setRectifyStatus(0);
            entity.setRectifyMeasure(null);
            entity.setRectifyResult(null);
        }
        if (entity.getOrderType() == null) entity.setOrderType(6);
        if (entity.getRefType() == null) entity.setRefType(0);
        entity.setAmount(BusinessValueUtils.money(entity.getAmount()));
        entity.setTaxRate(BusinessValueUtils.taxRate(entity.getTaxRate()));
        entity.setAmountTax(BusinessValueUtils.taxIncluded(entity.getAmount(), entity.getTaxRate()));
        if (!fireMatter && entity.getStatus() == null) entity.setStatus(BizEnums.MsOrderStatus.DRAFT.getCode());
        if (entity.getAttachCount() == null || entity.getAttachCount() < 0) entity.setAttachCount(0);
    }

    /** 校验事项必填字段、到期日、风险说明等业务规则。 */
    private void validate(MsOrder entity, boolean creating) {
        if (creating && !StringUtils.hasText(entity.getMiscNo())) {
            throw new BusinessValidationException("事项单号不能为空");
        }
        if (!StringUtils.hasText(entity.getTitle())) {
            throw new BusinessValidationException("请填写事项名称/事由");
        }
        if (!StringUtils.hasText(entity.getApplyDate())) {
            throw new BusinessValidationException("请选择申请日期");
        }
        if (entity.getAmount().compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessValidationException("金额不能小于0");
        }
        if (entity.getRefType() != null && entity.getRefType() != 0 && !StringUtils.hasText(entity.getRefNo())) {
            throw new BusinessValidationException("选择关联类型后必须填写关联单号");
        }
        if (Integer.valueOf(BizEnums.MatterType.FIRE_INSPECTION.getCode()).equals(entity.getMatterType())) {
            if (!StringUtils.hasText(entity.getInspectionUnit())) {
                throw new BusinessValidationException("消防整改事项必须填写检查单位");
            }
            if (!StringUtils.hasText(entity.getInspectionDate())) {
                throw new BusinessValidationException("消防整改事项必须填写检查日期");
            }
            if (!StringUtils.hasText(entity.getRectifyDeadline())) {
                throw new BusinessValidationException("消防整改事项必须填写整改期限");
            }
            if (!StringUtils.hasText(entity.getHazardLocation())) {
                throw new BusinessValidationException("消防整改事项必须填写隐患地点/区域");
            }
            if (entity.getRiskLevel() == null || entity.getRiskLevel() <= 0) {
                throw new BusinessValidationException("消防整改事项请选择隐患等级");
            }
            if (entity.getRectifyDeptId() == null) {
                throw new BusinessValidationException("消防整改事项请选择责任部门");
            }
            if (entity.getRectifyOwnerId() == null) {
                throw new BusinessValidationException("消防整改事项请选择整改责任人");
            }
            if (!StringUtils.hasText(entity.getRectifyMeasure())) {
                throw new BusinessValidationException("消防整改事项必须填写整改要求/措施");
            }
            if (Integer.valueOf(3).equals(entity.getRectifyStatus()) && !StringUtils.hasText(entity.getRectifyResult())) {
                throw new BusinessValidationException("整改已完成时请填写整改完成情况/验收结果");
            }
        }
        if (Integer.valueOf(BizEnums.MatterType.FIXED_EXPENSE.getCode()).equals(entity.getMatterType())
                && !StringUtils.hasText(entity.getNextDueDate())) {
            throw new BusinessValidationException("年度固定消费必须填写下次到期/缴费日期");
        }
        if (Integer.valueOf(BizEnums.MatterType.RISK_EXCEPTION.getCode()).equals(entity.getMatterType())) {
            if (!StringUtils.hasText(entity.getRiskDesc())) {
                throw new BusinessValidationException("风险/异常事项必须填写风险说明");
            }
            if (entity.getRiskLevel() == null || entity.getRiskLevel() <= 0) {
                throw new BusinessValidationException("风险/异常事项请选择风险等级");
            }
        }
    }

    /** 同步事项可见人员；传空集合表示所有有查看权限的管理人员可见。 */
    private void syncViewers(Long matterId, Collection<Long> viewerIds) {
        viewerMapper.delete(new QueryWrapper<MsOrderViewer>().eq("ms_order_id", matterId));
        if (viewerIds == null || viewerIds.isEmpty()) return;
        Set<Long> distinct = viewerIds.stream().filter(Objects::nonNull).collect(Collectors.toCollection(java.util.LinkedHashSet::new));
        Long userId = currentUserId();
        for (Long staffId : distinct) {
            MsOrderViewer viewer = new MsOrderViewer();
            viewer.setMsOrderId(matterId);
            viewer.setStaffId(staffId);
            viewer.setCreatedBy(userId);
            viewerMapper.insert(viewer);
        }
    }

    /** 批量填充分页数据的可见人员与到期/风险提醒，避免逐行查询。 */
    private void fillDerivedFields(List<MsOrder> records) {
        if (records == null || records.isEmpty()) return;
        List<Long> ids = records.stream().map(MsOrder::getId).filter(Objects::nonNull).collect(Collectors.toList());
        List<MsOrderViewer> viewers = viewerMapper.selectList(new QueryWrapper<MsOrderViewer>().in("ms_order_id", ids));
        Map<Long, List<Long>> viewerIdMap = new HashMap<>();
        for (MsOrderViewer viewer : viewers) {
            viewerIdMap.computeIfAbsent(viewer.getMsOrderId(), k -> new ArrayList<>()).add(viewer.getStaffId());
        }
        Set<Long> allStaffIds = viewers.stream().map(MsOrderViewer::getStaffId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, String> staffNameMap = allStaffIds.isEmpty() ? Collections.emptyMap()
                : staffMapper.selectBatchIds(allStaffIds).stream().collect(Collectors.toMap(CtStaff::getId, CtStaff::getStaffName, (a, b) -> a));
        for (MsOrder order : records) {
            List<Long> viewerIds = viewerIdMap.getOrDefault(order.getId(), Collections.emptyList());
            order.setViewerIds(new ArrayList<>(viewerIds));
            if (viewerIds.isEmpty()) {
                order.setViewerLabel("所有有权限人员");
            } else {
                String names = viewerIds.stream().map(id -> staffNameMap.getOrDefault(id, "员工#" + id))
                        .collect(Collectors.joining("、"));
                order.setViewerLabel(names);
            }
            order.setReminderLabel(buildReminderLabel(order));
        }
    }

    /** 生成列表提醒文案：到期/逾期 + 风险等级。 */
    private String buildReminderLabel(MsOrder order) {
        List<String> labels = new ArrayList<>();
        if (Integer.valueOf(BizEnums.MatterType.FIRE_INSPECTION.getCode()).equals(order.getMatterType())) {
            String deadlineText = StringUtils.hasText(order.getRectifyDeadline()) ? order.getRectifyDeadline() : order.getNextDueDate();
            if (StringUtils.hasText(deadlineText)) {
                try {
                    long days = ChronoUnit.DAYS.between(LocalDate.now(), LocalDate.parse(deadlineText.trim()));
                    if (!Integer.valueOf(3).equals(order.getRectifyStatus())) {
                        if (days < 0) labels.add("整改逾期" + Math.abs(days) + "天");
                        else if (days <= 7) labels.add(days == 0 ? "今日整改到期" : "整改期限剩余" + days + "天");
                    }
                } catch (Exception ignored) {
                    // 非标准日期不做提醒，不阻断列表展示。
                }
            }
            if (Integer.valueOf(3).equals(order.getRectifyStatus())) labels.add("整改已完成");
            else if (Integer.valueOf(2).equals(order.getRectifyStatus())) labels.add("待验收");
            if (Integer.valueOf(BizEnums.MatterRiskLevel.HIGH.getCode()).equals(order.getRiskLevel())) labels.add("重大隐患");
            else if (Integer.valueOf(BizEnums.MatterRiskLevel.MEDIUM.getCode()).equals(order.getRiskLevel())) labels.add("较大隐患");
            else if (Integer.valueOf(BizEnums.MatterRiskLevel.LOW.getCode()).equals(order.getRiskLevel())) labels.add("一般隐患");
            return String.join(" · ", labels);
        }
        if (StringUtils.hasText(order.getNextDueDate())) {
            try {
                LocalDate due = LocalDate.parse(order.getNextDueDate().trim());
                long days = ChronoUnit.DAYS.between(LocalDate.now(), due);
                if (days < 0) labels.add("已逾期" + Math.abs(days) + "天");
                else if (days <= 30) labels.add(days == 0 ? "今日到期" : "即将到期（" + days + "天内）");
            } catch (Exception ignored) {
                // 非标准日期不做提醒，不阻断列表展示。
            }
        }
        if (Integer.valueOf(BizEnums.MatterRiskLevel.HIGH.getCode()).equals(order.getRiskLevel())) labels.add("高风险");
        else if (Integer.valueOf(BizEnums.MatterRiskLevel.MEDIUM.getCode()).equals(order.getRiskLevel())) labels.add("中风险");
        else if (Integer.valueOf(BizEnums.MatterRiskLevel.LOW.getCode()).equals(order.getRiskLevel())) labels.add("低风险");
        else if (StringUtils.hasText(order.getRiskDesc())) labels.add("有风险说明");
        return String.join(" · ", labels);
    }

    /** 当前登录人是否可以查看该事项：空可见人员=所有有权限人员，管理员、创建人和指定人员可见。 */
    private boolean isVisibleToCurrent(MsOrder order) {
        if (order == null) return false;
        Long userId = currentUserId();
        if (userId == null || isAdmin(userId)) return true;
        if (Objects.equals(order.getCreatedBy(), userId)) return true;
        List<Long> viewerIds = order.getViewerIds();
        if (viewerIds != null && viewerIds.contains(userId)) return true;
        List<MsOrderViewer> viewers = viewerMapper.selectList(
                new QueryWrapper<MsOrderViewer>().eq("ms_order_id", order.getId()));
        return viewers.isEmpty();
    }

    /** 查询事项并校验当前用户可见，不可见时抛出无权限异常。 */
    private MsOrder requireVisibleMatter(Long matterId) {
        MsOrder matter = findById(matterId);
        if (matter == null) {
            MsOrder exists = matterId == null ? null : mapper.findByIdForBusiness(matterId);
            if (exists == null) throw new BusinessValidationException("其他事项不存在");
            throw new ForbiddenException("无权查看该其他事项");
        }
        return matter;
    }

    private Long currentUserId() {
        LoginUserContext.LoginUser user = LoginUserContext.get();
        return user == null ? null : user.id();
    }

    private boolean isAdmin(Long userId) {
        if (userId == null) return false;
        try {
            return authorizationService.permissions(userId).contains("*:*");
        } catch (Exception ex) {
            return false;
        }
    }

    private Long parseLong(Object value) {
        if (value == null) return null;
        if (value instanceof Number n) return n.longValue();
        String text = String.valueOf(value).trim();
        if (text.isEmpty()) return null;
        try {
            return Long.valueOf(text);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private Integer parseInt(Object value) {
        if (value == null) return null;
        if (value instanceof Number n) return n.intValue();
        String text = String.valueOf(value).trim();
        if (text.isEmpty()) return null;
        try {
            return Integer.valueOf(text);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private String valueOrDash(String value) {
        return StringUtils.hasText(value) ? value : "—";
    }

    private String moneyText(BigDecimal amount) {
        return amount == null ? "0.00" : amount.stripTrailingZeros().toPlainString();
    }
}