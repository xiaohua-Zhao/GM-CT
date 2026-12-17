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
import com.chengtai.fashionmgmt.common.enums.BizEnums;
import com.chengtai.fashionmgmt.module.auth.context.LoginUserContext;
import com.chengtai.fashionmgmt.module.auth.security.AuthorizationService;
import com.chengtai.fashionmgmt.module.ct.entity.CtDept;
import com.chengtai.fashionmgmt.module.ct.entity.CtRole;
import com.chengtai.fashionmgmt.module.ct.entity.CtStaff;
import com.chengtai.fashionmgmt.module.ct.mapper.CtDeptMapper;
import com.chengtai.fashionmgmt.module.ct.mapper.CtStaffMapper;
import com.chengtai.fashionmgmt.module.fin.dto.FinReimburseAttachmentRequest;
import com.chengtai.fashionmgmt.module.fin.dto.FinReimburseInitResponse;
import com.chengtai.fashionmgmt.module.fin.dto.FinReimbursePaymentRequest;
import com.chengtai.fashionmgmt.module.fin.dto.FinReimburseQuery;
import com.chengtai.fashionmgmt.module.fin.dto.FinReimburseRejectRequest;
import com.chengtai.fashionmgmt.module.fin.dto.FinReimburseRelationOption;
import com.chengtai.fashionmgmt.module.fin.dto.FinReimburseRelationRequest;
import com.chengtai.fashionmgmt.module.fin.dto.FinReimburseSaveRequest;
import com.chengtai.fashionmgmt.module.fin.dto.FinReimburseStaffOption;
import com.chengtai.fashionmgmt.module.fin.entity.FinFlow;
import com.chengtai.fashionmgmt.module.fin.entity.FinReimburse;
import com.chengtai.fashionmgmt.module.fin.entity.FinReimburseLog;
import com.chengtai.fashionmgmt.module.fin.entity.FinReimburseRelation;
import com.chengtai.fashionmgmt.module.fin.mapper.FinFlowMapper;
import com.chengtai.fashionmgmt.module.fin.mapper.FinReimburseLogMapper;
import com.chengtai.fashionmgmt.module.fin.mapper.FinReimburseMapper;
import com.chengtai.fashionmgmt.module.fin.mapper.FinReimburseRelationMapper;
import com.chengtai.fashionmgmt.module.sys.entity.SysAttach;
import com.chengtai.fashionmgmt.module.sys.entity.SysConfigDefine;
import com.chengtai.fashionmgmt.module.sys.entity.SysConfigValue;
import com.chengtai.fashionmgmt.module.sys.mapper.SysAttachMapper;
import com.chengtai.fashionmgmt.module.sys.service.CodeGeneratorService;
import com.chengtai.fashionmgmt.module.sys.service.SysConfigDefineService;
import com.chengtai.fashionmgmt.module.sys.service.SysConfigValueService;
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
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/** 报账单业务服务：申请、多级审核、驳回、附件和报销付款流水。 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FinReimburseService extends AbstractBaseService<FinReimburseMapper, FinReimburse> {
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final String ROLE_APPLICANT = "APPLICANT";
    private static final String ROLE_SUPERVISOR = "SUPERVISOR";
    private static final String ROLE_FINANCE = "FINANCE";
    private static final String ACTION_CREATE = "CREATE";
    private static final String ACTION_EDIT = "EDIT";
    private static final String ACTION_SUBMIT = "SUBMIT";
    private static final String ACTION_APPROVE = "SUPERVISOR_APPROVE";
    private static final String ACTION_FINANCE_APPROVE = "FINANCE_APPROVE";
    private static final String ACTION_REJECT = "REJECT";
    private static final String ACTION_REIMBURSE = "REIMBURSE";
    private static final String ACTION_UPLOAD = "UPLOAD";
    private static final String ACTION_DELETE = "DELETE";
    private static final String CONFIG_MODULE_REIMBURSE = "FIN_REIMBURSE";
    private static final String CONFIG_BIZ_SUPERVISOR = "REIMBURSE_SUPERVISOR";

    private final FinReimburseMapper mapper;
    private final FinReimburseRelationMapper relationMapper;
    private final FinReimburseLogMapper logMapper;
    private final SysAttachMapper attachMapper;
    private final CtStaffMapper staffMapper;
    private final CtDeptMapper deptMapper;
    private final FinFlowMapper flowMapper;
    private final CodeGeneratorService codeGeneratorService;
    private final AuthorizationService authorizationService;
    private final SysConfigDefineService configDefineService;
    private final SysConfigValueService configValueService;

    /** 新建报账单初始化数据。 */
    public FinReimburseInitResponse init() {
        CurrentUser ctx = context();
        CtStaff staff = ctx.staff();
        CtDept dept = staff.getDeptId() == null ? null : deptMapper.selectById(staff.getDeptId());
        CtStaff supervisor = defaultSupervisor(staff, dept);
        FinReimburseInitResponse response = new FinReimburseInitResponse();
        response.setApplicantId(staff.getId());
        response.setApplicantName(staff.getStaffName());
        response.setDeptId(staff.getDeptId());
        response.setDeptName(dept == null ? null : dept.getDeptName());
        response.setSupervisorId(supervisor == null ? null : supervisor.getId());
        response.setSupervisorName(supervisor == null ? null : supervisor.getStaffName());
        return response;
    }

    /** 新建报账单。 */
    @Transactional
    public FinReimburse create(FinReimburseSaveRequest request) {
        CurrentUser ctx = context();
        validateSaveRequest(request);
        CtStaff staff = ctx.staff();
        CtDept dept = staff.getDeptId() == null ? null : deptMapper.selectById(staff.getDeptId());
        CtStaff supervisor = request.getSupervisorId() == null
                ? validateSupervisor(defaultSupervisor(staff, dept), staff.getId())
                : validateSupervisor(request.getSupervisorId(), staff.getId());

        FinReimburse entity = new FinReimburse();
        entity.setDeptId(staff.getDeptId());
        entity.setReimburseNo(codeGeneratorService.generate("FIN_REIMBURSE").getPreviewCode());
        entity.setReimburseType(request.getReimburseType());
        entity.setAmount(request.getAmount());
        entity.setFillDate(StringUtils.hasText(request.getFillDate()) ? request.getFillDate().trim() : LocalDate.now().toString());
        entity.setItem(request.getItem().trim());
        entity.setReason(request.getReason().trim());
        entity.setApplicantId(staff.getId());
        entity.setApplicantName(staff.getStaffName());
        entity.setSupervisorId(supervisor.getId());
        entity.setSupervisorName(supervisor.getStaffName());
        entity.setStatus(BizEnums.ReimburseStatus.INITIAL.getCode());
        entity.setAttachCount(0);
        entity.setRemark(request.getRemark());
        mapper.insert(entity);
        saveRelations(entity.getId(), request.getRelations());
        writeLog(entity.getId(), ACTION_CREATE, null, entity.getStatus(), ctx, ROLE_APPLICANT, "创建报账单");
        log.info("[REIMBURSE][CREATE][OUT] id={} no={} applicant={}", entity.getId(), entity.getReimburseNo(), staff.getId());
        return detail(entity.getId());
    }

    /** 编辑初始或已驳回的报账单。 */
    @Transactional
    public FinReimburse update(Long id, FinReimburseSaveRequest request) {
        CurrentUser ctx = context();
        FinReimburse existing = requireOwnerEditable(id, ctx);
        validateSaveRequest(request);
        CtStaff supervisor = existing.getSupervisorId() == null
                ? validateSupervisor(request.getSupervisorId(), ctx.userId())
                : staffMapper.selectById(existing.getSupervisorId());
        if (BizEnums.ReimburseStatus.REJECTED.matches(existing.getStatus())
                && request.getSupervisorId() != null
                && !Objects.equals(request.getSupervisorId(), existing.getSupervisorId())
                && !ctx.allData()) {
            throw new BusinessValidationException("驳回后不能更换上级审核人，请先由管理员处理");
        }
        if (BizEnums.ReimburseStatus.INITIAL.matches(existing.getStatus()) && request.getSupervisorId() != null) {
            supervisor = validateSupervisor(request.getSupervisorId(), ctx.userId());
        }
        existing.setReimburseType(request.getReimburseType());
        existing.setAmount(request.getAmount());
        existing.setFillDate(StringUtils.hasText(request.getFillDate()) ? request.getFillDate().trim() : existing.getFillDate());
        existing.setItem(request.getItem().trim());
        existing.setReason(request.getReason().trim());
        existing.setSupervisorId(supervisor == null ? null : supervisor.getId());
        existing.setSupervisorName(supervisor == null ? null : supervisor.getStaffName());
        existing.setRemark(request.getRemark());
        mapper.updateById(existing);
        saveRelations(id, request.getRelations());
        writeLog(id, ACTION_EDIT, existing.getStatus(), existing.getStatus(), ctx, ROLE_APPLICANT, "编辑报账单");
        log.info("[REIMBURSE][UPDATE][OUT] id={} status={}", id, existing.getStatus());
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
        int payMethod = request != null && request.getPayMethod() != null ? request.getPayMethod() : 5;
        Long accountId = request == null ? null : request.getAccountId();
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

    /** 报账可选上级审核人：只取公共信息配置中启用的固定审核人。 */
    public List<FinReimburseStaffOption> supervisorOptions(String keyword, boolean excludeSelf) {
        String value = StringUtils.hasText(keyword) ? keyword.trim() : null;
        return configuredSupervisors().stream()
                .filter(staff -> value == null
                        || (staff.getStaffName() != null && staff.getStaffName().contains(value))
                        || (staff.getStaffCode() != null && staff.getStaffCode().contains(value)))
                .map(staff -> {
                    FinReimburseStaffOption option = new FinReimburseStaffOption();
                    option.setId(staff.getId());
                    option.setStaffCode(staff.getStaffCode());
                    option.setStaffName(staff.getStaffName());
                    option.setDeptId(staff.getDeptId());
                    return option;
                }).toList();
    }

    private FinFlow buildPaymentFlow(FinReimburse r, String bizDate, int payMethod, Long accountId,
                                     String remark, CurrentUser ctx) {
        FinFlow flow = new FinFlow();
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

    private void fillListData(FinReimburse row) {
        List<FinReimburseRelation> relations = listRelations(row.getId());
        row.setRelations(relations);
        row.setRelationSummary(relations.stream().map(FinReimburseRelation::getRelatedNo)
                .filter(StringUtils::hasText).collect(Collectors.joining("、")));
        row.setAttachCount(attachMapper.countByBiz(Constants.BizType.REIMBURSE, row.getId()));
        fillFlags(row, context());
    }

    private void fillDetailData(FinReimburse row, CurrentUser ctx) {
        row.setRelations(listRelations(row.getId()));
        row.setRelationSummary(row.getRelations().stream().map(FinReimburseRelation::getRelatedNo)
                .filter(StringUtils::hasText).collect(Collectors.joining("、")));
        row.setAttachments(attachMapper.listByBiz(Constants.BizType.REIMBURSE, row.getId()));
        row.setLogs(logMapper.selectList(new QueryWrapper<FinReimburseLog>()
                .eq("reimburse_id", row.getId()).orderByAsc("acted_at", "log_id")));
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
        boolean owner = Objects.equals(row.getApplicantId(), ctx.userId());
        boolean editable = owner && (BizEnums.ReimburseStatus.INITIAL.matches(row.getStatus())
                || BizEnums.ReimburseStatus.REJECTED.matches(row.getStatus()));
        row.setCanEdit(editable);
        row.setCanDelete(editable);
        row.setCanSubmit(editable);
        boolean supervisor = Objects.equals(row.getSupervisorId(), ctx.userId());
        row.setCanApprove((BizEnums.ReimburseStatus.WAIT_SUPERVISOR.matches(row.getStatus()) && supervisor)
                || (BizEnums.ReimburseStatus.WAIT_FINANCE.matches(row.getStatus()) && ctx.financeManager()));
        row.setCanReject(Boolean.TRUE.equals(row.getCanApprove()));
        row.setCanReimburse(BizEnums.ReimburseStatus.APPROVED.matches(row.getStatus()) && ctx.financeManager());
        row.setCanViewAttachments(true);
    }

    private List<FinReimburseRelation> listRelations(Long id) {
        return relationMapper.selectList(new LambdaQueryWrapper<FinReimburseRelation>()
                .eq(FinReimburseRelation::getReimburseId, id)
                .orderByAsc(FinReimburseRelation::getId));
    }

    private FinReimburse requireVisible(Long id, CurrentUser ctx) {
        FinReimburse row = mapper.selectById(id);
        if (row == null) throw new BusinessValidationException("报账单不存在");
        boolean visible = ctx.allData()
                || Objects.equals(row.getApplicantId(), ctx.userId())
                || Objects.equals(row.getSupervisorId(), ctx.userId())
                || Objects.equals(row.getFinanceReviewerId(), ctx.userId())
                || (ctx.financeManager() && row.getStatus() != null
                && row.getStatus() >= BizEnums.ReimburseStatus.WAIT_FINANCE.getCode());
        if (!visible) throw new ForbiddenException("无权查看该报账单");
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
    }

    private CtStaff defaultSupervisor(CtStaff staff, CtDept dept) {
        List<CtStaff> configured = configuredSupervisors();
        if (staff.getSupervisorId() != null) {
            CtStaff selected = configured.stream().filter(item -> Objects.equals(item.getId(), staff.getSupervisorId()))
                    .findFirst().orElse(null);
            if (selected != null && !Objects.equals(selected.getId(), staff.getId())) return selected;
        }
        if (dept != null && dept.getLeaderStaffId() != null) {
            CtStaff leader = configured.stream().filter(item -> Objects.equals(item.getId(), dept.getLeaderStaffId()))
                    .findFirst().orElse(null);
            if (leader != null && !Objects.equals(leader.getId(), staff.getId())) return leader;
        }
        return configured.stream().filter(item -> !Objects.equals(item.getId(), staff.getId())).findFirst().orElse(null);
    }

    private CtStaff validateSupervisor(Long supervisorId, Long applicantId) {
        if (supervisorId == null) throw new BusinessValidationException("请选择上级审核人");
        return validateSupervisor(staffMapper.selectById(supervisorId), applicantId);
    }

    private CtStaff validateSupervisor(CtStaff supervisor, Long applicantId) {
        if (supervisor == null || !isActive(supervisor)) throw new BusinessValidationException("上级审核人不存在或已停用");
        if (Objects.equals(supervisor.getId(), applicantId)) {
            throw new BusinessValidationException("上级审核人不能是报账人本人");
        }
        if (configuredSupervisors().stream().noneMatch(item -> Objects.equals(item.getId(), supervisor.getId()))) {
            throw new BusinessValidationException("上级审核人不在公共信息配置的报账审核人范围内，请先配置");
        }
        return supervisor;
    }

    private List<CtStaff> configuredSupervisors() {
        SysConfigDefine define = configDefineService.activeDefine(CONFIG_MODULE_REIMBURSE, CONFIG_BIZ_SUPERVISOR);
        if (define == null) return List.of();
        List<CtStaff> result = new ArrayList<>();
        for (SysConfigValue value : configValueService.listEnabled(define.getId())) {
            CtStaff staff = resolveConfiguredStaff(value);
            if (isActive(staff) && result.stream().noneMatch(item -> Objects.equals(item.getId(), staff.getId()))) {
                result.add(staff);
            }
        }
        return result;
    }

    /** 配置值同时支持员工编码、员工ID和员工姓名，兼容手工配置。 */
    private CtStaff resolveConfiguredStaff(SysConfigValue value) {
        String code = value.getSetCode() == null ? null : value.getSetCode().trim();
        if (StringUtils.hasText(code)) {
            CtStaff byCode = staffMapper.selectOne(new QueryWrapper<CtStaff>()
                    .eq("staff_code", code).in("status", 1, 2).eq("is_del", 0).last("LIMIT 1"));
            if (isActive(byCode)) return byCode;
        }
        String raw = value.getSetValue() == null ? null : value.getSetValue().trim();
        if (!StringUtils.hasText(raw)) return null;
        try {
            CtStaff byId = staffMapper.selectById(Long.valueOf(raw));
            if (isActive(byId)) return byId;
        } catch (NumberFormatException ignored) {
            // 不是数字时继续按员工编码、姓名解析。
        }
        CtStaff byStaffCode = staffMapper.selectOne(new QueryWrapper<CtStaff>()
                .eq("staff_code", raw).in("status", 1, 2).eq("is_del", 0).last("LIMIT 1"));
        if (isActive(byStaffCode)) return byStaffCode;
        List<CtStaff> byName = staffMapper.selectList(new QueryWrapper<CtStaff>()
                .eq("staff_name", raw).in("status", 1, 2).eq("is_del", 0).last("LIMIT 2"));
        return byName.size() == 1 ? byName.get(0) : null;
    }

    private boolean isActive(CtStaff staff) {
        return staff != null && (Objects.equals(staff.getStatus(), 1) || Objects.equals(staff.getStatus(), 2));
    }

    private void requireSupervisor(FinReimburse row, CurrentUser ctx) {
        if (!Objects.equals(row.getSupervisorId(), ctx.userId())) {
            throw new ForbiddenException("只有指定的上级审核人可以审核该报账单");
        }
    }

    private void requireFinanceManager(CurrentUser ctx) {
        if (!ctx.financeManager()) throw new ForbiddenException("只有财务主管可以进行财务终审或确认报销");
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
        boolean allData = codes.contains(Constants.RoleCode.ADMIN) || codes.contains(Constants.RoleCode.BOSS);
        boolean financeManager = allData || codes.contains(Constants.RoleCode.FINANCE_MANAGER);
        return new CurrentUser(user.id(), staff.getStaffName(), staff, allData, financeManager);
    }

    private record CurrentUser(Long userId, String userName, CtStaff staff,
                               boolean allData, boolean financeManager) {
    }

    /** 分页查询当前用户可见的报账单。 */
    public IPage<FinReimburse> pageReimbursements(FinReimburseQuery query) {
        CurrentUser ctx = context();
        FinReimburseQuery normalized = query == null ? new FinReimburseQuery() : query;
        if (normalized.getCurrent() < 1) normalized.setCurrent(1);
        if (normalized.getSize() < 1) normalized.setSize(10);
        if (normalized.getSize() > 200) normalized.setSize(200);
        IPage<FinReimburse> result = mapper.pageReimbursements(new Page<>(normalized.getCurrent(), normalized.getSize()),
                normalized, ctx.userId(), ctx.financeManager(), ctx.allData());
        result.getRecords().forEach(this::fillListData);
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

    /** 递交审核：初始或已驳回状态调用。 */
    @Transactional
    public FinReimburse submit(Long id) {
        CurrentUser ctx = context();
        FinReimburse existing = requireOwnerEditable(id, ctx);
        if (attachMapper.countByBiz(Constants.BizType.REIMBURSE, id) == 0) {
            throw new BusinessValidationException("请至少上传一张发票或账单附件后再递交审核");
        }
        validateSupervisor(existing.getSupervisorId(), existing.getApplicantId());
        int from = existing.getStatus();
        LambdaUpdateWrapper<FinReimburse> update = new LambdaUpdateWrapper<>();
        update.set(FinReimburse::getStatus, BizEnums.ReimburseStatus.WAIT_SUPERVISOR.getCode())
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
        writeLog(id, ACTION_SUBMIT, from, BizEnums.ReimburseStatus.WAIT_SUPERVISOR.getCode(),
                ctx, ROLE_APPLICANT, "递交审核");
        return detail(id);
    }

    /** 审核通过：待上级审核时上级通过，待财务审核时财务主管终审通过。 */
    @Transactional
    public FinReimburse approve(Long id) {
        CurrentUser ctx = context();
        FinReimburse existing = requireVisible(id, ctx);
        int from = existing.getStatus();
        if (BizEnums.ReimburseStatus.WAIT_SUPERVISOR.matches(from)) {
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

    /** 驳回：待上级审核或待财务审核时，退回操作人。 */
    @Transactional
    public FinReimburse reject(Long id, FinReimburseRejectRequest request) {
        CurrentUser ctx = context();
        if (request == null || !StringUtils.hasText(request.getReason())) {
            throw new BusinessValidationException("请填写驳回原因");
        }
        String reason = request.getReason().trim();
        if (reason.length() > 500) throw new BusinessValidationException("驳回原因不能超过500字");
        FinReimburse existing = requireVisible(id, ctx);
        int from = existing.getStatus();
        LambdaUpdateWrapper<FinReimburse> update = new LambdaUpdateWrapper<>();
        update.set(FinReimburse::getStatus, BizEnums.ReimburseStatus.REJECTED.getCode())
                .set(FinReimburse::getRejectReason, reason)
                .set(FinReimburse::getRejectBy, ctx.userId())
                .set(FinReimburse::getRejectTime, nowText());
        if (BizEnums.ReimburseStatus.WAIT_SUPERVISOR.matches(from)) {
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
