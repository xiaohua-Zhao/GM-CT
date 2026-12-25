package com.chengtai.fashionmgmt.module.fin.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chengtai.fashionmgmt.common.BusinessValidationException;
import com.chengtai.fashionmgmt.common.Constants;
import com.chengtai.fashionmgmt.common.ForbiddenException;
import com.chengtai.fashionmgmt.common.enums.ApprovalBizTypes;
import com.chengtai.fashionmgmt.common.enums.BizEnums;
import com.chengtai.fashionmgmt.module.approval.dto.ApprovalReassignRequest;
import com.chengtai.fashionmgmt.module.approval.service.ApprovalRuntimeService;
import com.chengtai.fashionmgmt.module.auth.context.CompanyContext;
import com.chengtai.fashionmgmt.module.auth.context.LoginUserContext;
import com.chengtai.fashionmgmt.module.auth.security.AuthorizationService;
import com.chengtai.fashionmgmt.module.ct.entity.CtDept;
import com.chengtai.fashionmgmt.module.ct.entity.CtRole;
import com.chengtai.fashionmgmt.module.ct.entity.CtStaff;
import com.chengtai.fashionmgmt.module.ct.mapper.CtDeptMapper;
import com.chengtai.fashionmgmt.module.ct.mapper.CtStaffMapper;
import com.chengtai.fashionmgmt.module.ct.service.CompanyService;
import com.chengtai.fashionmgmt.module.fin.dto.FinAccountFlowPage;
import com.chengtai.fashionmgmt.module.fin.dto.FinAccountTransferRejectRequest;
import com.chengtai.fashionmgmt.module.fin.dto.FinAccountTransferRequest;
import com.chengtai.fashionmgmt.module.fin.dto.FinApprovalFlowOption;
import com.chengtai.fashionmgmt.module.fin.dto.FinCompanyAccountOption;
import com.chengtai.fashionmgmt.module.fin.dto.FinCompanyAccountRequest;
import com.chengtai.fashionmgmt.module.fin.dto.FinCompanyAccountStat;
import com.chengtai.fashionmgmt.module.fin.dto.FinManagerOption;
import com.chengtai.fashionmgmt.module.fin.entity.FinAccountTransfer;
import com.chengtai.fashionmgmt.module.fin.entity.FinAccountTransferApproval;
import com.chengtai.fashionmgmt.module.fin.entity.FinFlow;
import com.chengtai.fashionmgmt.module.fin.mapper.FinAccountTransferMapper;
import com.chengtai.fashionmgmt.module.fin.mapper.FinFlowMapper;
import com.chengtai.fashionmgmt.module.sys.entity.SysApprovalFlow;
import com.chengtai.fashionmgmt.module.sys.entity.SysApprovalFlowNode;
import com.chengtai.fashionmgmt.module.sys.entity.SysBank;
import com.chengtai.fashionmgmt.module.sys.mapper.SysApprovalFlowMapper;
import com.chengtai.fashionmgmt.module.sys.mapper.SysApprovalFlowNodeMapper;
import com.chengtai.fashionmgmt.module.sys.mapper.SysBankMapper;
import com.chengtai.fashionmgmt.module.sys.service.CodeGeneratorService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** 公司内部账户业务服务：账户维护、余额与月度统计、账户流水、账户资金调度及调度审批。 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FinCompanyAccountService {
    private static final int OWNER_COMPANY = 3;
    private static final long OWNER_ID_COMPANY = 0L;
    private static final int FORM_BANK = 1;
    private static final int FORM_VIRTUAL = 2;
    private static final int TYPE_BANK = 1;
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final int TRANSFER_PENDING = 0;
    private static final int TRANSFER_DONE = 1;
    private static final int TRANSFER_REJECTED = 2;
    private static final int TRANSFER_CANCELED = 3;

    private final SysBankMapper bankMapper;
    private final FinFlowMapper flowMapper;
    private final FinAccountTransferMapper transferMapper;
    private final SysApprovalFlowMapper approvalFlowMapper;
    private final SysApprovalFlowNodeMapper approvalFlowNodeMapper;
    private final CtStaffMapper staffMapper;
    private final CtDeptMapper deptMapper;
    private final CodeGeneratorService codeGeneratorService;
    private final CompanyService companyService;
    private final AuthorizationService authorizationService;
    private final ApprovalRuntimeService approvalRuntime;
    private final TransferApprovalStore transferApprovalStore;

    /** 查询公司内部账户列表（含实时余额、管理人员、当月/上月收支统计）。 */
    public List<FinCompanyAccountStat> list() {
        List<FinCompanyAccountStat> result = bankMapper.listCompanyAccountStats();
        for (FinCompanyAccountStat item : result) {
            item.setUseCompanyName(item.getUseCompanyId() != null && item.getUseCompanyId() > 0
                    ? companyService.companyName(item.getUseCompanyId()) : null);
        }
        log.info("[COMPANY_ACCOUNT][LIST][OUT] count={}", result.size());
        return result;
    }

    /** 查询启用的公司内部账户下拉选项：跨公司「全部公司」视图返回全部；指定公司时返回通用账户+本公司专属账户。 */
    public List<FinCompanyAccountOption> options() {
        Long filterCompanyId = CompanyContext.available() ? CompanyContext.filterCompanyId() : null;
        Long paramCompanyId = filterCompanyId != null && filterCompanyId > 0 ? filterCompanyId : null;
        List<FinCompanyAccountOption> result = bankMapper.listCompanyAccountOptions(paramCompanyId);
        for (FinCompanyAccountOption item : result) {
            item.setUseCompanyName(item.getUseCompanyId() != null && item.getUseCompanyId() > 0
                    ? companyService.companyName(item.getUseCompanyId()) : null);
        }
        log.info("[COMPANY_ACCOUNT][OPTIONS][OUT] count={} companyId={}", result.size(), paramCompanyId);
        return result;
    }

    /**
     * 查询公共账户管理人员候选项（在职/试用员工）。
     * 单独提供接口，权限跟随公共账户页面，避免财务角色无员工管理页面权限导致选择弹框为空。
     */
    public List<FinManagerOption> managerOptions() {
        List<CtStaff> staffs = staffMapper.selectList(new QueryWrapper<CtStaff>()
                .in("status", BizEnums.StaffStatus.PROBATION.getCode(), BizEnums.StaffStatus.ACTIVE.getCode())
                .eq("is_del", 0)
                .orderByAsc("staff_code", "staff_id"));
        Set<Long> deptIds = staffs.stream().map(CtStaff::getDeptId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, String> deptNameMap = new HashMap<>();
        if (!deptIds.isEmpty()) {
            for (CtDept dept : deptMapper.selectBatchIds(deptIds)) {
                deptNameMap.put(dept.getId(), dept.getDeptName());
            }
        }
        List<FinManagerOption> result = new ArrayList<>();
        for (CtStaff staff : staffs) {
            FinManagerOption option = new FinManagerOption();
            option.setId(staff.getId());
            option.setStaffCode(staff.getStaffCode());
            option.setStaffName(staff.getStaffName());
            option.setLoginName(staff.getLoginName());
            option.setDeptName(staff.getDeptId() == null ? null : deptNameMap.get(staff.getDeptId()));
            option.setPhone(staff.getPhone());
            option.setStatus(staff.getStatus());
            result.add(option);
        }
        log.info("[COMPANY_ACCOUNT][MANAGER_OPTIONS][OUT] count={}", result.size());
        return result;
    }

    /** 查询公司内部账户；不存在或非公司内部账户时抛业务异常。 */
    public SysBank requireAccount(Long accountId) {
        SysBank bank = accountId == null ? null : bankMapper.findCompanyAccount(accountId);
        if (bank == null) throw new BusinessValidationException("公共账户不存在或已删除");
        return bank;
    }

    /** 查询启用的公司内部账户，用于收付款等流水写入前校验。 */
    public SysBank requireEnabledAccount(Long accountId) {
        if (accountId == null) throw new BusinessValidationException("请选择公共账户");
        SysBank bank = requireAccount(accountId);
        if (!Integer.valueOf(1).equals(bank.getStatus())) {
            throw new BusinessValidationException("公共账户【" + bank.getAccountName() + "】已停用，不能用于新流水");
        }
        Long useCompanyId = bank.getUseCompanyId();
        Long writeCompanyId = CompanyContext.available() ? CompanyContext.currentWriteCompanyId() : null;
        if (useCompanyId != null && useCompanyId > 0
                && writeCompanyId != null && writeCompanyId > 0 && !useCompanyId.equals(writeCompanyId)) {
            throw new BusinessValidationException("公共账户【" + bank.getAccountName() + "】仅限指定公司使用，当前公司不能使用该账户");
        }
        return bank;
    }

    /** 为公共账户回填适用公司名称（0=通用）。 */
    private SysBank fillUseCompanyName(SysBank bank) {
        if (bank != null && bank.getUseCompanyId() != null && bank.getUseCompanyId() > 0) {
            bank.setUseCompanyName(companyService.companyName(bank.getUseCompanyId()));
        }
        return bank;
    }

    /** 查询账户名称（含已停用账户，仅取名称），用于业务单据展示流水账户。 */
    public String accountName(Long accountId) {
        if (accountId == null) return null;
        SysBank bank = bankMapper.findCompanyAccount(accountId);
        if (bank == null) {
            // 兼容历史流水使用客户/供应商银行账户的情况，仅用于展示名称
            bank = bankMapper.selectById(accountId);
        }
        return bank == null ? null : bank.getAccountName();
    }

    /** 校验收支类流水必须选择启用的公司内部账户；flowType 为 3/4/5/6 时生效。 */
    public void validateFlowAccount(Integer flowType, Long accountId) {
        if (flowType == null) return;
        int type = flowType;
        if (type == BizEnums.FinFlowType.RECEIPT.getCode()
                || type == BizEnums.FinFlowType.PAYMENT.getCode()
                || type == BizEnums.FinFlowType.EXPENSE.getCode()
                || type == BizEnums.FinFlowType.OTHER_INCOME.getCode()) {
            if (accountId == null) throw new BusinessValidationException("请选择公共账户");
            requireEnabledAccount(accountId);
        }
    }

    /** 新增公司内部账户。 */
    @Transactional
    public SysBank create(FinCompanyAccountRequest request) {
        log.info("[COMPANY_ACCOUNT][CREATE][IN] request={}", request);
        SysBank entity = new SysBank();
        normalize(entity, request, null);
        boolean first = bankMapper.listCompanyAccountStats().isEmpty();
        if (first) entity.setIsDefault(1);
        if (Integer.valueOf(1).equals(entity.getIsDefault())) bankMapper.clearCompanyDefault(0L);
        int affected = bankMapper.insertCompanyAccount(entity, currentUserId());
        if (affected != 1 || entity.getId() == null) throw new BusinessValidationException("新增公司账户失败");
        ensureDefault();
        log.info("[COMPANY_ACCOUNT][CREATE][OUT] id={} accountName={} accountForm={} accountType={}",
                entity.getId(), entity.getAccountName(), entity.getAccountForm(), entity.getAccountType());
        return fillUseCompanyName(bankMapper.findCompanyAccount(entity.getId()));
    }

    /** 编辑公司内部账户。 */
    @Transactional
    public SysBank update(Long id, FinCompanyAccountRequest request) {
        log.info("[COMPANY_ACCOUNT][UPDATE][IN] id={} request={}", id, request);
        SysBank existing = requireAccount(id);
        SysBank entity = new SysBank();
        entity.setId(id);
        normalize(entity, request, id);
        entity.setCurrency(StringUtils.hasText(existing.getCurrency()) ? existing.getCurrency() : Constants.DefaultValue.CURRENCY_CNY);
        BigDecimal oldOpening = money(existing.getOpeningBalance());
        BigDecimal newOpening = money(entity.getOpeningBalance());
        long flowCount = countFlows(id);
        // 已有流水的账户锁定账户形态/类型，避免历史流水与账户当前属性不一致
        if (flowCount > 0 && (!Objects.equals(existing.getAccountForm(), entity.getAccountForm())
                || !Objects.equals(existing.getAccountType(), entity.getAccountType()))) {
            throw new BusinessValidationException("该账户已有 " + flowCount + " 条资金流水，不能修改账户形态或账户类型");
        }
        Long oldUseCompanyId = existing.getUseCompanyId() == null ? 0L : existing.getUseCompanyId();
        Long newUseCompanyId = entity.getUseCompanyId() == null ? 0L : entity.getUseCompanyId();
        if (flowCount > 0 && !Objects.equals(oldUseCompanyId, newUseCompanyId)) {
            throw new BusinessValidationException("该账户已有 " + flowCount + " 条资金流水，不能修改适用公司");
        }
        // 停用前校验审批中的调度申请，避免审批通过时账户已被停用
        if (Integer.valueOf(1).equals(existing.getStatus()) && Integer.valueOf(0).equals(entity.getStatus())) {
            long pendingTransfers = countTransfers(id, TRANSFER_PENDING);
            if (pendingTransfers > 0) {
                throw new BusinessValidationException("该账户存在 " + pendingTransfers + " 条审批中的资金调度申请，请审批完成或撤回后再停用");
            }
        }
        if (oldOpening.compareTo(newOpening) != 0) {
            // 已有流水的账户调整期初余额时记录日志，便于审计追溯
            log.info("[COMPANY_ACCOUNT][OPENING_BALANCE][ADJUST] id={} accountName={} old={} new={} flowCount={}",
                    id, existing.getAccountName(), oldOpening, newOpening, flowCount);
        }
        // 停用默认账户时取消其默认标记，稍后自动把最早的启用账户设为默认
        if (Integer.valueOf(1).equals(existing.getIsDefault()) && Integer.valueOf(0).equals(entity.getStatus())) {
            entity.setIsDefault(0);
        }
        if (Integer.valueOf(1).equals(entity.getIsDefault())) bankMapper.clearCompanyDefault(id);
        int affected = bankMapper.updateCompanyAccount(entity);
        if (affected != 1) throw new BusinessValidationException("保存公司账户失败");
        ensureDefault();
        log.info("[COMPANY_ACCOUNT][UPDATE][OUT] id={} accountName={} status={} isDefault={}",
                id, entity.getAccountName(), entity.getStatus(), entity.getIsDefault());
        return fillUseCompanyName(bankMapper.findCompanyAccount(id));
    }

    /** 删除公司内部账户：已有流水或资金调度记录时禁止删除，只能停用。 */
    @Transactional
    public boolean delete(Long id) {
        log.info("[COMPANY_ACCOUNT][DELETE][IN] id={}", id);
        SysBank existing = requireAccount(id);
        long flowCount = countFlows(id);
        if (flowCount > 0) {
            throw new BusinessValidationException("该账户已有 " + flowCount + " 条资金流水，不能删除，请改为停用");
        }
        // 审批中/已驳回/已完成的调度单都可能引用该账户，存在调度记录即禁止删除，避免历史单据名称缺失或终审报账户不存在
        long transferCount = countTransfers(id, null);
        if (transferCount > 0) {
            throw new BusinessValidationException("该账户已有 " + transferCount + " 条资金调度记录，不能删除，请改为停用");
        }
        int affected = bankMapper.deleteCompanyAccount(id);
        if (affected != 1) throw new BusinessValidationException("删除公司账户失败");
        ensureDefault();
        log.info("[COMPANY_ACCOUNT][DELETE][OUT] id={} accountName={}", id, existing.getAccountName());
        return true;
    }

    /** 分页查询账户流水，支持月份、收支/调度方向、流水类型、状态和关键字筛选。 */
    public FinAccountFlowPage flows(Long accountId, String month, String direction, Integer flowType,
                                    Integer status, String keyword, long current, long size) {
        requireAccount(accountId);
        long pageNo = current <= 0 ? 1 : current;
        long pageSize = size <= 0 ? 10 : Math.min(size, 100);
        String m = StringUtils.hasText(month) ? month.trim() : null;
        if (m != null && !m.matches("\\d{4}-\\d{2}")) {
            throw new BusinessValidationException("月份格式应为 YYYY-MM");
        }
        String dir = StringUtils.hasText(direction) ? direction.trim() : null;
        if (dir != null && !"expense".equals(dir) && !"income".equals(dir) && !"transfer".equals(dir)) {
            throw new BusinessValidationException("流水方向不正确");
        }
        String kw = StringUtils.hasText(keyword) ? keyword.trim() : null;
        log.info("[COMPANY_ACCOUNT][FLOWS][IN] accountId={} month={} direction={} flowType={} status={} keyword={} current={} size={}",
                accountId, m, dir, flowType, status, kw, pageNo, pageSize);
        IPage<FinFlow> page = flowMapper.pageAccountFlows(new Page<>(pageNo, pageSize), accountId, m, dir, flowType, status, kw);
        FinAccountFlowPage result = flowMapper.sumAccountFlows(accountId, m, dir, flowType, status, kw);
        if (result == null) result = new FinAccountFlowPage();
        result.setRecords(page.getRecords());
        result.setTotal(page.getTotal());
        result.setCurrent(page.getCurrent());
        result.setSize(page.getSize());
        log.info("[COMPANY_ACCOUNT][FLOWS][OUT] accountId={} total={} income={} expense={} transfer={}",
                accountId, result.getTotal(), result.getIncomeTotal(), result.getExpenseTotal(), result.getTransferTotal());
        return result;
    }

    /** 公共账户调度可选审批流：仅返回已启用、使用类型为公共账户且有节点的审批流。 */
    public List<FinApprovalFlowOption> transferFlowOptions() {
        Long companyId = com.chengtai.fashionmgmt.module.auth.context.CompanyContext.currentWriteCompanyId();
        if (companyId == null || companyId <= 0) return new ArrayList<>();
        List<SysApprovalFlow> flows = approvalFlowMapper.selectList(new QueryWrapper<SysApprovalFlow>()
                .eq("company_id", companyId)
                .eq("biz_type_code", ApprovalBizTypes.PUBLIC_ACCOUNT)
                .eq("status", BizEnums.ApprovalFlowStatus.ENABLED.getCode())
                .eq("is_del", 0)
                .orderByAsc("flow_id"));
        List<FinApprovalFlowOption> options = new ArrayList<>();
        for (SysApprovalFlow flow : flows) {
            List<SysApprovalFlowNode> nodes = listFlowNodes(flow.getId());
            if (nodes.isEmpty()) continue;
            FinApprovalFlowOption option = new FinApprovalFlowOption();
            option.setId(flow.getId());
            option.setFlowCode(flow.getFlowCode());
            option.setFlowName(flow.getFlowName());
            option.setAssignMode(flow.getAssignMode());
            option.setNodes(nodes);
            options.add(option);
        }
        log.info("[ACCOUNT_TRANSFER][FLOW_OPTIONS][OUT] count={}", options.size());
        return options;
    }

    /** 提交账户资金调度申请：按所选审批流生成节点记录，审批通过后才生成两条调度流水。 */
    @Transactional
    public FinAccountTransfer createTransfer(FinAccountTransferRequest request) {
        log.info("[ACCOUNT_TRANSFER][CREATE][IN] request={}", request);
        CurrentUser ctx = context();
        TransferDraft draft = validateTransfer(request);
        String transferNo = nextTransferNo(draft.date());
        CtStaff applicant = staffMapper.selectById(ctx.userId());
        SysApprovalFlowNode first = draft.nodes().get(0);
        FinAccountTransfer transfer = new FinAccountTransfer();
        transfer.setTransferNo(transferNo);
        transfer.setSourceAccountId(draft.source().getId());
        transfer.setTargetAccountId(draft.target().getId());
        transfer.setAmount(draft.amount());
        transfer.setTransferDate(draft.date());
        transfer.setApplicantId(ctx.userId());
        transfer.setApplicantName(applicant == null ? ctx.userName() : applicant.getStaffName());
        transfer.setTargetManagerId(draft.target().getManagerId());
        transfer.setReason(draft.reason());
        transfer.setFlowId(draft.flow().getId());
        transfer.setFlowName(draft.flow().getFlowName());
        transfer.setCurrentSeq(first.getSeqNo());
        transfer.setCurrentNodeName(first.getNodeName());
        transfer.setSubmitTime(nowText());
        transfer.setStatus(TRANSFER_PENDING);
        transfer.setIsDel(0);
        transfer.setCreatedBy(ctx.userId());
        transferMapper.insert(transfer);
        approvalRuntime.createSnapshots(transferApprovalStore, transfer.getId(), draft.flow(), draft.nodes(), ctx.userId());
        log.info("[ACCOUNT_TRANSFER][CREATE][OUT] transferId={} transferNo={} flowId={} flowName={} nodes={} status=PENDING",
                transfer.getId(), transferNo, draft.flow().getId(), draft.flow().getFlowName(), draft.nodes().size());
        return detailTransfer(transfer.getId());
    }

    /** 分页查询资金调度申请记录，支持账户、状态、关键字和范围（全部/我的申请/待我审批）筛选。 */
    public IPage<FinAccountTransfer> pageTransfers(Long accountId, Integer status, String keyword,
                                                   String scope, long current, long size) {
        CurrentUser ctx = context();
        long pageNo = current <= 0 ? 1 : current;
        long pageSize = size <= 0 ? 10 : Math.min(size, 100);
        QueryWrapper<FinAccountTransfer> query = new QueryWrapper<>();
        if (accountId != null) {
            query.and(w -> w.eq("source_account_id", accountId).or().eq("target_account_id", accountId));
        }
        if (status != null) query.eq("status", status);
        if (StringUtils.hasText(keyword)) {
            String kw = keyword.trim();
            query.and(w -> w.like("transfer_no", kw).or().like("applicant_name", kw)
                    .or().like("flow_name", kw).or().like("reason", kw));
        }
        if ("mine".equals(scope)) {
            query.eq("applicant_id", ctx.userId());
        } else if ("todo".equals(scope)) {
            query.eq("status", TRANSFER_PENDING);
            appendTodoCondition(query, ctx);
        }
        query.orderByDesc("created_at", "transfer_id");
        IPage<FinAccountTransfer> page = transferMapper.selectPage(new Page<>(pageNo, pageSize), query);
        enrichTransfers(page.getRecords(), ctx);
        log.info("[ACCOUNT_TRANSFER][PAGE][OUT] accountId={} status={} scope={} keyword={} total={}",
                accountId, status, scope, keyword, page.getTotal());
        return page;
    }

    /** 查询调度申请详情（含审批节点进度、当前操作标记和已生成流水单号）。 */
    public FinAccountTransfer detailTransfer(Long id) {
        CurrentUser ctx = context();
        FinAccountTransfer transfer = requireTransfer(id);
        enrichTransfers(List.of(transfer), ctx);
        transfer.setApprovals(listTransferApprovals(id));
        transfer.setReassignLogs(approvalRuntime.listReassignLogs(ApprovalBizTypes.PUBLIC_ACCOUNT, id));
        return transfer;
    }

    /**
     * 审批通过当前节点：全部节点通过后校验余额并生成两条账户调度流水。
     * 终审涉及余额校验与流水写入，使用读已提交隔离级别配合账户行锁，保证并发终审时读取到最新余额。
     */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public FinAccountTransfer approveTransfer(Long id) {
        log.info("[ACCOUNT_TRANSFER][APPROVE][IN] id={}", id);
        CurrentUser ctx = context();
        FinAccountTransfer existing = requireTransfer(id);
        if (existing.getFlowId() == null) throw new BusinessValidationException("该调度申请未绑定审批流，无法审核");
        if (!Objects.equals(existing.getStatus(), TRANSFER_PENDING)) {
            throw new BusinessValidationException("当前状态不能执行审核通过");
        }
        FinAccountTransferApproval current = requirePendingApproval(existing, ctx);
        String now = nowText();
        approvalRuntime.approve(transferApprovalStore, current, ctx.userId(), ctx.userName(), now);
        FinAccountTransferApproval next = approvalRuntime.nextPending(transferApprovalStore, id, current.getSeqNo());
        if (next != null) {
            LambdaUpdateWrapper<FinAccountTransfer> update = new LambdaUpdateWrapper<>();
            update.set(FinAccountTransfer::getCurrentSeq, next.getSeqNo())
                    .set(FinAccountTransfer::getCurrentNodeName, next.getNodeName());
            updateTransferExpected(id, TRANSFER_PENDING, update);
            log.info("[ACCOUNT_TRANSFER][APPROVE][OUT] id={} node={} next={}", id, current.getNodeName(), next.getNodeName());
        } else {
            completeTransfer(existing, ctx, now);
            log.info("[ACCOUNT_TRANSFER][APPROVE][OUT] id={} node={} final=DONE", id, current.getNodeName());
        }
        return detailTransfer(id);
    }

    /** 驳回调度申请：由当前节点审批人驳回并填写原因，申请人可修改后重新提交。 */
    @Transactional
    public FinAccountTransfer rejectTransfer(Long id, FinAccountTransferRejectRequest request) {
        log.info("[ACCOUNT_TRANSFER][REJECT][IN] id={} request={}", id, request);
        if (request == null || !StringUtils.hasText(request.getReason())) {
            throw new BusinessValidationException("请填写驳回原因");
        }
        String reason = request.getReason().trim();
        if (reason.length() > 500) throw new BusinessValidationException("驳回原因不能超过500字");
        CurrentUser ctx = context();
        FinAccountTransfer existing = requireTransfer(id);
        if (existing.getFlowId() == null) throw new BusinessValidationException("该调度申请未绑定审批流，无法审核");
        if (!Objects.equals(existing.getStatus(), TRANSFER_PENDING)) {
            throw new BusinessValidationException("当前状态不能执行驳回");
        }
        FinAccountTransferApproval current = requirePendingApproval(existing, ctx);
        String now = nowText();
        // 当前节点驳回并关闭后续待审批节点，避免审批进度中后续节点继续显示“待审批”
        approvalRuntime.reject(transferApprovalStore, id, current, ctx.userId(), ctx.userName(), now, reason);
        LambdaUpdateWrapper<FinAccountTransfer> update = new LambdaUpdateWrapper<>();
        update.set(FinAccountTransfer::getStatus, TRANSFER_REJECTED)
                .set(FinAccountTransfer::getRejectReason, reason)
                .set(FinAccountTransfer::getRejectBy, ctx.userId())
                .set(FinAccountTransfer::getRejectTime, now);
        updateTransferExpected(id, TRANSFER_PENDING, update);
        log.info("[ACCOUNT_TRANSFER][REJECT][OUT] id={} node={} reason={}", id, current.getNodeName(), reason);
        return detailTransfer(id);
    }

    /** 管理员改派当前待审批节点给指定人员：仅调整当前调度单在途节点，不改审批流配置。 */
    @Transactional
    public FinAccountTransfer reassignTransfer(Long id, ApprovalReassignRequest request) {
        log.info("[ACCOUNT_TRANSFER][REASSIGN][IN] id={} request={}", id, request);
        CurrentUser ctx = context();
        if (!ctx.allData()) throw new ForbiddenException("只有管理员可以改派审批人");
        if (request == null || request.getStaffId() == null) {
            throw new BusinessValidationException("请选择改派后的审批人");
        }
        String remark = request.getRemark() == null ? null : request.getRemark().trim();
        if (remark != null && remark.length() > 500) throw new BusinessValidationException("改派原因不能超过500字");
        FinAccountTransfer existing = requireTransfer(id);
        if (!Objects.equals(existing.getStatus(), TRANSFER_PENDING) || existing.getFlowId() == null) {
            throw new BusinessValidationException("只有审批中的调度申请可以改派");
        }
        CtStaff staff = staffMapper.selectById(request.getStaffId());
        if (staff == null || (!Objects.equals(staff.getStatus(), 1) && !Objects.equals(staff.getStatus(), 2))) {
            throw new BusinessValidationException("改派人员不存在或已停用");
        }
        FinAccountTransferApproval current = approvalRuntime.pending(transferApprovalStore, id, existing.getCurrentSeq());
        if (current == null) throw new BusinessValidationException("当前审批节点不存在或已审批完成，请刷新后重试");
        if (Objects.equals(current.getAssignType(), BizEnums.ApprovalAssignMode.STAFF.getCode())
                && Objects.equals(current.getStaffId(), staff.getId())) {
            throw new BusinessValidationException("该人员已是当前审批人，无需改派");
        }
        String oldApprover = approvalRuntime.approverDisplay(current);
        approvalRuntime.reassign(transferApprovalStore, id, existing.getCurrentSeq(), staff.getId(), staff.getStaffName(),
                ctx.userId(), ctx.userName(), remark);
        log.info("[ACCOUNT_TRANSFER][REASSIGN][OUT] id={} node={} old={} new={} newId={}",
                id, current.getNodeName(), oldApprover, staff.getStaffName(), staff.getId());
        return detailTransfer(id);
    }

    /** 申请人重新提交已驳回的调度申请：重新校验并选择审批流，从第一个节点重新开始审批。 */
    @Transactional
    public FinAccountTransfer resubmitTransfer(Long id, FinAccountTransferRequest request) {
        log.info("[ACCOUNT_TRANSFER][RESUBMIT][IN] id={} request={}", id, request);
        CurrentUser ctx = context();
        FinAccountTransfer existing = requireTransfer(id);
        if (!Objects.equals(existing.getApplicantId(), ctx.userId())) {
            throw new ForbiddenException("只有申请人可以重新提交调度申请");
        }
        if (!Objects.equals(existing.getStatus(), TRANSFER_REJECTED)) {
            throw new BusinessValidationException("只有已驳回的调度申请可以重新提交");
        }
        TransferDraft draft = validateTransfer(request);
        String now = nowText();
        // 调度日期变更时按新日期重新取号，避免单号中的日期与业务日期不一致
        String transferNo = existing.getTransferNo();
        if (!Objects.equals(existing.getTransferDate(), draft.date())) {
            transferNo = nextTransferNo(draft.date());
            log.info("[ACCOUNT_TRANSFER][RESUBMIT][RENO] id={} oldDate={} newDate={} oldNo={} newNo={}",
                    id, existing.getTransferDate(), draft.date(), existing.getTransferNo(), transferNo);
        }
        // 重新提交时按当前审批流重新生成节点记录，旧记录逻辑删除保留追溯
        approvalRuntime.createSnapshots(transferApprovalStore, id, draft.flow(), draft.nodes(), ctx.userId());
        SysApprovalFlowNode first = draft.nodes().get(0);
        LambdaUpdateWrapper<FinAccountTransfer> update = new LambdaUpdateWrapper<>();
        update.set(FinAccountTransfer::getTransferNo, transferNo)
                .set(FinAccountTransfer::getSourceAccountId, draft.source().getId())
                .set(FinAccountTransfer::getTargetAccountId, draft.target().getId())
                .set(FinAccountTransfer::getAmount, draft.amount())
                .set(FinAccountTransfer::getTransferDate, draft.date())
                .set(FinAccountTransfer::getReason, draft.reason())
                .set(FinAccountTransfer::getTargetManagerId, draft.target().getManagerId())
                .set(FinAccountTransfer::getFlowId, draft.flow().getId())
                .set(FinAccountTransfer::getFlowName, draft.flow().getFlowName())
                .set(FinAccountTransfer::getCurrentSeq, first.getSeqNo())
                .set(FinAccountTransfer::getCurrentNodeName, first.getNodeName())
                .set(FinAccountTransfer::getSubmitTime, now)
                .set(FinAccountTransfer::getStatus, TRANSFER_PENDING)
                .set(FinAccountTransfer::getRejectReason, null)
                .set(FinAccountTransfer::getRejectBy, null)
                .set(FinAccountTransfer::getRejectTime, null)
                .set(FinAccountTransfer::getAuditBy, null)
                .set(FinAccountTransfer::getAuditAt, null)
                .set(FinAccountTransfer::getAuditRemark, null)
                .set(FinAccountTransfer::getOutFlowId, null)
                .set(FinAccountTransfer::getInFlowId, null);
        updateTransferExpected(id, TRANSFER_REJECTED, update);
        log.info("[ACCOUNT_TRANSFER][RESUBMIT][OUT] id={} flowId={} nodes={}", id, draft.flow().getId(), draft.nodes().size());
        return detailTransfer(id);
    }

    /** 申请人撤回审批中的调度申请。 */
    @Transactional
    public FinAccountTransfer cancelTransfer(Long id) {
        log.info("[ACCOUNT_TRANSFER][CANCEL][IN] id={}", id);
        CurrentUser ctx = context();
        FinAccountTransfer existing = requireTransfer(id);
        if (!Objects.equals(existing.getApplicantId(), ctx.userId())) {
            throw new ForbiddenException("只有申请人可以撤回调度申请");
        }
        if (!Objects.equals(existing.getStatus(), TRANSFER_PENDING)) {
            throw new BusinessValidationException("只有审批中的调度申请可以撤回");
        }
        LambdaUpdateWrapper<FinAccountTransfer> update = new LambdaUpdateWrapper<>();
        update.set(FinAccountTransfer::getStatus, TRANSFER_CANCELED)
                .set(FinAccountTransfer::getAuditBy, ctx.userId())
                .set(FinAccountTransfer::getAuditAt, nowText())
                .set(FinAccountTransfer::getAuditRemark, "申请人撤回");
        updateTransferExpected(id, TRANSFER_PENDING, update);
        // 撤回后关闭全部待审批节点，避免审批进度中继续显示“待审批”
        approvalRuntime.terminateAll(transferApprovalStore, id, "申请人撤回申请，流程已终止");
        log.info("[ACCOUNT_TRANSFER][CANCEL][OUT] id={}", id);
        return detailTransfer(id);
    }

    /** 终审通过：锁定调出账户后重新校验余额，生成两条调度流水并更新调度单为已完成。 */
    private void completeTransfer(FinAccountTransfer existing, CurrentUser ctx, String now) {
        // 先锁定调出账户行，串行化同一账户的并发终审，避免两笔调度同时通过导致余额为负
        SysBank lockedSource = bankMapper.lockCompanyAccount(existing.getSourceAccountId());
        if (lockedSource == null) throw new BusinessValidationException("调出公共账户不存在或已删除");
        SysBank source = requireAccount(existing.getSourceAccountId());
        SysBank target = requireAccount(existing.getTargetAccountId());
        BigDecimal sourceBalance = currentBalance(existing.getSourceAccountId());
        if (sourceBalance.compareTo(existing.getAmount()) < 0) {
            throw new BusinessValidationException("调出账户余额不足，当前余额 " + sourceBalance.toPlainString()
                    + "，无法完成调度，请驳回后由申请人调整");
        }
        String transferNo = existing.getTransferNo();
        Long userId = existing.getApplicantId();
        String outFlowNo = codeGeneratorService.generate("FIN_FLOW").getPreviewCode();
        String inFlowNo = codeGeneratorService.generate("FIN_FLOW").getPreviewCode();
        Long outCompanyId = resolveTransferFlowCompany(source, target);
        Long inCompanyId = resolveTransferFlowCompany(target, source);
        FinFlow outFlow = buildTransferFlow(outFlowNo, transferNo, existing.getId(), 2, existing.getSourceAccountId(),
                target.getAccountName(), existing.getTransferDate(), existing.getAmount(), existing.getReason(), userId, outCompanyId);
        flowMapper.insert(outFlow);
        FinFlow inFlow = buildTransferFlow(inFlowNo, transferNo, existing.getId(), 1, existing.getTargetAccountId(),
                source.getAccountName(), existing.getTransferDate(), existing.getAmount(), existing.getReason(), userId, inCompanyId);
        flowMapper.insert(inFlow);
        LambdaUpdateWrapper<FinAccountTransfer> update = new LambdaUpdateWrapper<>();
        update.set(FinAccountTransfer::getStatus, TRANSFER_DONE)
                .set(FinAccountTransfer::getOutFlowId, outFlow.getId())
                .set(FinAccountTransfer::getInFlowId, inFlow.getId())
                .set(FinAccountTransfer::getAuditBy, ctx.userId())
                .set(FinAccountTransfer::getAuditAt, now)
                .set(FinAccountTransfer::getAuditRemark, "审批通过，已生成调度流水");
        updateTransferExpected(existing.getId(), TRANSFER_PENDING, update);
        log.info("[ACCOUNT_TRANSFER][COMPLETE] transferId={} transferNo={} outFlowNo={} inFlowNo={}",
                existing.getId(), transferNo, outFlowNo, inFlowNo);
    }

    /** 校验调度申请并整理参数：账户、金额、日期、审批流与调出账户余额。 */
    private TransferDraft validateTransfer(FinAccountTransferRequest request) {
        if (request == null) throw new BusinessValidationException("调度申请不能为空");
        Long targetId = request.getTargetAccountId();
        Long sourceId = request.getSourceAccountId();
        if (targetId == null || sourceId == null) throw new BusinessValidationException("请选择调入账户和调出账户");
        if (Objects.equals(targetId, sourceId)) throw new BusinessValidationException("调入账户和调出账户不能相同");
        SysBank target = requireEnabledAccount(targetId);
        SysBank source = requireEnabledAccount(sourceId);
        if (request.getFlowId() == null) throw new BusinessValidationException("请选择审批流");
        SysApprovalFlow flow = requireUsableFlow(request.getFlowId());
        List<SysApprovalFlowNode> nodes = listFlowNodes(flow.getId());
        if (nodes.isEmpty()) throw new BusinessValidationException("审批流【" + flow.getFlowName() + "】未配置审批节点，请先配置");
        BigDecimal amount = request.getAmount();
        if (amount == null || amount.signum() <= 0) throw new BusinessValidationException("调度金额必须大于0");
        amount = amount.setScale(2, RoundingMode.HALF_UP);
        if (amount.signum() <= 0) throw new BusinessValidationException("调度金额必须大于0");
        String date = StringUtils.hasText(request.getTransferDate()) ? request.getTransferDate().trim() : LocalDate.now().toString();
        try {
            LocalDate.parse(date);
        } catch (Exception e) {
            throw new BusinessValidationException("调度日期格式应为 yyyy-MM-dd");
        }
        String reason = StringUtils.hasText(request.getReason()) ? truncate(request.getReason().trim(), 500) : "账户之间资金调度";
        BigDecimal sourceBalance = currentBalance(sourceId);
        if (sourceBalance.compareTo(amount) < 0) {
            throw new BusinessValidationException("调出账户余额不足，当前余额 " + sourceBalance.toPlainString()
                    + "，请调整调度金额或更换调出账户");
        }
        return new TransferDraft(target, source, amount, date, reason, flow, nodes);
    }

    /** 校验审批流可用于公共账户调度：必须存在、已启用、使用类型为公共账户，且有审批节点。 */
    private SysApprovalFlow requireUsableFlow(Long flowId) {
        if (flowId == null) {
            Long cid = com.chengtai.fashionmgmt.module.auth.context.CompanyContext.currentWriteCompanyId();
            Long enabledCount = cid == null || cid <= 0 ? 0L : approvalFlowMapper.selectCount(new QueryWrapper<SysApprovalFlow>()
                    .eq("company_id", cid)
                    .eq("biz_type_code", ApprovalBizTypes.PUBLIC_ACCOUNT)
                    .eq("status", BizEnums.ApprovalFlowStatus.ENABLED.getCode())
                    .eq("is_del", 0));
            if (enabledCount == null || enabledCount == 0L) {
                throw new BusinessValidationException("当前公司未配置公共账户审批流，请先在基础信息管理 → 审批流配置中配置并启用");
            }
            throw new BusinessValidationException("请选择审批流");
        }
        SysApprovalFlow flow = approvalFlowMapper.selectById(flowId);
        if (flow == null) throw new BusinessValidationException("审批流不存在或已删除");
        if (!ApprovalBizTypes.matches(flow.getBizTypeCode(), flow.getFlowType(), ApprovalBizTypes.PUBLIC_ACCOUNT)) {
            throw new BusinessValidationException("公共账户调度只能选择使用类型为“公共账户”的审批流");
        }
        if (!BizEnums.ApprovalFlowStatus.ENABLED.matches(flow.getStatus())) {
            throw new BusinessValidationException("审批流【" + flow.getFlowName() + "】未启用，请选择已启用的公共账户审批流");
        }
        Long writeCompanyId = com.chengtai.fashionmgmt.module.auth.context.CompanyContext.currentWriteCompanyId();
        if (writeCompanyId != null && writeCompanyId > 0
                && flow.getCompanyId() != null && !writeCompanyId.equals(flow.getCompanyId())) {
            throw new BusinessValidationException("只能选择本公司的公共账户审批流，请重新选择");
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

    /** 按顺序查询调度单审批节点记录。 */
    private List<FinAccountTransferApproval> listTransferApprovals(Long transferId) {
        return approvalRuntime.listNodes(transferApprovalStore, transferId);
    }

    /** 查询当前待审批节点记录。 */
    private FinAccountTransferApproval pendingTransferApproval(Long transferId, Integer seqNo) {
        return approvalRuntime.pending(transferApprovalStore, transferId, seqNo);
    }

    /** 判断当前用户是否为某审批节点的可审批人：按人员匹配本人，按角色匹配有效角色；管理员/老板不兜底。 */
    private boolean isApprover(FinAccountTransferApproval node, CurrentUser ctx) {
        return approvalRuntime.isApprover(node, ctx.userId(), ctx.roleIds());
    }

    /** 校验当前用户是否为当前节点审批人，并返回待审批节点记录。 */
    private FinAccountTransferApproval requirePendingApproval(FinAccountTransfer transfer, CurrentUser ctx) {
        return approvalRuntime.requirePending(transferApprovalStore, transfer.getId(), transfer.getCurrentSeq(),
                ctx.userId(), ctx.roleIds());
    }

    /** 批量回填账户名称、流水单号以及当前用户操作标记（可审批/撤回/重新申请等）。 */
    private void enrichTransfers(List<FinAccountTransfer> rows, CurrentUser ctx) {
        if (rows == null || rows.isEmpty()) return;
        Map<Long, String> nameMap = new HashMap<>();
        bankMapper.listCompanyAccountNames().forEach(item -> nameMap.put(item.getId(), item.getAccountName()));
        List<Long> flowIds = rows.stream()
                .flatMap(row -> Stream.of(row.getOutFlowId(), row.getInFlowId()))
                .filter(Objects::nonNull).distinct().toList();
        Map<Long, String> flowNoMap = new HashMap<>();
        if (!flowIds.isEmpty()) {
            flowMapper.selectBatchIds(flowIds).forEach(flow -> {
                if (!Objects.equals(flow.getIsDel(), 1) && flow.getFlowNo() != null) {
                    flowNoMap.put(flow.getId(), flow.getFlowNo());
                }
            });
        }
        for (FinAccountTransfer row : rows) {
            row.setSourceAccountName(nameMap.get(row.getSourceAccountId()));
            row.setTargetAccountName(nameMap.get(row.getTargetAccountId()));
            row.setOutFlowNo(flowNoMap.get(row.getOutFlowId()));
            row.setInFlowNo(flowNoMap.get(row.getInFlowId()));
            fillTransferFlags(row, ctx);
        }
    }

    private void fillTransferFlags(FinAccountTransfer row, CurrentUser ctx) {
        row.setCanApprove(false);
        row.setCanReject(false);
        row.setCanCancel(false);
        row.setCanResubmit(false);
        row.setCurrentApproverId(null);
        row.setCurrentApproverName(null);
        boolean approver = false;
        if (Objects.equals(row.getStatus(), TRANSFER_PENDING) && row.getFlowId() != null) {
            FinAccountTransferApproval pending = pendingTransferApproval(row.getId(), row.getCurrentSeq());
            if (pending != null) {
                boolean staffNode = Objects.equals(pending.getAssignType(), BizEnums.ApprovalAssignMode.STAFF.getCode());
                row.setCurrentApproverId(staffNode ? pending.getStaffId() : null);
                row.setCurrentApproverName(staffNode ? pending.getStaffName() : pending.getRoleName());
                approver = isApprover(pending, ctx);
            }
        }
        row.setCanApprove(approver);
        row.setCanReject(approver);
        boolean applicant = Objects.equals(row.getApplicantId(), ctx.userId());
        row.setCanCancel(applicant && Objects.equals(row.getStatus(), TRANSFER_PENDING));
        row.setCanResubmit(applicant && Objects.equals(row.getStatus(), TRANSFER_REJECTED));
        row.setCanReassign(ctx.allData() && Objects.equals(row.getStatus(), TRANSFER_PENDING) && row.getFlowId() != null);
    }

    /** 待我审批范围条件：审批中且当前节点按人员匹配本人或按角色匹配本人有效角色。 */
    private void appendTodoCondition(QueryWrapper<FinAccountTransfer> query, CurrentUser ctx) {
        List<Object> args = new ArrayList<>();
        args.add(ctx.userId());
        StringBuilder condition = new StringBuilder("(a.assign_type = 2 AND a.staff_id = {0}");
        if (!ctx.roleIds().isEmpty()) {
            condition.append(" OR (a.assign_type = 1 AND a.role_id IN (");
            int index = 0;
            for (Long roleId : ctx.roleIds()) {
                if (index++ > 0) condition.append(",");
                condition.append("{").append(args.size()).append("}");
                args.add(roleId);
            }
            condition.append("))");
        }
        condition.append(")");
        query.apply("EXISTS (SELECT 1 FROM ct_gm.t_fin_account_transfer_approval a"
                + " WHERE a.transfer_id = t_fin_account_transfer.transfer_id AND a.is_del = 0"
                + " AND a.status = 0 AND a.seq_no = t_fin_account_transfer.current_seq AND " + condition + ")",
                args.toArray());
    }

    private FinAccountTransfer requireTransfer(Long id) {
        FinAccountTransfer transfer = id == null ? null : transferMapper.selectById(id);
        if (transfer == null) throw new BusinessValidationException("调度申请不存在或已删除");
        return transfer;
    }

    private void updateTransferExpected(Long id, int expectedStatus, LambdaUpdateWrapper<FinAccountTransfer> update) {
        update.eq(FinAccountTransfer::getId, id).eq(FinAccountTransfer::getStatus, expectedStatus)
                .eq(FinAccountTransfer::getIsDel, 0);
        if (transferMapper.update(null, update) != 1) {
            throw new BusinessValidationException("调度申请状态已变更，请刷新后重试");
        }
    }

    /** 调度流水归属公司：优先账户指定适用公司，通用账户取对方账户适用公司，再退化为当前所选公司。 */
    private Long resolveTransferFlowCompany(SysBank account, SysBank other) {
        if (account != null && account.getUseCompanyId() != null && account.getUseCompanyId() > 0) {
            return account.getUseCompanyId();
        }
        if (other != null && other.getUseCompanyId() != null && other.getUseCompanyId() > 0) {
            return other.getUseCompanyId();
        }
        Long current = com.chengtai.fashionmgmt.module.auth.context.CompanyContext.currentWriteCompanyId();
        return current == null || current <= 0 ? 0L : current;
    }

    /** 构造一条账户调度流水。 */
    private FinFlow buildTransferFlow(String flowNo, String transferNo, Long transferId, int transferDir,
                                      Long accountId, String partnerName, String date, BigDecimal amount,
                                      String reason, Long userId, Long companyId) {
        FinFlow flow = new FinFlow();
        flow.setCompanyId(companyId);
        flow.setFlowNo(flowNo);
        flow.setBusinessKey("TRANSFER:" + transferNo + ":" + transferDir);
        flow.setFlowType(BizEnums.FinFlowType.TRANSFER.getCode());
        flow.setTransferDir(transferDir);
        flow.setTransferPairNo(transferNo);
        flow.setTransferId(transferId);
        flow.setFlowCategory(0);
        flow.setPartnerType(4);
        flow.setPartnerId(0L);
        flow.setPartnerName(partnerName);
        flow.setSourceType(6);
        flow.setSourceNo(transferNo);
        flow.setBizDate(date);
        flow.setDueDate(date);
        flow.setAmount(amount);
        flow.setTaxRate(BigDecimal.ZERO);
        flow.setTaxAmount(BigDecimal.ZERO);
        flow.setSettledAmount(BigDecimal.ZERO);
        flow.setSettleStatus(BizEnums.FinFlowSettleStatus.UNSETTLED.getCode());
        flow.setAccountId(accountId);
        flow.setPayMethod(5);
        flow.setOperatorId(userId);
        flow.setInvoicedAmount(BigDecimal.ZERO);
        flow.setStatus(BizEnums.FinFlowStatus.AUDITED.getCode());
        flow.setRemark(truncate(reason, 200));
        flow.setIsDel(0);
        flow.setCreatedBy(userId);
        return flow;
    }

    /** 生成调度单号：FT + yyyyMMdd + 3 位序号。 */
    private String nextTransferNo(String date) {
        String prefix = "FT" + date.replace("-", "");
        for (int i = 1; i <= 9999; i++) {
            String candidate = prefix + String.format("%03d", i);
            Long count = transferMapper.selectCount(new QueryWrapper<FinAccountTransfer>().eq("transfer_no", candidate));
            if (count == null || count == 0) return candidate;
        }
        throw new BusinessValidationException("当日调度单号已用完，请稍后再试");
    }

    /** 校验并规范化账户请求字段。 */
    private void normalize(SysBank entity, FinCompanyAccountRequest request, Long excludeId) {
        if (request == null) throw new BusinessValidationException("账户信息不能为空");
        int form = request.getAccountForm() == null ? FORM_BANK : request.getAccountForm();
        if (form != FORM_BANK && form != FORM_VIRTUAL) throw new BusinessValidationException("账户形态不正确");
        Integer type = request.getAccountType();
        if (form == FORM_BANK) {
            if (type != null && type != TYPE_BANK) throw new BusinessValidationException("银行账户的账户类型只能是银行账户");
            type = TYPE_BANK;
        } else {
            if (type == null) type = 2;
            if (type < 2 || type > 5) throw new BusinessValidationException("虚拟账户的账户类型只能是现金、微信、支付宝或其他虚拟账户");
        }
        String accountName = trim(request.getAccountName());
        if (!StringUtils.hasText(accountName)) throw new BusinessValidationException("账户名称不能为空");
        if (accountName.length() > 80) throw new BusinessValidationException("账户名称不能超过80个字符");
        String bankName = form == FORM_BANK ? trim(request.getBankName()) : null;
        String branchName = form == FORM_BANK ? trim(request.getBranchName()) : null;
        String accountNo = trim(request.getAccountNo());
        if (form == FORM_BANK) {
            if (!StringUtils.hasText(bankName)) throw new BusinessValidationException("银行账户需填写开户行");
            if (!StringUtils.hasText(accountNo)) throw new BusinessValidationException("银行账户需填写银行卡号");
        }
        if (StringUtils.hasText(bankName) && bankName.length() > 60) throw new BusinessValidationException("开户行不能超过60个字符");
        if (StringUtils.hasText(branchName) && branchName.length() > 80) throw new BusinessValidationException("开户支行不能超过80个字符");
        if (StringUtils.hasText(accountNo) && accountNo.length() > 40) throw new BusinessValidationException("账号/账户编号不能超过40个字符");
        if (!StringUtils.hasText(accountNo)) accountNo = null;
        if (StringUtils.hasText(accountNo)) {
            int dup = bankMapper.countCompanyAccountNo(accountNo, excludeId == null ? 0L : excludeId);
            if (dup > 0) throw new BusinessValidationException("账号/账户编号已存在：" + accountNo);
        }
        if (request.getManagerId() == null) throw new BusinessValidationException("请选择账户管理人员");
        CtStaff manager = staffMapper.selectById(request.getManagerId());
        if (manager == null) throw new BusinessValidationException("账户管理人员不存在");
        Integer staffStatus = manager.getStatus();
        if (!Objects.equals(staffStatus, BizEnums.StaffStatus.PROBATION.getCode())
                && !Objects.equals(staffStatus, BizEnums.StaffStatus.ACTIVE.getCode())) {
            throw new BusinessValidationException("账户管理人员须为在职或试用员工");
        }
        BigDecimal opening = request.getOpeningBalance() == null ? BigDecimal.ZERO : request.getOpeningBalance();
        if (opening.signum() < 0) throw new BusinessValidationException("期初余额不能小于0");
        opening = opening.setScale(2, RoundingMode.HALF_UP);
        int status = request.getStatus() == null ? 1 : request.getStatus();
        if (status != 0 && status != 1) throw new BusinessValidationException("账户状态不正确");
        int isDefault = Integer.valueOf(1).equals(request.getIsDefault()) ? 1 : 0;
        String effDate = trim(request.getEffDate());
        if (StringUtils.hasText(effDate)) {
            try {
                LocalDate.parse(effDate);
            } catch (Exception e) {
                throw new BusinessValidationException("启用日期格式应为 yyyy-MM-dd");
            }
        } else {
            effDate = null;
        }
        String remark = trim(request.getRemark());
        if (remark != null && remark.length() > 200) remark = remark.substring(0, 200);
        Long useCompanyId = request.getUseCompanyId() == null ? 0L : request.getUseCompanyId();
        if (useCompanyId < 0) throw new BusinessValidationException("适用公司不正确");
        if (useCompanyId > 0) {
            if (CompanyContext.available() && !CompanyContext.get().crossCompany()) {
                Long home = CompanyContext.homeCompanyId();
                if (home == null || !home.equals(useCompanyId)) {
                    throw new BusinessValidationException("当前账号只能将公共账户指定为本公司使用");
                }
            }
            companyService.requireCompany(useCompanyId);
        }

        entity.setOwnerType(OWNER_COMPANY);
        entity.setOwnerId(OWNER_ID_COMPANY);
        entity.setAccountForm(form);
        entity.setAccountType(type);
        entity.setAccountName(accountName);
        entity.setBankName(bankName);
        entity.setBranchName(branchName);
        entity.setAccountNo(accountNo);
        entity.setCurrency(Constants.DefaultValue.CURRENCY_CNY);
        entity.setOpeningBalance(opening);
        entity.setManagerId(request.getManagerId());
        entity.setStatus(status);
        entity.setIsDefault(isDefault);
        entity.setEffDate(effDate);
        entity.setRemark(remark);
        entity.setUseCompanyId(useCompanyId);
    }

    /** 保证公司内部账户有且只有一个默认账户；无默认时取最早的启用账户。 */
    private void ensureDefault() {
        List<FinCompanyAccountStat> all = bankMapper.listCompanyAccountStats();
        if (all.isEmpty()) return;
        long defaultCount = all.stream().filter(item -> Integer.valueOf(1).equals(item.getIsDefault())).count();
        if (defaultCount == 1) return;
        if (defaultCount > 1) {
            // 异常数据兜底：只保留最早的一条默认
            FinCompanyAccountStat keep = all.stream().filter(item -> Integer.valueOf(1).equals(item.getIsDefault()))
                    .findFirst().orElse(null);
            if (keep != null) bankMapper.clearCompanyDefault(keep.getId());
            return;
        }
        all.stream().filter(item -> Integer.valueOf(1).equals(item.getStatus())).findFirst()
                .ifPresent(item -> bankMapper.setCompanyDefault(item.getId()));
    }

    /** 统计账户已有未删除流水条数。 */
    private long countFlows(Long accountId) {
        Long count = flowMapper.selectCount(new QueryWrapper<FinFlow>().eq("account_id", accountId));
        return count == null ? 0L : count;
    }

    /** 统计账户相关的资金调度申请数量；status 为空时统计全部状态。 */
    private long countTransfers(Long accountId, Integer status) {
        QueryWrapper<FinAccountTransfer> query = new QueryWrapper<>();
        query.eq("is_del", 0)
                .and(w -> w.eq("source_account_id", accountId).or().eq("target_account_id", accountId));
        if (status != null) query.eq("status", status);
        Long count = transferMapper.selectCount(query);
        return count == null ? 0L : count;
    }

    /** 查询账户当前实时余额（供收付款前余额校验与前端余额预览使用）。 */
    public BigDecimal currentBalance(Long accountId) {
        if (accountId == null) return BigDecimal.ZERO;
        return money(bankMapper.findCompanyAccountBalance(accountId));
    }

    /** 校验付款/费用支出账户余额是否足够，不足时抛出业务异常。 */
    public void validateSufficientBalance(Integer flowType, Long accountId, BigDecimal amount) {
        if (flowType == null || amount == null || amount.signum() <= 0) return;
        if (flowType != BizEnums.FinFlowType.PAYMENT.getCode()
                && flowType != BizEnums.FinFlowType.EXPENSE.getCode()) {
            return;
        }
        BigDecimal balance = currentBalance(accountId);
        if (balance.compareTo(amount) < 0) {
            BigDecimal gap = amount.subtract(balance).setScale(2, RoundingMode.HALF_UP);
            throw new BusinessValidationException("付款账户余额不足，当前余额 " + balance.setScale(2, RoundingMode.HALF_UP).toPlainString()
                    + "，还差 " + gap.toPlainString() + "，请更换账户或先做账户调度");
        }
    }

    private CurrentUser context() {
        LoginUserContext.LoginUser user = LoginUserContext.get();
        if (user == null || user.id() == null) {
            throw new BusinessValidationException("登录状态已失效，请重新登录");
        }
        CtStaff staff = staffMapper.selectById(user.id());
        if (staff == null) throw new BusinessValidationException("当前账号未关联员工档案");
        List<CtRole> roles = authorizationService.effectiveRoles(user.id());
        Set<Long> roleIds = roles.stream().map(CtRole::getId).collect(Collectors.toSet());
        Set<String> roleCodes = roles.stream().map(CtRole::getRoleCode).collect(Collectors.toSet());
        boolean allData = roleCodes.contains(Constants.RoleCode.ADMIN) || roleCodes.contains(Constants.RoleCode.BOSS);
        return new CurrentUser(user.id(), staff.getStaffName(), roleIds, allData);
    }

    private String nowText() {
        return LocalDateTime.now().format(DATE_TIME);
    }

    private Long currentUserId() {
        LoginUserContext.LoginUser user = LoginUserContext.get();
        return user == null ? null : user.id();
    }

    private BigDecimal money(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private String trim(String value) {
        return value == null ? null : value.trim();
    }

    private String truncate(String text, int maxLength) {
        if (text == null) return null;
        return text.length() <= maxLength ? text : text.substring(0, maxLength);
    }

    /** 当前登录用户及有效角色，用于调度审批人判断。 */
    private record CurrentUser(Long userId, String userName, Set<Long> roleIds, boolean allData) {
    }

    /** 校验通过的调度申请草稿。 */
    private record TransferDraft(SysBank target, SysBank source, BigDecimal amount, String date,
                                 String reason, SysApprovalFlow flow, List<SysApprovalFlowNode> nodes) {
    }
}
