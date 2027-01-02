package com.chengtai.fashionmgmt.module.pl.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chengtai.fashionmgmt.common.AbstractBaseService;
import com.chengtai.fashionmgmt.common.BusinessLogJson;
import com.chengtai.fashionmgmt.common.BusinessValidationException;
import com.chengtai.fashionmgmt.common.BusinessValueUtils;
import com.chengtai.fashionmgmt.common.ColumnNames;
import com.chengtai.fashionmgmt.common.enums.BizEnums;
import com.chengtai.fashionmgmt.module.auth.context.LoginUserContext;
import com.chengtai.fashionmgmt.module.ct.entity.CtDept;
import com.chengtai.fashionmgmt.module.ct.mapper.CtDeptMapper;
import com.chengtai.fashionmgmt.module.ct.service.CompanyService;
import com.chengtai.fashionmgmt.module.pl.entity.PlPlanProcess;
import com.chengtai.fashionmgmt.module.pl.entity.PlProdPlan;
import com.chengtai.fashionmgmt.module.pl.entity.PlTask;
import com.chengtai.fashionmgmt.module.pl.entity.PlTaskSub;
import com.chengtai.fashionmgmt.module.pl.mapper.PlPlanProcessMapper;
import com.chengtai.fashionmgmt.module.pl.mapper.PlProdPlanMapper;
import com.chengtai.fashionmgmt.module.pl.mapper.PlTaskMapper;
import com.chengtai.fashionmgmt.module.pl.mapper.PlTaskSubMapper;
import com.chengtai.fashionmgmt.module.pl.service.PlTaskService;
import com.chengtai.fashionmgmt.module.sys.entity.SysStyleProcess;
import com.chengtai.fashionmgmt.module.sys.mapper.SysStyleProcessMapper;
import com.chengtai.fashionmgmt.module.sys.service.CodeGeneratorService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 生产工序任务业务服务，保存、修改和删除均使用自定义 SQL。 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PlTaskServiceImpl extends AbstractBaseService<PlTaskMapper, PlTask> implements PlTaskService {
    private final PlTaskMapper mapper;
    private final PlProdPlanMapper planMapper;
    private final PlPlanProcessMapper planProcessMapper;
    private final PlTaskSubMapper subMapper;
    private final com.chengtai.fashionmgmt.module.pl.mapper.PlMaterialReqMapper materialReqMapper;
    private final SysStyleProcessMapper styleProcessMapper;
    private final CtDeptMapper deptMapper;
    private final CodeGeneratorService codeGeneratorService;
    private final CompanyService companyService;
    private final BusinessLogJson logJson;

    /**
     * 新增工序任务：自动生成任务号、补齐质检和状态默认值并写入数据库。
     */
    @Override
    @Transactional
    public boolean create(PlTask request) {
        log.info("[PL_TASK][CREATE][IN] class={} method={} request={}", "PlTaskServiceImpl", "create", logJson.toJson(request));
        request.setId(null);
        normalize(request);
        // 任务继承生产计划所属公司；兜底当前写入公司
        PlProdPlan plan = request.getProdPlanId() == null ? null : planMapper.selectById(request.getProdPlanId());
        if (request.getProdPlanId() != null && plan == null) {
            throw new BusinessValidationException("生产计划不存在或无权访问");
        }
        Long companyId;
        if (plan != null && plan.getCompanyId() != null && plan.getCompanyId() > 0) {
            companyId = plan.getCompanyId();
        } else {
            companyId = companyService.resolveCreateCompanyId(request.getCompanyId());
        }
        request.setCompanyId(companyId);
        if (request.getDeptId() != null && !companyService.deptBelongsToCompany(request.getDeptId(), companyId)) {
            throw new BusinessValidationException("执行部门必须属于生产计划所属公司");
        }
        if (request.getDeptId() == null || !companyService.deptBelongsToCompany(request.getDeptId(), companyId)) {
            request.setDeptId(companyService.resolveDeptForCompany(null, plan == null ? null : plan.getDeptId(), companyId));
        }
        if (request.getLeaderId() == null && request.getDeptId() != null) {
            CtDept dept = deptMapper.selectById(request.getDeptId());
            if (dept != null && dept.getLeaderStaffId() != null) {
                request.setLeaderId(dept.getLeaderStaffId());
            }
        }
        // 任务号一律后台生成，忽略客户端传入值。
        request.setTaskNo(codeGeneratorService.generate("PROD_TASK").getPreviewCode());
        // 下发人/下发时间未传入时按当前操作人和当前时间补齐。
        Long operatorId = currentUserId();
        String now = java.time.LocalDateTime.now()
                .format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        if (request.getIssuedBy() == null) request.setIssuedBy(operatorId);
        if (!StringUtils.hasText(request.getIssuedAt())) request.setIssuedAt(now);
        validate(request, true);
        if (mapper.countByTaskNo(request.getTaskNo(), null) > 0) {
            throw new BusinessValidationException("工序任务号已存在：" + request.getTaskNo());
        }
        if (mapper.countByPlanStageDeptSeq(request.getProdPlanId(), request.getProcessStage(),
                request.getDeptId(), request.getSeqNo(), null) > 0) {
            throw new BusinessValidationException("同一计划、工序和执行组的拆分序号已存在");
        }
        int affected = mapper.insertBusiness(request, currentUserId());
        log.info("[PL_TASK][CREATE][OUT] class={} method={} affected={} id={} taskNo={}",
                "PlTaskServiceImpl", "create", affected, request.getId(), request.getTaskNo());
        return affected == 1;
    }

    /**
     * 修改工序任务：保护任务号和所属计划，重新校验工序和数量后更新。
     */
    @Override
    @Transactional
    public boolean update(PlTask request) {
        log.info("[PL_TASK][UPDATE][IN] class={} method={} id={} request={}",
                "PlTaskServiceImpl", "update", request.getId(), logJson.toJson(request));
        PlTask existing = findById(request.getId());
        if (existing == null) {
            throw new BusinessValidationException("工序任务不存在");
        }
        String originalTaskNo = existing.getTaskNo();
        Long originalPlanId = existing.getProdPlanId();
        Long originalCompanyId = existing.getCompanyId();
        // 工序任务号、生产计划、部门、组长、任务状态、数量、计划日期和自动时间字段均来自生产计划/流程操作，编辑时禁止覆盖。
        Long originalDeptId = existing.getDeptId();
        Long originalLeaderId = existing.getLeaderId();
        Integer originalStatus = existing.getStatus();
        BigDecimal originalQtyPlan = existing.getQtyPlan();
        BigDecimal originalQtyDone = existing.getQtyDone();
        String originalStartDate = existing.getStartDatePlan();
        String originalEndDate = existing.getEndDatePlan();
        Long originalIssuedBy = existing.getIssuedBy();
        String originalIssuedAt = existing.getIssuedAt();
        Long originalClaimedBy = existing.getClaimedBy();
        String originalClaimedAt = existing.getClaimedAt();
        String originalActualStart = existing.getActualStartAt();
        String originalActualFinish = existing.getActualFinishAt();
        BusinessValueUtils.copyNonNullProperties(request, existing);
        existing.setTaskNo(originalTaskNo);
        existing.setProdPlanId(originalPlanId);
        existing.setCompanyId(originalCompanyId);
        existing.setDeptId(originalDeptId);
        existing.setLeaderId(originalLeaderId);
        existing.setStatus(originalStatus);
        existing.setQtyPlan(originalQtyPlan);
        existing.setQtyDone(originalQtyDone);
        existing.setStartDatePlan(originalStartDate);
        existing.setEndDatePlan(originalEndDate);
        existing.setIssuedBy(originalIssuedBy);
        existing.setIssuedAt(originalIssuedAt);
        existing.setClaimedBy(originalClaimedBy);
        existing.setClaimedAt(originalClaimedAt);
        existing.setActualStartAt(originalActualStart);
        existing.setActualFinishAt(originalActualFinish);
        if (existing.getDeptId() != null && originalCompanyId != null && !companyService.deptBelongsToCompany(existing.getDeptId(), originalCompanyId)) {
            throw new BusinessValidationException("执行部门必须属于生产计划所属公司");
        }
        normalize(existing);
        validate(existing, false);
        if (mapper.countByPlanStageDeptSeq(existing.getProdPlanId(), existing.getProcessStage(),
                existing.getDeptId(), existing.getSeqNo(), existing.getId()) > 0) {
            throw new BusinessValidationException("同一计划、工序和执行组的拆分序号已存在");
        }
        int affected = mapper.updateBusiness(existing);
        log.info("[PL_TASK][UPDATE][OUT] class={} method={} affected={} id={} taskNo={}",
                "PlTaskServiceImpl", "update", affected, existing.getId(), existing.getTaskNo());
        return affected == 1;
    }

    /**
     * 按工序阶段分页查询未删除的工序任务。
     */
    @Override
    public IPage<PlTask> pageByStage(long current, long size, String keyword, String keywordColumn, Integer processStage) {
        return pageByStage(current, size, keyword, keywordColumn, processStage, null);
    }

    /** 按工序阶段 + 业务筛选条件（生产计划号、订单号、计划起止日期区间）分页查询任务。 */
    @Override
    public IPage<PlTask> pageByStage(long current, long size, String keyword, String keywordColumn,
                                     Integer processStage, Map<String, Object> filters) {
        return mapper.pageTasks(new Page<>(current, size),
                StringUtils.hasText(keyword) ? keyword.trim() : null,
                ColumnNames.check(keywordColumn), processStage,
                filterText(filters, "prodPlanNo"),
                filterText(filters, "orderNo"),
                filterText(filters, "startDateStart"),
                filterText(filters, "startDateEnd"),
                filterText(filters, "endDateStart"),
                filterText(filters, "endDateEnd"));
    }

    /** 工序任务编辑详情：任务、计划工序与小工序明细（含工序说明）一次返回。 */
    @Override
    public Map<String, Object> taskDetail(Long taskId) {
        PlTask task = findById(taskId);
        if (task == null) {
            throw new BusinessValidationException("工序任务不存在");
        }
        List<PlPlanProcess> planProcesses = task.getProdPlanId() == null || task.getProcessStage() == null
                ? List.of()
                : planProcessMapper.listByPlanStage(task.getProdPlanId(), task.getProcessStage());
        List<PlTaskSub> subs = subMapper.listByTaskId(taskId);
        Map<Long, String> descByStyle = new HashMap<>();
        Map<String, String> descByName = new HashMap<>();
        List<Map<String, Object>> processRows = new ArrayList<>();
        for (PlPlanProcess process : planProcesses) {
            String desc = resolveProcessDesc(process.getProcessDesc(), process.getStyleProcessId());
            if (process.getStyleProcessId() != null && StringUtils.hasText(desc)) {
                descByStyle.putIfAbsent(process.getStyleProcessId(), desc);
            }
            if (StringUtils.hasText(process.getProcessName()) && StringUtils.hasText(desc)) {
                descByName.putIfAbsent(process.getProcessName().trim(), desc);
            }
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", process.getId());
            row.put("seqNo", process.getSeqNo());
            row.put("processName", process.getProcessName());
            row.put("processDesc", desc);
            row.put("qtyPlan", process.getQtyPlan());
            row.put("qtyDone", process.getQtyDone());
            row.put("price", process.getPrice());
            row.put("status", process.getStatus());
            row.put("remark", process.getRemark());
            processRows.add(row);
        }
        List<Map<String, Object>> subRows = new ArrayList<>();
        for (PlTaskSub sub : subs) {
            String desc = sub.getStyleProcessId() == null ? null : descByStyle.get(sub.getStyleProcessId());
            if (!StringUtils.hasText(desc) && StringUtils.hasText(sub.getSubName())) {
                desc = descByName.get(sub.getSubName().trim());
            }
            desc = resolveProcessDesc(desc, sub.getStyleProcessId());
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", sub.getId());
            row.put("seqNo", sub.getSubSeq());
            row.put("subName", sub.getSubName());
            row.put("processDesc", desc);
            row.put("qtyPlan", sub.getQtyPlan());
            row.put("qtyDone", sub.getQtyDone());
            row.put("price", sub.getPrice());
            row.put("status", sub.getStatus());
            row.put("remark", sub.getRemark());
            subRows.add(row);
        }
        Map<String, Object> detail = new LinkedHashMap<>();
        detail.put("task", task);
        detail.put("processes", processRows);
        detail.put("subTasks", subRows);
        return detail;
    }

    /** 工序说明兜底：计划工序快照为空时按款式工序取，确保工人能看到维护好的工序说明。 */
    private String resolveProcessDesc(String desc, Long styleProcessId) {
        if (StringUtils.hasText(desc)) return desc.trim();
        if (styleProcessId == null) return "";
        SysStyleProcess styleProcess = styleProcessMapper.selectById(styleProcessId);
        return styleProcess != null && StringUtils.hasText(styleProcess.getProcessDesc())
                ? styleProcess.getProcessDesc().trim() : "";
    }

    /** 取筛选参数并去除空白，空串按未传处理。 */
    private String filterText(Map<String, Object> filters, String key) {
        if (filters == null || filters.get(key) == null) return null;
        String value = String.valueOf(filters.get(key)).trim();
        return value.isEmpty() ? null : value;
    }

    /**
     * 分页查询全部工序任务。
     */
    @Override
    public IPage<PlTask> page(long current, long size, String keyword, String keywordColumn) {
        return pageByStage(current, size, keyword, keywordColumn, null);
    }

    /**
     * 按主键查询未删除的工序任务。
     */
    @Override
    public PlTask findById(Long id) {
        if (id == null) {
            return null;
        }
        return mapper.findByIdForBusiness(id);
    }

    /**
     * 按生产计划 ID 查询有效工序任务。
     */
    @Override
    public List<PlTask> listByPlanId(Long prodPlanId) {
        return mapper.listByPlanId(prodPlanId);
    }

    /**
     * 逻辑删除工序任务。
     */
    @Override
    @Transactional
    public boolean delete(Long id) {
        boolean success = mapper.logicalDelete(id) == 1;
        log.info("[PL_TASK][DELETE][OUT] class={} method={} id={} success={}",
                "PlTaskServiceImpl", "delete", id, success);
        return success;
    }

    /** 组长领取任务：只允许待下发状态领取。 */
    @Override
    @Transactional
    public PlTask pickup(Long taskId) {
        PlTask task = requireTask(taskId);
        // 驳回态要先在计划页撤销驳回，不能在任务页自行领取，否则驳回原因就形同虚设。
        if (BizEnums.ProdTaskStatus.REJECTED.matches(task.getStatus())) {
            throw new BusinessValidationException("该任务已被驳回，请先在计划页撤销驳回");
        }
        // 领取只针对待下发（1）；已在领取/生产中/已完成都不再受理，避免重复推进状态。
        if (!BizEnums.ProdTaskStatus.DRAFT.matches(task.getStatus())) {
            throw new BusinessValidationException("该任务已领取或已开工，无需重复领取");
        }
        // 状态 3 = 已领取；不写完成量，完成量只由报工累计回写。
        mapper.updateStatus(taskId, 3, null);
        Long operatorId = currentUserId();
        if (operatorId != null) {
            String now = java.time.LocalDateTime.now()
                    .format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
            mapper.markClaimed(taskId, operatorId, now);
        }
        log.info("[PL_TASK][PICKUP] taskId={} taskNo={}", taskId, task.getTaskNo());
        return findById(taskId);
    }

    /** 开工：待下发可直接开工（视为同时领取），已领取则推进到生产中。 */
    @Override
    @Transactional
    public PlTask start(Long taskId) {
        PlTask task = requireTask(taskId);
        // 驳回/已完成是终态，不允许再开工；其余（待下发、已领取）直接推进到生产中（4）。
        if (BizEnums.ProdTaskStatus.REJECTED.matches(task.getStatus())) {
            throw new BusinessValidationException("该任务已被驳回，不能开工");
        }
        if (BizEnums.ProdTaskStatus.DONE.matches(task.getStatus())) {
            throw new BusinessValidationException("该任务已完成，不能重复开工");
        }
        if (BizEnums.ProdTaskStatus.PRODUCING.matches(task.getStatus())) {
            throw new BusinessValidationException("该任务已开工，无需重复开工");
        }
        // 领料不再硬拦截开工：未领料、部分领料、存在欠料均可确认后开工，并记录材料状态。
        if (isMaterialGatedStage(task)) {
            int startType = 0;
            String startRemark = null;
            List<com.chengtai.fashionmgmt.module.pl.entity.PlMaterialReq> reqs = materialReqMapper.listByPlan(task.getProdPlanId());
            reqs.removeIf(r -> Integer.valueOf(BizEnums.MaterialReqStatus.VOID.getCode()).equals(r.getStatus()));
            BigDecimal pendingShortage = BigDecimal.ZERO;
            boolean anyIssued = false;
            boolean anyUnpicked = false;
            for (com.chengtai.fashionmgmt.module.pl.entity.PlMaterialReq r : reqs) {
                BigDecimal issued = r.getQtyIssued() == null ? BigDecimal.ZERO : r.getQtyIssued();
                BigDecimal reqQty = r.getQtyReq() == null ? BigDecimal.ZERO : r.getQtyReq();
                BigDecimal shortage = nz(r.getQtyShortage());
                BigDecimal resolved = nz(r.getQtyShortageIssued()).add(nz(r.getQtyShortageClosed()));
                pendingShortage = pendingShortage.add(shortage.subtract(resolved).max(BigDecimal.ZERO));
                if (issued.signum() > 0) anyIssued = true;
                if (issued.add(shortage).compareTo(reqQty) < 0) anyUnpicked = true;
            }
            if (pendingShortage.signum() > 0) {
                startType = 3;
                startRemark = "存在待处理欠料，欠料开工";
            } else if (reqs.isEmpty() || !anyIssued) {
                startType = 1;
                startRemark = "尚未领料，确认后先开工";
            } else if (anyUnpicked) {
                startType = 2;
                startRemark = "部分领料开工";
            }
            mapper.updateMaterialStart(taskId, startType, startRemark);
        }
        mapper.updateStatus(taskId, 4, null);
        log.info("[PL_TASK][START] taskId={} taskNo={}", taskId, task.getTaskNo());
        return findById(taskId);
    }

    /** 完工：生产中或已领取可确认完工，写实际完成时间；完成量仍以报工累计为准。 */
    @Override
    @Transactional
    public PlTask finish(Long taskId) {
        PlTask task = requireTask(taskId);
        // 完工只挡已完成和已驳回两个终态；完成量不回写，仍以报工累计到 qty_done 的值为准。
        if (BizEnums.ProdTaskStatus.DONE.matches(task.getStatus())) {
            throw new BusinessValidationException("该任务已是完成状态");
        }
        if (BizEnums.ProdTaskStatus.REJECTED.matches(task.getStatus())) {
            throw new BusinessValidationException("该任务已被驳回，不能完工");
        }
        // 裁剪/缝制/剪线/整烫/包装五个工序任务：必须开工（生产中）后才允许完工。
        if (isMaterialGatedStage(task) && !BizEnums.ProdTaskStatus.PRODUCING.matches(task.getStatus())) {
            throw new BusinessValidationException("该任务尚未开工，请先开工后再完工");
        }
        String now = java.time.LocalDateTime.now()
                .format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        // 状态 5 = 已完成，同时写入实际完成时间，供计件工资与进度汇总取数。
        mapper.updateStatus(taskId, 5, now);
        log.info("[PL_TASK][FINISH] taskId={} taskNo={} qtyDone={} qtyPlan={}",
                taskId, task.getTaskNo(), task.getQtyDone(), task.getQtyPlan());
        return findById(taskId);
    }

    /** 裁剪/缝制/剪线/整烫/包装五个工序（阶段 1~5）执行“领料→开工→完工”约束，质检阶段不受限。 */
    private boolean isMaterialGatedStage(PlTask task) {
        return task != null && task.getProcessStage() != null
                && task.getProcessStage() >= 1 && task.getProcessStage() <= 5;
    }

    private BigDecimal nz(BigDecimal value) { return value == null ? BigDecimal.ZERO : value; }

    /** 查询并校验任务存在。 */
    private PlTask requireTask(Long taskId) {
        PlTask task = findById(taskId);
        if (task == null) {
            throw new BusinessValidationException("工序任务不存在");
        }
        return task;
    }

    /**
     * 补齐工序任务的序号、状态、数量和质检默认值。
     */
    private void normalize(PlTask entity) {
        if (entity.getProcessStage() == null) entity.setProcessStage(1);
        // 拆分序号按"计划 + 工序 + 执行组"维度取下一个号，保证同一组内 seq_no 连续不重复。
        if (entity.getProdPlanId() != null && (entity.getSeqNo() == null || entity.getSeqNo() <= 0)) {
            entity.setSeqNo(mapper.nextSeqNo(entity.getProdPlanId(), entity.getProcessStage(), entity.getDeptId()));
        }
        if (entity.getStatus() == null) entity.setStatus(BizEnums.ProdTaskStatus.DRAFT.getCode());
        entity.setQtyPlan(BusinessValueUtils.zero(entity.getQtyPlan()));
        entity.setQtyDone(BusinessValueUtils.zero(entity.getQtyDone()));
        if (entity.getDeptId() != null && entity.getLeaderId() == null) {
            CtDept dept = deptMapper.selectById(entity.getDeptId());
            if (dept != null && dept.getLeaderStaffId() != null) {
                entity.setLeaderId(dept.getLeaderStaffId());
            }
        }
        if (entity.getQcNeed() == null) entity.setQcNeed(1);
        if (entity.getQcStatus() == null) entity.setQcStatus(0);
        if (entity.getQcType() == null) entity.setQcType(2);
        entity.setQcQtyCheck(BusinessValueUtils.zero(entity.getQcQtyCheck()));
        entity.setQcQtyPass(BusinessValueUtils.zero(entity.getQcQtyPass()));
        entity.setQcQtyReject(BusinessValueUtils.zero(entity.getQcQtyReject()));
    }

    /**
     * 校验工序任务所属计划、工序阶段、数量、质检查询和计划日期。
     */
    private void validate(PlTask entity, boolean creating) {
        if (creating && !StringUtils.hasText(entity.getTaskNo())) {
            throw new BusinessValidationException("工序任务号不能为空");
        }
        if (entity.getProdPlanId() == null) {
            throw new BusinessValidationException("请选择生产计划");
        }
        if (planMapper.selectById(entity.getProdPlanId()) == null) {
            throw new BusinessValidationException("生产计划不存在");
        }
        if (entity.getProcessStage() == null || entity.getProcessStage() < 1 || entity.getProcessStage() > 6) {
            throw new BusinessValidationException("工序阶段必须在裁剪、缝制、剪线、整烫、包装、质检之间");
        }
        if (entity.getQtyPlan().signum() < 0 || entity.getQtyDone().signum() < 0) {
            throw new BusinessValidationException("计划数量和完成数量不能小于0");
        }
        if (StringUtils.hasText(entity.getStartDatePlan()) && StringUtils.hasText(entity.getEndDatePlan())
                && entity.getEndDatePlan().compareTo(entity.getStartDatePlan()) < 0) {
            throw new BusinessValidationException("计划结束日期不能早于开始日期");
        }
    }

    /**
     * 获取当前登录用户 ID，用于记录工序任务创建人。
     */
    private Long currentUserId() {
        LoginUserContext.LoginUser user = LoginUserContext.get();
        return user == null ? null : user.id();
    }
}
