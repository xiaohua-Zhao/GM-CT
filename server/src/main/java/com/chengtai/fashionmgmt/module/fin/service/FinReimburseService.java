package com.chengtai.fashionmgmt.module.fin.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chengtai.fashionmgmt.common.AbstractBaseService;
import com.chengtai.fashionmgmt.common.BusinessValidationException;
import com.chengtai.fashionmgmt.common.Constants;
import com.chengtai.fashionmgmt.common.ForbiddenException;
import com.chengtai.fashionmgmt.common.enums.ApprovalBizTypes;
import com.chengtai.fashionmgmt.common.enums.BizEnums;
import com.chengtai.fashionmgmt.module.approval.dto.ApprovalReassignRequest;
import com.chengtai.fashionmgmt.module.approval.entity.SysApprovalReassignLog;
import com.chengtai.fashionmgmt.module.approval.service.ApprovalRuntimeService;
import com.chengtai.fashionmgmt.module.auth.context.LoginUserContext;
import com.chengtai.fashionmgmt.module.auth.security.AuthorizationService;
import com.chengtai.fashionmgmt.module.ct.entity.CtDept;
import com.chengtai.fashionmgmt.module.ct.entity.CtRole;
import com.chengtai.fashionmgmt.module.ct.entity.CtStaff;
import com.chengtai.fashionmgmt.module.ct.mapper.CtDeptMapper;
import com.chengtai.fashionmgmt.module.ct.mapper.CtStaffMapper;
import com.chengtai.fashionmgmt.module.fin.config.FinPaymentProperties;
import com.chengtai.fashionmgmt.module.fin.dto.FinReimburseAttachmentRequest;
import com.chengtai.fashionmgmt.module.fin.dto.FinPaymentFlowDetail;
import com.chengtai.fashionmgmt.module.fin.dto.FinReimburseFlowOption;
import com.chengtai.fashionmgmt.module.fin.dto.FinReimburseInitResponse;
import com.chengtai.fashionmgmt.module.fin.dto.FinReimbursePaymentRequest;
import com.chengtai.fashionmgmt.module.fin.dto.FinReimburseQuery;
import com.chengtai.fashionmgmt.module.fin.dto.FinReimburseRejectRequest;
import com.chengtai.fashionmgmt.module.fin.dto.FinReimburseRelationOption;
import com.chengtai.fashionmgmt.module.fin.dto.FinReimburseRelationRequest;
import com.chengtai.fashionmgmt.module.fin.dto.FinReimburseSaveRequest;
import com.chengtai.fashionmgmt.module.fin.entity.FinFlow;
import com.chengtai.fashionmgmt.module.fin.entity.FinReimburse;
import com.chengtai.fashionmgmt.module.fin.entity.FinReimburseApproval;
import com.chengtai.fashionmgmt.module.fin.entity.FinReimburseLog;
import com.chengtai.fashionmgmt.module.fin.entity.FinReimburseRelation;
import com.chengtai.fashionmgmt.module.fin.mapper.FinFlowMapper;
import com.chengtai.fashionmgmt.module.fin.mapper.FinReimburseApprovalMapper;
import com.chengtai.fashionmgmt.module.fin.mapper.FinReimburseLogMapper;
import com.chengtai.fashionmgmt.module.fin.mapper.FinReimburseMapper;
import com.chengtai.fashionmgmt.module.fin.mapper.FinReimburseRelationMapper;
import com.chengtai.fashionmgmt.module.sys.entity.SysApprovalFlow;
import com.chengtai.fashionmgmt.module.sys.entity.SysApprovalFlowNode;
import com.chengtai.fashionmgmt.module.sys.mapper.SysApprovalFlowMapper;
import com.chengtai.fashionmgmt.module.sys.mapper.SysApprovalFlowNodeMapper;
import com.chengtai.fashionmgmt.module.sys.entity.SysAttach;
import com.chengtai.fashionmgmt.module.sys.mapper.SysAttachMapper;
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
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/** 报账单业务服务：申请、按审批流逐节点审批、驳回、附件和报销付款流水。 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FinReimburseService extends AbstractBaseService<FinReimburseMapper, FinReimburse> {
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final String ROLE_APPLICANT = "APPLICANT";
    private static final String ROLE_SUPERVISOR = "SUPERVISOR";
    private static final String ROLE_FINANCE = "FINANCE";
    private static final String ROLE_APPROVER = "APPROVER";
    private static final String ACTION_CREATE = "CREATE";
    private static final String ACTION_EDIT = "EDIT";
    private static final String ACTION_SUBMIT = "SUBMIT";
    private static final String ACTION_APPROVE = "APPROVE";
    private static final String ACTION_FINANCE_APPROVE = "FINANCE_APPROVE";
    private static final String ACTION_REJECT = "REJECT";
    private static final String ACTION_REIMBURSE = "REIMBURSE";
    private static final String ACTION_UPLOAD = "UPLOAD";
    private static final String ACTION_DELETE = "DELETE";
    private static final String ACTION_REASSIGN = "REASSIGN";

    private final FinReimburseMapper mapper;
    private final FinReimburseRelationMapper relationMapper;
    private final FinReimburseLogMapper logMapper;
    private final FinReimburseApprovalMapper approvalMapper;
    private final SysAttachMapper attachMapper;
    private final CtStaffMapper staffMapper;
    private final CtDeptMapper deptMapper;
    private final FinFlowMapper flowMapper;
    private final SysApprovalFlowMapper approvalFlowMapper;
    private final SysApprovalFlowNodeMapper approvalFlowNodeMapper;
    private final CodeGeneratorService codeGeneratorService;
    private final AuthorizationService authorizationService;
    private final FinCompanyAccountService companyAccountService;
    private final FinPaymentProperties finPaymentProperties;
    private final ApprovalRuntimeService approvalRuntime;
    private final ReimburseApprovalStore approvalStore;

    /** 新建报账单初始化数据。 */
    public FinReimburseInitResponse init() {
        CurrentUser ctx = context();
        CtStaff staff = ctx.staff();
        CtDept dept = staff.getDeptId() == null ? null : deptMapper.selectById(staff.getDeptId());
        FinReimburseInitResponse response = new FinReimburseInitResponse();
        response.setApplicantId(staff.getId());
        response.setApplicantName(staff.getStaffName());
        response.setDeptId(staff.getDeptId());
        response.setDeptName(dept == null ? null : dept.getDeptName());
        return response;
    }

    /** 报账单可选审批流：只返回已启动且使用类型为报账的审批流及其节点。 */
    public List<FinReimburseFlowOption> flowOptions() {
        Long companyId = com.chengtai.fashionmgmt.module.auth.context.CompanyContext.currentWriteCompanyId();
        if (companyId == null || companyId <= 0) return new ArrayList<>();
        List<SysApprovalFlow> flows = approvalFlowMapper.selectList(new QueryWrapper<SysApprovalFlow>()
                .eq("company_id", companyId)
                .eq("biz_type_code", ApprovalBizTypes.REIMBURSE)
                .eq("status", BizEnums.ApprovalFlowStatus.ENABLED.getCode())
                .eq("is_del", 0)
                .orderByAsc("flow_id"));
        List<FinReimburseFlowOption> options = new ArrayList<>();
        for (SysApprovalFlow flow : flows) {
            List<SysApprovalFlowNode> nodes = listFlowNodes(flow.getId());
            if (nodes.isEmpty()) continue;
            FinReimburseFlowOption option = new FinReimburseFlowOption();
            option.setId(flow.getId());
            option.setFlowCode(flow.getFlowCode());
            option.setFlowName(flow.getFlowName());
            option.setAssignMode(flow.getAssignMode());
            option.setNodes(nodes);
            options.add(option);
        }
        return options;
    }

    /** 新建报账单。 */
    @Transactional
    public FinReimburse create(FinReimburseSaveRequest request) {
        CurrentUser ctx = context();
        validateSaveRequest(request);
        CtStaff staff = ctx.staff();
        SysApprovalFlow flow = requireUsableFlow(request.getFlowId());

        FinReimburse entity = new FinReimburse();
        entity.setCompanyId(flow.getCompanyId());
        entity.setDeptId(staff.getDeptId());
        entity.setFlowId(flow.getId());
        entity.setFlowName(flow.getFlowName());
        entity.setReimburseNo(codeGeneratorService.generate("FIN_REIMBURSE").getPreviewCode());
        entity.setReimburseType(request.getReimburseType());
        entity.setAmount(request.getAmount());
        entity.setFillDate(StringUtils.hasText(request.getFillDate()) ? request.getFillDate().trim() : LocalDate.now().toString());
        entity.setItem(request.getItem().trim());
        entity.setReason(request.getReason().trim());
        entity.setApplicantId(staff.getId());
        entity.setApplicantName(staff.getStaffName());
        entity.setStatus(BizEnums.ReimburseStatus.INITIAL.getCode());
        entity.setAttachCount(0);
        entity.setRemark(request.getRemark());
        entity.setCreatedBy(ctx.userId());
        mapper.insert(entity);
        saveRelations(entity.getId(), request.getRelations());
        writeLog(entity.getId(), ACTION_CREATE, null, entity.getStatus(), ctx, ROLE_APPLICANT,
                "创建报账单，审批流：" + flow.getFlowName());
        log.info("[REIMBURSE][CREATE][OUT] id={} no={} applicant={} flow={}", entity.getId(), entity.getReimburseNo(), staff.getId(), flow.getFlowName());
        return detail(entity.getId());
    }

    /** 编辑初始或已驳回的报账单，可重新选择审批流。 */
    @Transactional
    public FinReimburse update(Long id, FinReimburseSaveRequest request) {
        CurrentUser ctx = context();
        FinReimburse existing = requireOwnerEditable(id, ctx);
        validateSaveRequest(request);
        SysApprovalFlow flow = requireUsableFlow(request.getFlowId());
        existing.setFlowId(flow.getId());
        existing.setFlowName(flow.getFlowName());
        existing.setReimburseType(request.getReimburseType());
        existing.setAmount(request.getAmount());
        existing.setFillDate(StringUtils.hasText(request.getFillDate()) ? request.getFillDate().trim() : existing.getFillDate());
        existing.setItem(request.getItem().trim());
        existing.setReason(request.getReason().trim());
        existing.setRemark(request.getRemark());
        mapper.updateById(existing);
        // 已驳回单据编辑保存后回到初始状态，并清空旧驳回痕迹，避免列表继续展示上次驳回原因
        boolean wasRejected = BizEnums.ReimburseStatus.REJECTED.matches(existing.getStatus());
        LambdaUpdateWrapper<FinReimburse> clearReject = new LambdaUpdateWrapper<>();
        clearReject.eq(FinReimburse::getId, id)
                .set(FinReimburse::getRejectReason, null)
                .set(FinReimburse::getRejectBy, null)
                .set(FinReimburse::getRejectTime, null)
                .set(FinReimburse::getRejectStage, null);
        if (wasRejected) {
            clearReject.set(FinReimburse::getStatus, BizEnums.ReimburseStatus.INITIAL.getCode());
            existing.setStatus(BizEnums.ReimburseStatus.INITIAL.getCode());
        }
        mapper.update(null, clearReject);
        saveRelations(id, request.getRelations());
        writeLog(id, ACTION_EDIT, wasRejected ? BizEnums.ReimburseStatus.REJECTED.getCode() : existing.getStatus(),
                existing.getStatus(), ctx, ROLE_APPLICANT,
                (wasRejected ? "编辑已驳回报账单（修改后待重新提交），审批流：" : "编辑报账单，审批流：") + flow.getFlowName());
        log.info("[REIMBURSE][UPDATE][OUT] id={} status={} flow={} wasRejected={}", id, existing.getStatus(), flow.getFlowName(), wasRejected);
        return detail(id);
    }

    /** 审核通过后确认已报销，同时生成一条付款流水。 */
    @Transactional
    public FinReimburse reimburse(Long id, FinReimbursePaymentRequest request) {
        CurrentUser ctx = context();
        requireFinanceManager(ctx);
        FinReimburse existing = requireVisible(id, ctx);
        if (!BizEnums.ReimburseStatus.APPROVED.matches(existing.getStatus())) {
            throw new BusinessValidationException("只有审核通过的报账单可以确认已报销");
        }
        if (existing.getPaymentFlowId() != null) {
            throw new BusinessValidationException("该报账单已生成付款流水，请勿重复报销");
        }
        String reimbursedAt = request != null && StringUtils.hasText(request.getReimbursedAt())
                ? request.getReimbursedAt().trim() : nowText();
        String bizDate = reimbursedAt.length() >= 10 ? reimbursedAt.substring(0, 10) : LocalDate.now().toString();
        int payMethod = request != null && request.getPayMethod() != null ? request.getPayMethod() : 1;
        Long accountId = request == null ? null : request.getAccountId();
        companyAccountService.validateFlowAccount(BizEnums.FinFlowType.PAYMENT.getCode(), accountId);
        if (finPaymentProperties.isPaymentBalanceCheck()) {
            companyAccountService.validateSufficientBalance(
                    BizEnums.FinFlowType.PAYMENT.getCode(), accountId, existing.getAmount());
        }
        FinFlow flow = buildPaymentFlow(existing, bizDate, payMethod, accountId, request == null ? null : request.getRemark(), ctx);
        Integer columnCount = flowMapper.countLedgerColumns();
        int inserted = flowMapper.insertLedgerFlow(flow, columnCount != null && columnCount >= 9);
        if (inserted != 1 || flow.getId() == null) throw new BusinessValidationException("生成付款流水失败");

        LambdaUpdateWrapper<FinReimburse> update = new LambdaUpdateWrapper<>();
        update.set(FinReimburse::getStatus, BizEnums.ReimburseStatus.REIMBURSED.getCode())
                .set(FinReimburse::getReimbursedBy, ctx.userId())
                .set(FinReimburse::getReimbursedAt, reimbursedAt)
                .set(FinReimburse::getPayMethod, payMethod)
                .set(FinReimburse::getAccountId, accountId)
                .set(FinReimburse::getPaymentFlowId, flow.getId());
        updateExpected(id, existing.getStatus(), update);
        writeLog(id, ACTION_REIMBURSE, existing.getStatus(), BizEnums.ReimburseStatus.REIMBURSED.getCode(),
                ctx, ROLE_FINANCE, "已报销，付款流水：" + flow.getFlowNo());
        log.info("[REIMBURSE][PAY][OUT] id={} flowId={} flowNo={}", id, flow.getId(), flow.getFlowNo());
        return detail(id);
    }

    /** 逻辑删除初始或已驳回报账单，同时逻辑删除附件。 */
    @Transactional
    public boolean delete(Long id) {
        CurrentUser ctx = context();
        FinReimburse existing = requireOwnerEditable(id, ctx);
        for (SysAttach attach : attachMapper.listByBiz(Constants.BizType.REIMBURSE, id)) {
            attachMapper.logicalDelete(attach.getId(), Constants.BizType.REIMBURSE, id);
        }
        writeLog(id, ACTION_DELETE, existing.getStatus(), null, ctx, ROLE_APPLICANT, "删除报账单");
        mapper.deleteById(id);
        log.info("[REIMBURSE][DELETE][OUT] id={}", id);
        return true;
    }

    /** 查询报账附件。 */
    public List<SysAttach> attachments(Long id) {
        requireVisible(id, context());
        return attachMapper.listByBiz(Constants.BizType.REIMBURSE, id);
    }

    /** 上传多个发票/账单附件，仅初始或驳回状态可操作。 */
    @Transactional
    public List<SysAttach> saveAttachments(Long id, List<FinReimburseAttachmentRequest> requests) {
        CurrentUser ctx = context();
        FinReimburse existing = requireOwnerEditable(id, ctx);
        if (requests == null || requests.isEmpty()) throw new BusinessValidationException("请至少上传一个附件");
        for (FinReimburseAttachmentRequest request : requests) {
            if (request == null || !StringUtils.hasText(request.getFileUrl())) {
                throw new BusinessValidationException("附件地址不能为空");
            }
            String category = StringUtils.hasText(request.getCategory())
                    ? request.getCategory().trim() : Constants.AttachmentCategory.REIMBURSE;
            if (!Constants.AttachmentCategory.REIMBURSE_TYPES.contains(category)) {
                throw new BusinessValidationException("附件类型不正确，可选："
                        + String.join("、", Constants.AttachmentCategory.REIMBURSE_TYPES));
            }
            String fileName = StringUtils.hasText(request.getFileName()) ? request.getFileName().trim() : "未命名附件";
            SysAttach attach = new SysAttach();
            attach.setDeptId(existing.getDeptId());
            attach.setBizType(Constants.BizType.REIMBURSE);
            attach.setBizId(id);
            attach.setCategory(category);
            attach.setFileName(fileName);
            attach.setFileExt(fileExt(request.getFileExt(), fileName));
            attach.setFileSize(request.getFileSize() == null ? 0L : request.getFileSize());
            attach.setMimeType(request.getMimeType());
            attach.setFileUrl(request.getFileUrl().trim());
            attach.setFileHash(request.getFileHash());
            attach.setUploaderId(ctx.userId());
            attach.setUploadTime(nowText());
            attach.setVersionNo(1);
            attach.setStatus(BizEnums.EnableStatus.ENABLED.getCode());
            attachMapper.insert(attach);
        }
        refreshAttachCount(id);
        writeLog(id, ACTION_UPLOAD, existing.getStatus(), existing.getStatus(), ctx, ROLE_APPLICANT,
                "上传附件 " + requests.size() + " 个");
        return attachMapper.listByBiz(Constants.BizType.REIMBURSE, id);
    }

    /** 删除附件，仅初始或驳回状态可操作。 */
    @Transactional
    public boolean deleteAttachment(Long id, Long attachId) {
        CurrentUser ctx = context();
        FinReimburse existing = requireOwnerEditable(id, ctx);
        int affected = attachMapper.logicalDelete(attachId, Constants.BizType.REIMBURSE, id);
        if (affected == 0) throw new BusinessValidationException("附件不存在或已删除");
        refreshAttachCount(id);
        writeLog(id, ACTION_DELETE, existing.getStatus(), existing.getStatus(), ctx, ROLE_APPLICANT, "删除附件 #" + attachId);
        return true;
    }

    /** 查询审批历史。 */
    public List<FinReimburseLog> logs(Long id) {
        requireVisible(id, context());
        return logMapper.selectList(new QueryWrapper<FinReimburseLog>()
                .eq("reimburse_id", id).orderByAsc("acted_at", "log_id"));
    }

    /** 查询订单/采购单/其他订单弹框候选项。 */
    public List<FinReimburseRelationOption> relationOptions(Integer relatedType, String keyword) {
        if (relatedType == null || relatedType < 1 || relatedType > 3) {
            throw new BusinessValidationException("关联单据类型不合法");
        }
        return mapper.listRelationOptions(relatedType, StringUtils.hasText(keyword) ? keyword.trim() : null);
    }

    private FinFlow buildPaymentFlow(FinReimburse r, String bizDate, int payMethod, Long accountId,
                                     String remark, CurrentUser ctx) {
        FinFlow flow = new FinFlow();
        flow.setCompanyId(r.getCompanyId());
        flow.setDeptId(r.getDeptId());
        flow.setFlowNo(codeGeneratorService.generate("FIN_FLOW").getPreviewCode());
        flow.setBusinessKey("REIMBURSE:PAY:" + r.getId());
        flow.setFlowType(BizEnums.FinFlowType.PAYMENT.getCode());
        flow.setFlowCategory(0);
        flow.setPartnerType(3);
        flow.setPartnerId(r.getApplicantId());
        flow.setPartnerName(r.getApplicantName());
        flow.setSourceType(Constants.FlowSourceType.REIMBURSE);
        flow.setSourceId(r.getId());
        flow.setSourceNo(r.getReimburseNo());
        flow.setBizDate(bizDate);
        flow.setDueDate(bizDate);
        flow.setAmount(r.getAmount());
        flow.setTaxRate(BigDecimal.ZERO);
        flow.setTaxAmount(BigDecimal.ZERO);
        flow.setInvoicedAmount(BigDecimal.ZERO);
        flow.setSettledAmount(r.getAmount());
        flow.setSettleStatus(BizEnums.FinFlowSettleStatus.SETTLED.getCode());
        flow.setAccountId(accountId);
        flow.setPayMethod(payMethod);
        flow.setOperatorId(ctx.userId());
        flow.setSalesmanId(r.getApplicantId());
        flow.setSalesmanName(r.getApplicantName());
        flow.setStatus(BizEnums.FinFlowStatus.AUDITED.getCode());
        flow.setRemark(truncate("报账单报销付款：" + r.getReimburseNo()
                + (StringUtils.hasText(remark) ? "；" + remark.trim() : ""), 200));
        return flow;
    }

    private void saveRelations(Long reimburseId, List<FinReimburseRelationRequest> requests) {
        relationMapper.delete(new LambdaQueryWrapper<FinReimburseRelation>()
                .eq(FinReimburseRelation::getReimburseId, reimburseId));
        if (requests == null || requests.isEmpty()) return;
        Set<String> seen = new HashSet<>();
        for (FinReimburseRelationRequest request : requests) {
            if (request == null || request.getRelatedType() == null || request.getRelatedId() == null) continue;
            if (request.getRelatedType() < 1 || request.getRelatedType() > 3) {
                throw new BusinessValidationException("关联单据类型不合法");
            }
            String key = request.getRelatedType() + ":" + request.getRelatedId();
            if (!seen.add(key)) continue;
            FinReimburseRelationOption option = mapper.findRelationOption(request.getRelatedType(), request.getRelatedId());
            if (option == null) throw new BusinessValidationException("关联单据不存在或已删除");
            FinReimburseRelation relation = new FinReimburseRelation();
            relation.setReimburseId(reimburseId);
            relation.setRelatedType(option.getRelatedType());
            relation.setRelatedId(option.getId());
            relation.setRelatedNo(option.getCode());
            relation.setRelatedName(option.getName());
            relationMapper.insert(relation);
        }
    }

    /** 列表批量回填关联单据、附件数与待审批节点，避免逐行查询造成 N+1。 */
    private void fillListDataBatch(List<FinReimburse> rows, CurrentUser ctx) {
        if (rows == null || rows.isEmpty()) return;
        List<Long> ids = rows.stream().map(FinReimburse::getId).filter(Objects::nonNull).distinct().toList();
        Map<Long, List<FinReimburseRelation>> relationMap = relationMapper.selectList(
                        new LambdaQueryWrapper<FinReimburseRelation>()
                                .in(FinReimburseRelation::getReimburseId, ids)
                                .orderByAsc(FinReimburseRelation::getId))
                .stream().collect(Collectors.groupingBy(FinReimburseRelation::getReimburseId));
        Map<Long, Integer> attachCountMap = new HashMap<>();
        attachMapper.countByBizIds(Constants.BizType.REIMBURSE, ids).forEach(item -> {
            Long bizId = toLong(mapValue(item, "bizId", "biz_id"));
            Object cnt = mapValue(item, "cnt", "cnt");
            if (bizId != null) attachCountMap.put(bizId, cnt == null ? 0 : ((Number) cnt).intValue());
        });
        List<Long> pendingIds = rows.stream()
                .filter(row -> BizEnums.ReimburseStatus.WAIT_APPROVE.matches(row.getStatus()) && row.getFlowId() != null)
                .map(FinReimburse::getId).filter(Objects::nonNull).distinct().toList();
        Map<String, FinReimburseApproval> pendingMap = new HashMap<>();
        if (!pendingIds.isEmpty()) {
            approvalMapper.selectList(new QueryWrapper<FinReimburseApproval>()
                            .in("reimburse_id", pendingIds)
                            .eq("status", BizEnums.ApprovalNodeStatus.PENDING.getCode())
                            .eq("is_del", 0))
                    .forEach(node -> pendingMap.put(node.getReimburseId() + ":" + node.getSeqNo(), node));
        }
        for (FinReimburse row : rows) {
            List<FinReimburseRelation> relations = relationMap.getOrDefault(row.getId(), new ArrayList<>());
            row.setRelations(relations);
            row.setRelationSummary(relations.stream().map(FinReimburseRelation::getRelatedNo)
                    .filter(StringUtils::hasText).collect(Collectors.joining("、")));
            row.setAttachCount(attachCountMap.getOrDefault(row.getId(), 0));
            FinReimburseApproval pending = BizEnums.ReimburseStatus.WAIT_APPROVE.matches(row.getStatus())
                    && row.getFlowId() != null ? pendingMap.get(row.getId() + ":" + row.getCurrentSeq()) : null;
            fillFlags(row, ctx, pending);
        }
    }

    /** 兼容 Map 查询结果在不同驱动下返回的列名大小写/下划线形式。 */
    private Object mapValue(Map<String, Object> map, String camelKey, String snakeKey) {
        if (map == null) return null;
        Object value = map.get(camelKey);
        if (value != null) return value;
        value = map.get(snakeKey);
        if (value != null) return value;
        for (Map.Entry<String, Object> entry : map.entrySet()) {
            if (entry.getKey() != null && (entry.getKey().equalsIgnoreCase(camelKey)
                    || entry.getKey().equalsIgnoreCase(snakeKey))) {
                return entry.getValue();
            }
        }
        return null;
    }

    private Long toLong(Object value) {
        if (value == null) return null;
        return value instanceof Number number ? number.longValue() : Long.parseLong(value.toString());
    }

    private void fillDetailData(FinReimburse row, CurrentUser ctx) {
        row.setRelations(listRelations(row.getId()));
        row.setRelationSummary(row.getRelations().stream().map(FinReimburseRelation::getRelatedNo)
                .filter(StringUtils::hasText).collect(Collectors.joining("、")));
        row.setAttachments(attachMapper.listByBiz(Constants.BizType.REIMBURSE, row.getId()));
        row.setLogs(logMapper.selectList(new QueryWrapper<FinReimburseLog>()
                .eq("reimburse_id", row.getId()).orderByAsc("acted_at", "log_id")));
        row.setApprovals(listApprovals(row.getId()));
        row.setReassignLogs(approvalRuntime.listReassignLogs(ApprovalBizTypes.REIMBURSE, row.getId()));
        row.setAttachCount(row.getAttachments().size());
        fillFlags(row, ctx);
        fillPaymentFlowNo(row);
    }

    /** 回填报账单已生成的付款流水单号（无流水时为空），供页面展示与跳转流水明细。 */
    private void fillPaymentFlowNo(FinReimburse row) {
        if (row.getPaymentFlowId() == null) return;
        FinFlow flow = flowMapper.selectById(row.getPaymentFlowId());
        row.setPaymentFlowNo(flow == null || flow.getIsDel() == 1 ? null : flow.getFlowNo());
    }

    /** 列表批量回填付款流水单号，避免逐行查询。 */
    private void fillPaymentFlowNoBatch(List<FinReimburse> rows) {
        List<Long> flowIds = rows.stream().map(FinReimburse::getPaymentFlowId)
                .filter(Objects::nonNull).distinct().toList();
        if (flowIds.isEmpty()) return;
        Map<Long, String> flowNoMap = flowMapper.selectBatchIds(flowIds).stream()
                .filter(flow -> flow.getFlowNo() != null && !Objects.equals(flow.getIsDel(), 1))
                .collect(Collectors.toMap(FinFlow::getId, FinFlow::getFlowNo, (a, b) -> a));
        rows.forEach(row -> row.setPaymentFlowNo(flowNoMap.get(row.getPaymentFlowId())));
    }

    private void fillFlags(FinReimburse row, CurrentUser ctx) {
        FinReimburseApproval pending = BizEnums.ReimburseStatus.WAIT_APPROVE.matches(row.getStatus())
                && row.getFlowId() != null ? pendingApproval(row.getId(), row.getCurrentSeq()) : null;
        fillFlags(row, ctx, pending);
    }

    private void fillFlags(FinReimburse row, CurrentUser ctx, FinReimburseApproval pending) {
        boolean owner = Objects.equals(row.getApplicantId(), ctx.userId());
        boolean editable = owner && (BizEnums.ReimburseStatus.INITIAL.matches(row.getStatus())
                || BizEnums.ReimburseStatus.REJECTED.matches(row.getStatus()));
        row.setCanEdit(editable);
        row.setCanDelete(editable);
        row.setCanSubmit(editable);
        row.setCurrentApproverId(null);
        row.setCurrentApproverName(null);
        boolean approver = false;
        if (BizEnums.ReimburseStatus.WAIT_APPROVE.matches(row.getStatus())) {
            if (row.getFlowId() != null) {
                if (pending != null) {
                    boolean staffNode = Objects.equals(pending.getAssignType(), BizEnums.ApprovalAssignMode.STAFF.getCode());
                    row.setCurrentApproverId(staffNode ? pending.getStaffId() : null);
                    row.setCurrentApproverName(staffNode ? pending.getStaffName() : pending.getRoleName());
                    approver = isApprover(pending, ctx);
                }
            } else {
                // 旧固定流程历史单据：上级审核人审核。
                approver = Objects.equals(row.getSupervisorId(), ctx.userId());
            }
        } else if (row.getFlowId() == null && BizEnums.ReimburseStatus.WAIT_FINANCE.matches(row.getStatus())) {
            approver = ctx.financeManager();
        }
        row.setCanApprove(approver);
        row.setCanReject(approver);
        row.setCanReimburse(BizEnums.ReimburseStatus.APPROVED.matches(row.getStatus()) && ctx.financeManager());
        row.setCanReassign(ctx.allData() && BizEnums.ReimburseStatus.WAIT_APPROVE.matches(row.getStatus())
                && row.getFlowId() != null);
        row.setCanViewAttachments(true);
    }

    private List<FinReimburseRelation> listRelations(Long id) {
        return relationMapper.selectList(new LambdaQueryWrapper<FinReimburseRelation>()
                .eq(FinReimburseRelation::getReimburseId, id)
                .orderByAsc(FinReimburseRelation::getId));
    }

    /** 按顺序查询报账单的审批节点记录。 */
    private List<FinReimburseApproval> listApprovals(Long reimburseId) {
        return approvalRuntime.listNodes(approvalStore, reimburseId);
    }

    /** 查询当前待审批节点记录。 */
    private FinReimburseApproval pendingApproval(Long reimburseId, Integer seqNo) {
        return approvalRuntime.pending(approvalStore, reimburseId, seqNo);
    }

    /** 判断当前用户是否为某审批节点的可审批人：按人员匹配本人，按角色匹配有效角色；管理员/老板不兜底，避免越权审批。 */
    private boolean isApprover(FinReimburseApproval node, CurrentUser ctx) {
        return approvalRuntime.isApprover(node, ctx.userId(), ctx.roleIds());
    }

    private boolean visibleTo(FinReimburse row, CurrentUser ctx) {
        if (ctx.allData()) return true;
        if (Objects.equals(row.getApplicantId(), ctx.userId())) return true;
        if (row.getFlowId() != null) {
            if (listApprovals(row.getId()).stream().anyMatch(node -> isApprover(node, ctx))) return true;
        } else {
            if (Objects.equals(row.getSupervisorId(), ctx.userId())
                    || Objects.equals(row.getFinanceReviewerId(), ctx.userId())) return true;
        }
        return ctx.financeManager() && row.getStatus() != null
                && row.getStatus() >= BizEnums.ReimburseStatus.WAIT_FINANCE.getCode();
    }

    private FinReimburse requireVisible(Long id, CurrentUser ctx) {
        FinReimburse row = mapper.selectById(id);
        if (row == null) throw new BusinessValidationException("报账单不存在");
        if (!visibleTo(row, ctx)) throw new ForbiddenException("无权查看该报账单");
        return row;
    }

    private FinReimburse requireOwnerEditable(Long id, CurrentUser ctx) {
        FinReimburse row = mapper.selectById(id);
        if (row == null) throw new BusinessValidationException("报账单不存在");
        if (!Objects.equals(row.getApplicantId(), ctx.userId())) {
            throw new ForbiddenException("只有报账人可以操作该报账单");
        }
        if (!BizEnums.ReimburseStatus.INITIAL.matches(row.getStatus())
                && !BizEnums.ReimburseStatus.REJECTED.matches(row.getStatus())) {
            throw new BusinessValidationException("当前状态不能编辑、上传附件或删除");
        }
        return row;
    }

    private void validateSaveRequest(FinReimburseSaveRequest request) {
        if (request == null) throw new BusinessValidationException("报账单内容不能为空");
        if (request.getReimburseType() == null) throw new BusinessValidationException("请选择报销类型");
        if (request.getAmount() == null || request.getAmount().signum() <= 0) {
            throw new BusinessValidationException("报销金额必须大于0");
        }
        if (!StringUtils.hasText(request.getItem())) throw new BusinessValidationException("请填写报销事项");
        if (!StringUtils.hasText(request.getReason())) throw new BusinessValidationException("请填写报销事由");
        if (request.getFlowId() == null) {
            Long companyId = com.chengtai.fashionmgmt.module.auth.context.CompanyContext.currentWriteCompanyId();
            Long enabledCount = companyId == null || companyId <= 0 ? 0L : approvalFlowMapper.selectCount(new QueryWrapper<SysApprovalFlow>()
                    .eq("company_id", companyId)
                    .eq("biz_type_code", ApprovalBizTypes.REIMBURSE)
                    .eq("status", BizEnums.ApprovalFlowStatus.ENABLED.getCode())
                    .eq("is_del", 0));
            if (enabledCount == null || enabledCount == 0L) {
                throw new BusinessValidationException("当前公司未配置报账审批流，请先在基础信息管理 → 审批流配置中配置并启用");
            }
            throw new BusinessValidationException("请选择审批流");
        }
    }

    /** 校验审批流可用于报账：必须存在、已启动、使用类型为报账、属于当前公司，且有审批节点。 */
    private SysApprovalFlow requireUsableFlow(Long flowId) {
        if (flowId == null) throw new BusinessValidationException("请选择审批流");
        SysApprovalFlow flow = approvalFlowMapper.selectById(flowId);
        if (flow == null) throw new BusinessValidationException("审批流不存在或已删除");
        if (!ApprovalBizTypes.matches(flow.getBizTypeCode(), flow.getFlowType(), ApprovalBizTypes.REIMBURSE)) {
            throw new BusinessValidationException("报账单只能选择使用类型为“报账”的审批流");
        }
        if (!BizEnums.ApprovalFlowStatus.ENABLED.matches(flow.getStatus())) {
            throw new BusinessValidationException("审批流【" + flow.getFlowName() + "】未启用，请选择已启动的报账审批流");
        }
        Long writeCompanyId = com.chengtai.fashionmgmt.module.auth.context.CompanyContext.currentWriteCompanyId();
        if (writeCompanyId != null && writeCompanyId > 0
                && flow.getCompanyId() != null && !writeCompanyId.equals(flow.getCompanyId())) {
            throw new BusinessValidationException("只能选择本公司的报账审批流，请重新选择");
        }
        if (listFlowNodes(flowId).isEmpty()) {
            throw new BusinessValidationException("审批流【" + flow.getFlowName() + "】未配置审批节点，请先配置");
        }
        return flow;
    }

    private List<SysApprovalFlowNode> listFlowNodes(Long flowId) {
        return approvalFlowNodeMapper.selectList(new QueryWrapper<SysApprovalFlowNode>()
                .eq("flow_id", flowId).eq("is_del", 0)
                .orderByAsc("seq_no", "node_id"));
    }

    private void requireFinanceManager(CurrentUser ctx) {
        if (!ctx.financeManager()) throw new ForbiddenException("只有财务主管可以进行终审或确认报销");
    }

    private void requireSupervisor(FinReimburse row, CurrentUser ctx) {
        if (!Objects.equals(row.getSupervisorId(), ctx.userId())) {
            throw new ForbiddenException("只有指定的上级审核人可以审核该报账单");
        }
    }

    /** 校验当前用户是否为当前节点审批人，并返回待审批节点记录。 */
    private FinReimburseApproval requirePendingApproval(FinReimburse row, CurrentUser ctx) {
        return approvalRuntime.requirePending(approvalStore, row.getId(), row.getCurrentSeq(),
                ctx.userId(), ctx.roleIds());
    }

    private void updateExpected(Long id, int expectedStatus, LambdaUpdateWrapper<FinReimburse> update) {
        update.eq(FinReimburse::getId, id).eq(FinReimburse::getStatus, expectedStatus).eq(FinReimburse::getIsDel, 0);
        if (mapper.update(null, update) != 1) {
            throw new BusinessValidationException("报账单状态已变更，请刷新后重试");
        }
    }

    private void refreshAttachCount(Long id) {
        int count = attachMapper.countByBiz(Constants.BizType.REIMBURSE, id);
        LambdaUpdateWrapper<FinReimburse> update = new LambdaUpdateWrapper<>();
        update.eq(FinReimburse::getId, id).set(FinReimburse::getAttachCount, count);
        mapper.update(null, update);
    }

    private void writeLog(Long reimburseId, String action, Integer fromStatus, Integer toStatus,
                          CurrentUser ctx, String operatorRole, String opinion) {
        FinReimburseLog logRow = new FinReimburseLog();
        logRow.setReimburseId(reimburseId);
        logRow.setActionCode(action);
        logRow.setFromStatus(fromStatus);
        logRow.setToStatus(toStatus);
        logRow.setOperatorId(ctx.userId());
        logRow.setOperatorName(ctx.userName());
        logRow.setOperatorRole(operatorRole);
        logRow.setOpinion(opinion);
        logRow.setActedAt(nowText());
        logMapper.insert(logRow);
    }

    private String fileExt(String ext, String fileName) {
        if (StringUtils.hasText(ext)) return ext.trim().toLowerCase();
        if (fileName != null) {
            int dot = fileName.lastIndexOf('.');
            if (dot >= 0 && dot < fileName.length() - 1) return fileName.substring(dot + 1).toLowerCase();
        }
        return null;
    }

    private String nowText() {
        return LocalDateTime.now().format(DATE_TIME);
    }

    private String truncate(String value, int max) {
        return value != null && value.length() > max ? value.substring(0, max) : value;
    }

    private CurrentUser context() {
        LoginUserContext.LoginUser user = LoginUserContext.get();
        if (user == null || user.id() == null) {
            throw new BusinessValidationException("登录状态已失效，请重新登录");
        }
        CtStaff staff = staffMapper.selectById(user.id());
        if (staff == null) throw new BusinessValidationException("当前账号未关联员工档案");
        List<CtRole> roles = authorizationService.effectiveRoles(user.id());
        Set<String> codes = roles.stream().map(CtRole::getRoleCode).collect(Collectors.toSet());
        Set<Long> roleIds = roles.stream().map(CtRole::getId).collect(Collectors.toSet());
        boolean allData = codes.contains(Constants.RoleCode.ADMIN) || codes.contains(Constants.RoleCode.BOSS);
        boolean financeManager = allData || codes.contains(Constants.RoleCode.FINANCE_MANAGER);
        return new CurrentUser(user.id(), staff.getStaffName(), staff, allData, financeManager, roleIds);
    }

    private record CurrentUser(Long userId, String userName, CtStaff staff,
                               boolean allData, boolean financeManager, Set<Long> roleIds) {
    }

    /** 分页查询当前用户可见的报账单。 */
    public IPage<FinReimburse> pageReimbursements(FinReimburseQuery query) {
        CurrentUser ctx = context();
        FinReimburseQuery normalized = query == null ? new FinReimburseQuery() : query;
        if (normalized.getCurrent() < 1) normalized.setCurrent(1);
        if (normalized.getSize() < 1) normalized.setSize(10);
        if (normalized.getSize() > 200) normalized.setSize(200);
        List<Long> roleIds = new ArrayList<>(ctx.roleIds());
        IPage<FinReimburse> result = mapper.pageReimbursements(new Page<>(normalized.getCurrent(), normalized.getSize()),
                normalized, ctx.userId(), ctx.financeManager(), ctx.allData(), roleIds);
        fillListDataBatch(result.getRecords(), ctx);
        fillPaymentFlowNoBatch(result.getRecords());
        log.info("[REIMBURSE][PAGE][OUT] userId={} total={} records={}", ctx.userId(), result.getTotal(), result.getRecords().size());
        return result;
    }

    /** 查询报账详情和审批时间线。 */
    public FinReimburse detail(Long id) {
        CurrentUser ctx = context();
        FinReimburse row = requireVisible(id, ctx);
        fillDetailData(row, ctx);
        return row;
    }

    /**
     * 查询报账单付款流水明细。
     * 通过报账可见性校验（requireVisible）返回付款流水与账户名称快照，
     * 避免报账页面查看流水时反向依赖资金流水页/公共账户页权限。
     */
    public FinPaymentFlowDetail paymentFlow(Long id) {
        CurrentUser ctx = context();
        FinReimburse row = requireVisible(id, ctx);
        if (row.getPaymentFlowId() == null) throw new BusinessValidationException("该报账单尚未生成付款流水");
        FinFlow flow = flowMapper.selectById(row.getPaymentFlowId());
        if (flow == null || Objects.equals(flow.getIsDel(), 1)) {
            throw new BusinessValidationException("付款流水不存在或已删除");
        }
        FinPaymentFlowDetail detail = new FinPaymentFlowDetail();
        detail.setFlow(flow);
        detail.setAccountName(companyAccountService.accountName(flow.getAccountId()));
        log.info("[REIMBURSE][PAYMENT_FLOW][OUT] id={} flowId={} flowNo={} accountId={}",
                id, flow.getId(), flow.getFlowNo(), flow.getAccountId());
        return detail;
    }

    /** 递交审核：初始或已驳回状态调用，按所选审批流节点生成审批记录并从第一个节点开始。 */
    @Transactional
    public FinReimburse submit(Long id) {
        CurrentUser ctx = context();
        FinReimburse existing = requireOwnerEditable(id, ctx);
        if (attachMapper.countByBiz(Constants.BizType.REIMBURSE, id) == 0) {
            throw new BusinessValidationException("请至少上传一张发票或账单附件后再递交审核");
        }
        if (existing.getFlowId() == null) throw new BusinessValidationException("请先选择审批流后再递交审核");
        SysApprovalFlow flow = requireUsableFlow(existing.getFlowId());
        List<SysApprovalFlowNode> nodes = listFlowNodes(flow.getId());
        if (nodes.isEmpty()) throw new BusinessValidationException("审批流未配置审批节点，请先配置");

        // 重新递交时按当前审批流重新生成节点记录，旧记录逻辑删除保留追溯。
        approvalRuntime.createSnapshots(approvalStore, id, flow, nodes, ctx.userId());
        SysApprovalFlowNode first = nodes.get(0);
        int from = existing.getStatus();
        LambdaUpdateWrapper<FinReimburse> update = new LambdaUpdateWrapper<>();
        update.set(FinReimburse::getStatus, BizEnums.ReimburseStatus.WAIT_APPROVE.getCode())
                .set(FinReimburse::getFlowName, flow.getFlowName())
                .set(FinReimburse::getCurrentSeq, first.getSeqNo())
                .set(FinReimburse::getCurrentNodeName, first.getNodeName())
                .set(FinReimburse::getSubmitTime, nowText())
                .set(FinReimburse::getRejectStage, null)
                .set(FinReimburse::getRejectReason, null)
                .set(FinReimburse::getRejectBy, null)
                .set(FinReimburse::getRejectTime, null)
                .set(FinReimburse::getSupervisorAuditTime, null)
                .set(FinReimburse::getFinanceReviewerId, null)
                .set(FinReimburse::getFinanceReviewerName, null)
                .set(FinReimburse::getFinanceAuditTime, null);
        updateExpected(id, from, update);
        writeLog(id, ACTION_SUBMIT, from, BizEnums.ReimburseStatus.WAIT_APPROVE.getCode(), ctx, ROLE_APPLICANT,
                "递交审核，审批流：" + flow.getFlowName() + "（共" + nodes.size() + "个节点）");
        log.info("[REIMBURSE][SUBMIT][OUT] id={} flowId={} nodes={}", id, flow.getId(), nodes.size());
        return detail(id);
    }

    /** 审核通过：审批流单据按当前节点审批，节点全部通过后报账单变为审核通过；旧固定流程单据走兼容分支。 */
    @Transactional
    public FinReimburse approve(Long id) {
        CurrentUser ctx = context();
        FinReimburse existing = requireVisible(id, ctx);
        if (existing.getFlowId() == null) return legacyApprove(existing, ctx);
        int from = existing.getStatus();
        if (!BizEnums.ReimburseStatus.WAIT_APPROVE.matches(from)) {
            throw new BusinessValidationException("当前状态不能执行审核通过");
        }
        FinReimburseApproval current = requirePendingApproval(existing, ctx);
        String now = nowText();
        approvalRuntime.approve(approvalStore, current, ctx.userId(), ctx.userName(), now);
        FinReimburseApproval next = approvalRuntime.nextPending(approvalStore, id, current.getSeqNo());
        if (next != null) {
            LambdaUpdateWrapper<FinReimburse> update = new LambdaUpdateWrapper<>();
            update.set(FinReimburse::getCurrentSeq, next.getSeqNo())
                    .set(FinReimburse::getCurrentNodeName, next.getNodeName());
            updateExpected(id, from, update);
            writeLog(id, ACTION_APPROVE, from, from, ctx, ROLE_APPROVER,
                    "节点【" + current.getNodeName() + "】审核通过，流转至【" + next.getNodeName() + "】");
            log.info("[REIMBURSE][APPROVE][OUT] id={} node={} next={}", id, current.getNodeName(), next.getNodeName());
        } else {
            LambdaUpdateWrapper<FinReimburse> update = new LambdaUpdateWrapper<>();
            update.set(FinReimburse::getStatus, BizEnums.ReimburseStatus.APPROVED.getCode())
                    .set(FinReimburse::getFinanceReviewerId, ctx.userId())
                    .set(FinReimburse::getFinanceReviewerName, ctx.userName())
                    .set(FinReimburse::getFinanceAuditTime, now);
            updateExpected(id, from, update);
            writeLog(id, ACTION_APPROVE, from, BizEnums.ReimburseStatus.APPROVED.getCode(), ctx, ROLE_APPROVER,
                    "节点【" + current.getNodeName() + "】审核通过，审批流程完成");
            log.info("[REIMBURSE][APPROVE][OUT] id={} node={} final=APPROVED", id, current.getNodeName());
        }
        return detail(id);
    }

    /** 驳回：审批流单据由当前节点审批人驳回，退回报账人修改后重新递交（重新从第一个节点开始）。 */
    @Transactional
    public FinReimburse reject(Long id, FinReimburseRejectRequest request) {
        CurrentUser ctx = context();
        if (request == null || !StringUtils.hasText(request.getReason())) {
            throw new BusinessValidationException("请填写驳回原因");
        }
        String reason = request.getReason().trim();
        if (reason.length() > 500) throw new BusinessValidationException("驳回原因不能超过500字");
        FinReimburse existing = requireVisible(id, ctx);
        if (existing.getFlowId() == null) return legacyReject(existing, ctx, reason);
        int from = existing.getStatus();
        if (!BizEnums.ReimburseStatus.WAIT_APPROVE.matches(from)) {
            throw new BusinessValidationException("当前状态不能执行驳回");
        }
        FinReimburseApproval current = requirePendingApproval(existing, ctx);
        String now = nowText();
        // 当前节点驳回，并关闭后续待审批节点，避免审批进度中后续节点继续显示“待审批”
        approvalRuntime.reject(approvalStore, id, current, ctx.userId(), ctx.userName(), now, reason);
        LambdaUpdateWrapper<FinReimburse> update = new LambdaUpdateWrapper<>();
        update.set(FinReimburse::getStatus, BizEnums.ReimburseStatus.REJECTED.getCode())
                .set(FinReimburse::getRejectStage, current.getSeqNo())
                .set(FinReimburse::getRejectReason, reason)
                .set(FinReimburse::getRejectBy, ctx.userId())
                .set(FinReimburse::getRejectTime, now);
        updateExpected(id, from, update);
        writeLog(id, ACTION_REJECT, from, BizEnums.ReimburseStatus.REJECTED.getCode(), ctx, ROLE_APPROVER,
                "节点【" + current.getNodeName() + "】驳回：" + reason);
        log.info("[REIMBURSE][REJECT][OUT] id={} node={}", id, current.getNodeName());
        return detail(id);
    }

    /** 管理员改派当前待审批节点给指定人员：仅调整当前单据在途节点，不改审批流配置。 */
    @Transactional
    public FinReimburse reassign(Long id, ApprovalReassignRequest request) {
        CurrentUser ctx = context();
        if (!ctx.allData()) throw new ForbiddenException("只有管理员可以改派审批人");
        if (request == null || request.getStaffId() == null) {
            throw new BusinessValidationException("请选择改派后的审批人");
        }
        String remark = request.getRemark() == null ? null : request.getRemark().trim();
        if (remark != null && remark.length() > 500) throw new BusinessValidationException("改派原因不能超过500字");
        FinReimburse existing = requireVisible(id, ctx);
        if (existing.getFlowId() == null) throw new BusinessValidationException("旧固定流程单据不支持改派");
        if (!BizEnums.ReimburseStatus.WAIT_APPROVE.matches(existing.getStatus())) {
            throw new BusinessValidationException("只有审批中的报账单可以改派");
        }
        CtStaff staff = staffMapper.selectById(request.getStaffId());
        if (staff == null || (!Objects.equals(staff.getStatus(), 1) && !Objects.equals(staff.getStatus(), 2))) {
            throw new BusinessValidationException("改派人员不存在或已停用");
        }
        FinReimburseApproval current = approvalRuntime.pending(approvalStore, id, existing.getCurrentSeq());
        if (current == null) throw new BusinessValidationException("当前审批节点不存在或已审批完成，请刷新后重试");
        if (Objects.equals(current.getAssignType(), BizEnums.ApprovalAssignMode.STAFF.getCode())
                && Objects.equals(current.getStaffId(), staff.getId())) {
            throw new BusinessValidationException("该人员已是当前审批人，无需改派");
        }
        String oldApprover = approvalRuntime.approverDisplay(current);
        approvalRuntime.reassign(approvalStore, id, existing.getCurrentSeq(), staff.getId(), staff.getStaffName(),
                ctx.userId(), ctx.userName(), remark);
        writeLog(id, ACTION_REASSIGN, existing.getStatus(), existing.getStatus(), ctx, "ADMIN",
                "管理员改派当前审批节点【" + current.getNodeName() + "】：" + oldApprover + " → " + staff.getStaffName()
                        + (StringUtils.hasText(remark) ? "，原因：" + remark : ""));
        log.info("[REIMBURSE][REASSIGN][OUT] id={} node={} old={} new={} newId={}",
                id, current.getNodeName(), oldApprover, staff.getStaffName(), staff.getId());
        return detail(id);
    }

    /** 旧固定流程（流程ID为空）审核兼容：上级审核→财务主管终审。 */
    private FinReimburse legacyApprove(FinReimburse existing, CurrentUser ctx) {
        Long id = existing.getId();
        int from = existing.getStatus();
        if (BizEnums.ReimburseStatus.WAIT_APPROVE.matches(from)) {
            requireSupervisor(existing, ctx);
            LambdaUpdateWrapper<FinReimburse> update = new LambdaUpdateWrapper<>();
            update.set(FinReimburse::getStatus, BizEnums.ReimburseStatus.WAIT_FINANCE.getCode())
                    .set(FinReimburse::getSupervisorAuditTime, nowText());
            updateExpected(id, from, update);
            writeLog(id, ACTION_APPROVE, from, BizEnums.ReimburseStatus.WAIT_FINANCE.getCode(),
                    ctx, ROLE_SUPERVISOR, "上级审核通过");
        } else if (BizEnums.ReimburseStatus.WAIT_FINANCE.matches(from)) {
            requireFinanceManager(ctx);
            LambdaUpdateWrapper<FinReimburse> update = new LambdaUpdateWrapper<>();
            update.set(FinReimburse::getStatus, BizEnums.ReimburseStatus.APPROVED.getCode())
                    .set(FinReimburse::getFinanceReviewerId, ctx.userId())
                    .set(FinReimburse::getFinanceReviewerName, ctx.userName())
                    .set(FinReimburse::getFinanceAuditTime, nowText());
            updateExpected(id, from, update);
            writeLog(id, ACTION_FINANCE_APPROVE, from, BizEnums.ReimburseStatus.APPROVED.getCode(),
                    ctx, ROLE_FINANCE, "财务主管审核通过");
        } else {
            throw new BusinessValidationException("当前状态不能执行审核通过");
        }
        return detail(id);
    }

    /** 旧固定流程（流程ID为空）驳回兼容。 */
    private FinReimburse legacyReject(FinReimburse existing, CurrentUser ctx, String reason) {
        Long id = existing.getId();
        int from = existing.getStatus();
        LambdaUpdateWrapper<FinReimburse> update = new LambdaUpdateWrapper<>();
        update.set(FinReimburse::getStatus, BizEnums.ReimburseStatus.REJECTED.getCode())
                .set(FinReimburse::getRejectReason, reason)
                .set(FinReimburse::getRejectBy, ctx.userId())
                .set(FinReimburse::getRejectTime, nowText());
        if (BizEnums.ReimburseStatus.WAIT_APPROVE.matches(from)) {
            requireSupervisor(existing, ctx);
            update.set(FinReimburse::getRejectStage, BizEnums.ReimburseRejectStage.SUPERVISOR.getCode());
            updateExpected(id, from, update);
            writeLog(id, ACTION_REJECT, from, BizEnums.ReimburseStatus.REJECTED.getCode(),
                    ctx, ROLE_SUPERVISOR, "上级审核驳回：" + reason);
        } else if (BizEnums.ReimburseStatus.WAIT_FINANCE.matches(from)) {
            requireFinanceManager(ctx);
            update.set(FinReimburse::getRejectStage, BizEnums.ReimburseRejectStage.FINANCE.getCode())
                    .set(FinReimburse::getFinanceReviewerId, ctx.userId())
                    .set(FinReimburse::getFinanceReviewerName, ctx.userName());
            updateExpected(id, from, update);
            writeLog(id, ACTION_REJECT, from, BizEnums.ReimburseStatus.REJECTED.getCode(),
                    ctx, ROLE_FINANCE, "财务审核驳回：" + reason);
        } else {
            throw new BusinessValidationException("当前状态不能执行驳回");
        }
        return detail(id);
    }
}
