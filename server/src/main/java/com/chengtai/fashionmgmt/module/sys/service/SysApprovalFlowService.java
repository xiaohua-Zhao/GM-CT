package com.chengtai.fashionmgmt.module.sys.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chengtai.fashionmgmt.common.AbstractBaseService;
import com.chengtai.fashionmgmt.common.BusinessValidationException;
import com.chengtai.fashionmgmt.common.enums.ApprovalBizTypes;
import com.chengtai.fashionmgmt.common.enums.BizEnums;
import com.chengtai.fashionmgmt.module.auth.context.CompanyContext;
import com.chengtai.fashionmgmt.module.auth.context.LoginUserContext;
import com.chengtai.fashionmgmt.module.auth.security.AuthorizationService;
import com.chengtai.fashionmgmt.module.ct.service.CompanyService;
import com.chengtai.fashionmgmt.module.ct.entity.CtDept;
import com.chengtai.fashionmgmt.module.ct.entity.CtRole;
import com.chengtai.fashionmgmt.module.ct.entity.CtStaff;
import com.chengtai.fashionmgmt.module.ct.mapper.CtDeptMapper;
import com.chengtai.fashionmgmt.module.ct.mapper.CtRoleMapper;
import com.chengtai.fashionmgmt.module.ct.mapper.CtStaffMapper;
import com.chengtai.fashionmgmt.module.approval.service.ApprovalBizProvider;
import com.chengtai.fashionmgmt.module.sys.dto.ApprovalFlowNodeRequest;
import com.chengtai.fashionmgmt.module.sys.dto.ApprovalFlowOptionResponse;
import com.chengtai.fashionmgmt.module.sys.dto.ApprovalFlowSaveRequest;
import com.chengtai.fashionmgmt.module.sys.entity.SysApprovalFlow;
import com.chengtai.fashionmgmt.module.sys.entity.SysApprovalFlowNode;
import com.chengtai.fashionmgmt.module.sys.entity.SysCommon;
import com.chengtai.fashionmgmt.module.sys.mapper.SysApprovalFlowMapper;
import com.chengtai.fashionmgmt.module.sys.mapper.SysApprovalFlowNodeMapper;
import com.chengtai.fashionmgmt.module.sys.mapper.SysCommonMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.sourceforge.pinyin4j.PinyinHelper;
import net.sourceforge.pinyin4j.format.HanyuPinyinCaseType;
import net.sourceforge.pinyin4j.format.HanyuPinyinOutputFormat;
import net.sourceforge.pinyin4j.format.HanyuPinyinToneType;
import net.sourceforge.pinyin4j.format.HanyuPinyinVCharType;
import net.sourceforge.pinyin4j.format.exception.BadHanyuPinyinOutputFormatCombination;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.ObjectUtils;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/** 审批流配置服务：主信息维护、节点校验、启停与删除限制。 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SysApprovalFlowService extends AbstractBaseService<SysApprovalFlowMapper, SysApprovalFlow> {
    private static final int MAX_NODES = 20;
    /** 审批流程编码固定后缀。 */
    private static final String FLOW_CODE_SUFFIX = "APPROVAL";
    /** 流程名称简称最大长度，避免编码过长。 */
    private static final int FLOW_NAME_PREFIX_MAX = 4;
    /** 使用类型字典编码，新增使用类型时在公共信息管理维护该字典即可，无需改代码。 */
    private static final String DICT_APPROVAL_BIZ_TYPE = "APPROVAL_BIZ_TYPE";
    /** 使用类型未配置扩展值时，按字典名称拼音首字母提取前缀的最大位数。 */
    private static final int BIZ_PREFIX_MAX = 2;
    /** 使用类型扩展值作为前缀时的最大长度。 */
    private static final int BIZ_PREFIX_EXT_MAX = 6;
    /** 使用类型字典缺失或名称无法生成前缀时的兜底前缀。 */
    private static final String BIZ_PREFIX_FALLBACK = "SP";
    /** 生成简称时先剔除的业务/审批通用词，按长词优先匹配。 */
    private static final List<String> FLOW_NAME_NOISE_WORDS = List.of(
            "订单记录", "审批流程", "审批流", "审批", "流程", "报账", "财务");
    private static final HanyuPinyinOutputFormat PINYIN_FORMAT = createPinyinFormat();

    private final SysApprovalFlowMapper flowMapper;
    private final SysApprovalFlowNodeMapper nodeMapper;
    private final CtRoleMapper roleMapper;
    private final CtStaffMapper staffMapper;
    private final CtDeptMapper deptMapper;
    private final CompanyService companyService;
    private final SysCommonMapper commonMapper;
    private final AuthorizationService authorizationService;
    /** 各业务模块的审批流使用统计提供者（报账、公共账户等），避免 sys 反向依赖 fin */
    private final java.util.List<ApprovalBizProvider> bizProviders;

    /** 分页查询审批流主信息（按公司维度过滤），并回填节点、使用次数和操作标记。 */
    public IPage<SysApprovalFlow> pageFlows(long current, long size, String keyword, Integer flowType, Integer status) {
        return pageFlows(current, size, keyword, flowType, status, null);
    }

    /**
     * 分页查询审批流：当前处于指定公司时只查该公司；跨公司用户在「全部公司」视图可查看全部，
     * 并支持按 companyId 可选筛选（非跨公司用户传入其他公司会被强制忽略）。
     */
    public IPage<SysApprovalFlow> pageFlows(long current, long size, String keyword, Integer flowType, Integer status,
                                           Long companyId) {
        long pageNo = current < 1 ? 1 : current;
        long pageSize = size < 1 ? 10 : Math.min(size, 100);
        QueryWrapper<SysApprovalFlow> query = new QueryWrapper<SysApprovalFlow>()
                .eq("is_del", 0);
        Long filterCompanyId = null;
        if (CompanyContext.available()) {
            if (CompanyContext.isAllCompanies()) {
                filterCompanyId = companyId;
            } else {
                filterCompanyId = CompanyContext.filterCompanyId();
            }
        } else {
            filterCompanyId = companyId;
        }
        if (filterCompanyId != null && filterCompanyId > 0) {
            query.eq("company_id", filterCompanyId);
        }
        if (StringUtils.hasText(keyword)) {
            String value = keyword.trim();
            query.and(wrapper -> wrapper.like("flow_code", value).or().like("flow_name", value));
        }
        if (flowType != null) query.eq("flow_type", flowType);
        if (status != null) query.eq("status", status);
        query.orderByDesc("created_at", "flow_id");
        IPage<SysApprovalFlow> result = page(new Page<>(pageNo, pageSize), query);
        enrich(result.getRecords(), true);
        log.info("[APPROVAL_FLOW][PAGE][OUT] total={} records={}", result.getTotal(), result.getRecords().size());
        return result;
    }

    /** 当前写入公司已启用的某业务类型审批流（用于报账/公共账户等单据选择与校验）。 */
    public List<SysApprovalFlow> enabledFlows(String bizTypeCode) {
        Long companyId = CompanyContext.available() ? CompanyContext.currentWriteCompanyId() : null;
        if (companyId == null || companyId <= 0) return List.of();
        return flowMapper.selectList(new QueryWrapper<SysApprovalFlow>()
                .eq("company_id", companyId)
                .eq("biz_type_code", bizTypeCode)
                .eq("status", BizEnums.ApprovalFlowStatus.ENABLED.getCode())
                .eq("is_del", 0)
                .orderByAsc("flow_id"));
    }

    /**
     * 按业务类型与公司查询启用审批流。
     * @param companyId 为空时取当前写入公司；不存在启用流程返回 null，不抛异常（由调用方给出业务提示）
     */
    public SysApprovalFlow findEnabledFlow(String bizTypeCode, Long companyId) {
        Long targetCompanyId = companyId != null && companyId > 0
                ? companyId : (CompanyContext.available() ? CompanyContext.currentWriteCompanyId() : null);
        if (!StringUtils.hasText(bizTypeCode) || targetCompanyId == null || targetCompanyId <= 0) return null;
        return flowMapper.selectOne(new QueryWrapper<SysApprovalFlow>()
                .eq("company_id", targetCompanyId)
                .eq("biz_type_code", bizTypeCode)
                .eq("status", BizEnums.ApprovalFlowStatus.ENABLED.getCode())
                .eq("is_del", 0)
                .orderByAsc("flow_id")
                .last("LIMIT 1"));
    }

    /** 查询审批流详情（含节点）。 */
    public SysApprovalFlow detail(Long id) {
        SysApprovalFlow flow = requireFlow(id);
        enrich(List.of(flow), true);
        return flow;
    }

    /** 新增审批流，初始状态不可被单据选用。 */
    @Transactional
    public SysApprovalFlow create(ApprovalFlowSaveRequest request) {
        log.info("[APPROVAL_FLOW][CREATE][IN] request={}", request);
        validateMain(request);
        Long companyId = resolveRequestCompanyId(request.getCompanyId());
        List<SysApprovalFlowNode> nodes = buildNodes(request);
        SysApprovalFlow entity = new SysApprovalFlow();
        applyMain(entity, request);
        entity.setCompanyId(companyId);
        entity.setBizTypeCode(resolveBizTypeCode(request));
        // 审批流程编码自动生成：业务类型前缀 + 流程名简称 + APPROVAL
        entity.setFlowCode(generateFlowCode(request.getFlowType(), request.getFlowName()));
        entity.setStatus(BizEnums.ApprovalFlowStatus.INITIAL.getCode());
        entity.setCreatedBy(currentUserId());
        flowMapper.insert(entity);
        saveNodes(entity.getId(), nodes);
        log.info("[APPROVAL_FLOW][CREATE][OUT] id={} code={} nodes={}", entity.getId(), entity.getFlowCode(), nodes.size());
        return detail(entity.getId());
    }

    /** 编辑审批流：存在正在审批中的单据时禁止编辑并提示。 */
    @Transactional
    public SysApprovalFlow update(Long id, ApprovalFlowSaveRequest request) {
        log.info("[APPROVAL_FLOW][UPDATE][IN] id={} request={}", id, request);
        SysApprovalFlow existing = requireFlow(id);
        long running = runningCount(id);
        if (running > 0) {
            throw new BusinessValidationException("该审批流存在 " + running + " 张正在审批中的单据，暂不能编辑");
        }
        validateMain(request);
        Long targetCompanyId = resolveRequestCompanyId(request.getCompanyId());
        String newBizTypeCode = resolveBizTypeCode(request);
        long used = usedCount(id);
        String oldBizTypeCode = StringUtils.hasText(existing.getBizTypeCode())
                ? existing.getBizTypeCode() : ApprovalBizTypes.fromFlowType(existing.getFlowType());
        if (used > 0 && (!Objects.equals(oldBizTypeCode, newBizTypeCode)
                || !Objects.equals(existing.getFlowType(), request.getFlowType()))) {
            throw new BusinessValidationException("该审批流已被 " + used + " 张单据使用，不能修改使用类型");
        }
        if (used > 0 && !Objects.equals(existing.getCompanyId(), targetCompanyId)) {
            throw new BusinessValidationException("该审批流已被 " + used + " 张单据使用，不能修改适用公司");
        }
        if (BizEnums.ApprovalFlowStatus.ENABLED.matches(existing.getStatus())) {
            ensureNoEnabledConflict(newBizTypeCode, targetCompanyId, id);
        }
        List<SysApprovalFlowNode> nodes = buildNodes(request);
        applyMain(existing, request);
        existing.setCompanyId(targetCompanyId);
        existing.setBizTypeCode(newBizTypeCode);
        flowMapper.updateById(existing);
        nodeMapper.delete(new QueryWrapper<SysApprovalFlowNode>().eq("flow_id", id));
        saveNodes(id, nodes);
        log.info("[APPROVAL_FLOW][UPDATE][OUT] id={} nodes={}", id, nodes.size());
        return detail(id);
    }

    /** 启动/启用审批流：校验节点中的角色、人员当前均可用。 */
    @Transactional
    public SysApprovalFlow enable(Long id) {
        log.info("[APPROVAL_FLOW][ENABLE][IN] id={}", id);
        SysApprovalFlow existing = requireFlow(id);
        if (BizEnums.ApprovalFlowStatus.ENABLED.matches(existing.getStatus())) {
            return detail(id);
        }
        List<SysApprovalFlowNode> nodes = listNodes(id);
        if (nodes.isEmpty()) {
            throw new BusinessValidationException("请先配置审批节点后再启动");
        }
        String bizTypeCode = StringUtils.hasText(existing.getBizTypeCode())
                ? existing.getBizTypeCode() : ApprovalBizTypes.fromFlowType(existing.getFlowType());
        ensureNoEnabledConflict(bizTypeCode, existing.getCompanyId(), id);
        Set<Long> activeRoleIds = roleMapper.selectList(new QueryWrapper<CtRole>()
                        .eq("status", 1).eq("is_del", 0))
                .stream().map(CtRole::getId).collect(Collectors.toSet());
        Map<Long, Long> roleMemberCount = roleMemberCount();
        for (SysApprovalFlowNode node : nodes) {
            if (Objects.equals(node.getAssignType(), BizEnums.ApprovalAssignMode.ROLE.getCode())) {
                if (node.getRoleId() == null || !activeRoleIds.contains(node.getRoleId())) {
                    throw new BusinessValidationException("节点【" + node.getNodeName() + "】的角色不存在或已停用，请编辑后再启动");
                }
                if (roleMemberCount.getOrDefault(node.getRoleId(), 0L) == 0L) {
                    throw new BusinessValidationException("节点【" + node.getNodeName() + "】的角色【"
                            + node.getRoleName() + "】下没有可用人员，无法启动");
                }
            } else {
                CtStaff staff = node.getStaffId() == null ? null : staffMapper.selectById(node.getStaffId());
                if (!isActive(staff)) {
                    throw new BusinessValidationException("节点【" + node.getNodeName() + "】的人员不存在或已停用，请编辑后再启动");
                }
            }
        }
        existing.setStatus(BizEnums.ApprovalFlowStatus.ENABLED.getCode());
        flowMapper.updateById(existing);
        log.info("[APPROVAL_FLOW][ENABLE][OUT] id={} code={}", id, existing.getFlowCode());
        return detail(id);
    }

    /** 停用审批流：停用后不可被新单据选用，正在审批中的单据按已快照节点继续流转。 */
    @Transactional
    public SysApprovalFlow disable(Long id) {
        log.info("[APPROVAL_FLOW][DISABLE][IN] id={}", id);
        SysApprovalFlow existing = requireFlow(id);
        if (!BizEnums.ApprovalFlowStatus.ENABLED.matches(existing.getStatus())) {
            throw new BusinessValidationException("只有已启用的审批流可以停用");
        }
        existing.setStatus(BizEnums.ApprovalFlowStatus.DISABLED.getCode());
        flowMapper.updateById(existing);
        log.info("[APPROVAL_FLOW][DISABLE][OUT] id={} code={}", id, existing.getFlowCode());
        return detail(id);
    }

    /** 删除审批流：已被任何单据使用过只能停用；启用中的需先停用。 */
    @Transactional
    public boolean delete(Long id) {
        log.info("[APPROVAL_FLOW][DELETE][IN] id={}", id);
        SysApprovalFlow existing = requireFlow(id);
        long used = usedCount(id);
        if (used > 0) {
            throw new BusinessValidationException("该审批流已被 " + used + " 张单据使用，只能停用，不能删除");
        }
        if (BizEnums.ApprovalFlowStatus.ENABLED.matches(existing.getStatus())) {
            throw new BusinessValidationException("请先停用该审批流后再删除");
        }
        nodeMapper.delete(new QueryWrapper<SysApprovalFlowNode>().eq("flow_id", id));
        flowMapper.deleteById(id);
        log.info("[APPROVAL_FLOW][DELETE][OUT] id={} code={}", id, existing.getFlowCode());
        return true;
    }

    /** 配置页面下拉数据：启用角色（含角色下人员）和在职人员。 */
    public ApprovalFlowOptionResponse options() {
        ApprovalFlowOptionResponse response = new ApprovalFlowOptionResponse();
        List<CtRole> roles = roleMapper.selectList(new QueryWrapper<CtRole>()
                .eq("status", 1).eq("is_del", 0).orderByAsc("sort_no", "role_id"));
        List<CtStaff> staffs = staffMapper.selectList(new QueryWrapper<CtStaff>()
                .in("status", 1, 2).eq("is_del", 0).orderByAsc("staff_code"));
        Map<Long, String> deptNames = new HashMap<>();
        deptMapper.selectList(new QueryWrapper<CtDept>().eq("is_del", 0))
                .forEach(dept -> deptNames.put(dept.getId(), dept.getDeptName()));

        Map<Long, ApprovalFlowOptionResponse.RoleOption> roleMap = new LinkedHashMap<>();
        for (CtRole role : roles) {
            ApprovalFlowOptionResponse.RoleOption option = new ApprovalFlowOptionResponse.RoleOption();
            option.setId(role.getId());
            option.setRoleCode(role.getRoleCode());
            option.setRoleName(role.getRoleName());
            roleMap.put(role.getId(), option);
            response.getRoles().add(option);
        }
        for (CtStaff staff : staffs) {
            ApprovalFlowOptionResponse.StaffOption option = new ApprovalFlowOptionResponse.StaffOption();
            option.setId(staff.getId());
            option.setStaffCode(staff.getStaffCode());
            option.setStaffName(staff.getStaffName());
            option.setLoginName(staff.getLoginName());
            option.setDeptId(staff.getDeptId());
            option.setDeptName(deptNames.get(staff.getDeptId()));
            response.getStaffs().add(option);
        }
        Map<Long, List<CtRole>> staffRoles = authorizationService.effectiveRolesBatch(
                staffs.stream().map(CtStaff::getId).toList());
        for (ApprovalFlowOptionResponse.StaffOption option : response.getStaffs()) {
            for (CtRole role : staffRoles.getOrDefault(option.getId(), List.of())) {
                ApprovalFlowOptionResponse.RoleOption roleOption = roleMap.get(role.getId());
                if (roleOption != null) roleOption.getStaffs().add(option);
            }
        }
        return response;
    }

    /** 查询某审批流的节点列表，按顺序返回。 */
    public List<SysApprovalFlowNode> listNodes(Long flowId) {
        return nodeMapper.selectList(new QueryWrapper<SysApprovalFlowNode>()
                .eq("flow_id", flowId).eq("is_del", 0)
                .orderByAsc("seq_no", "node_id"));
    }

    /** 已被单据引用的总次数（由各业务提供者汇总，用于删除限制）。 */
    public long usedCount(Long flowId) {
        long total = 0L;
        for (ApprovalBizProvider provider : bizProviders) {
            total += provider.countUsed(flowId);
        }
        return total;
    }

    /** 正在审批中的单据数量（由各业务提供者汇总，用于编辑限制）。 */
    public long runningCount(Long flowId) {
        long total = 0L;
        for (ApprovalBizProvider provider : bizProviders) {
            total += provider.countRunning(flowId);
        }
        return total;
    }

    private void enrich(List<SysApprovalFlow> flows, boolean withNodes) {
        if (flows == null || flows.isEmpty()) return;
        List<Long> flowIds = flows.stream().map(SysApprovalFlow::getId).filter(Objects::nonNull).toList();
        Map<Long, List<SysApprovalFlowNode>> nodeMap = new HashMap<>();
        if (withNodes && !flowIds.isEmpty()) {
            nodeMapper.selectList(new QueryWrapper<SysApprovalFlowNode>()
                            .in("flow_id", flowIds).eq("is_del", 0)
                            .orderByAsc("seq_no", "node_id"))
                    .forEach(node -> nodeMap.computeIfAbsent(node.getFlowId(), key -> new ArrayList<>()).add(node));
        }
        List<Long> creatorIds = flows.stream().map(SysApprovalFlow::getCreatedBy)
                .filter(Objects::nonNull).distinct().toList();
        Map<Long, String> creatorNames = new HashMap<>();
        if (!creatorIds.isEmpty()) {
            staffMapper.selectBatchIds(creatorIds).forEach(staff -> creatorNames.put(staff.getId(), staff.getStaffName()));
        }
        Map<Long, Long> usedMap = new HashMap<>();
        Map<Long, Long> runningMap = new HashMap<>();
        if (!flowIds.isEmpty()) {
            for (ApprovalBizProvider provider : bizProviders) {
                provider.countUsedByFlowIds(flowIds).forEach((flowId, count) ->
                        usedMap.merge(flowId, count, Long::sum));
                provider.countRunningByFlowIds(flowIds).forEach((flowId, count) ->
                        runningMap.merge(flowId, count, Long::sum));
            }
        }
        for (SysApprovalFlow flow : flows) {
            flow.setNodes(nodeMap.getOrDefault(flow.getId(), new ArrayList<>()));
            flow.setCompanyName(flow.getCompanyId() == null ? null : companyService.companyName(flow.getCompanyId()));
            long used = usedMap.getOrDefault(flow.getId(), 0L);
            long running = runningMap.getOrDefault(flow.getId(), 0L);
            flow.setUsedCount(used);
            flow.setRunningCount(running);
            flow.setCreatorName(creatorNames.get(flow.getCreatedBy()));
            flow.setCanEdit(running == 0);
            flow.setCanDelete(used == 0 && !BizEnums.ApprovalFlowStatus.ENABLED.matches(flow.getStatus()));
        }
    }

    /** 业务类型编码：优先取请求值并规范化，为空时按使用类型推导。 */
    private String resolveBizTypeCode(ApprovalFlowSaveRequest request) {
        if (StringUtils.hasText(request.getBizTypeCode())) {
            String normalized = ApprovalBizTypes.normalize(request.getBizTypeCode());
            if (normalized == null) {
                throw new BusinessValidationException("业务类型编码只能由字母、数字、下划线组成，长度 2~40");
            }
            return normalized;
        }
        return ApprovalBizTypes.fromFlowType(request.getFlowType());
    }

    private void validateMain(ApprovalFlowSaveRequest request) {
        if (request == null) throw new BusinessValidationException("审批流内容不能为空");
        if (!StringUtils.hasText(request.getFlowName())) throw new BusinessValidationException("请填写审批流程名称");
        if (request.getFlowName().trim().length() > 100)
            throw new BusinessValidationException("审批流程名称不能超过100个字符");
        if (ObjectUtils.isEmpty(request.getFlowType())) throw new BusinessValidationException("请选择正确的使用类型");

        if (request.getAssignMode() == null
            || (!Objects.equals(request.getAssignMode(), BizEnums.ApprovalAssignMode.ROLE.getCode())
            && !Objects.equals(request.getAssignMode(), BizEnums.ApprovalAssignMode.STAFF.getCode())
            && !Objects.equals(request.getAssignMode(), BizEnums.ApprovalAssignMode.CUSTOM.getCode()))) {
            throw new BusinessValidationException("请选择按角色、按人员或节点自定义配置");
        }
        if (request.getRemark() != null && request.getRemark().trim().length() > 500) {
            throw new BusinessValidationException("备注不能超过500个字符");
        }
    }

    private void applyMain(SysApprovalFlow entity, ApprovalFlowSaveRequest request) {
        entity.setFlowName(request.getFlowName().trim());
        entity.setFlowType(request.getFlowType());
        entity.setAssignMode(request.getAssignMode());
        entity.setRemark(StringUtils.hasText(request.getRemark()) ? request.getRemark().trim() : null);
    }

    /**
     * 自动生成审批流程编码：使用类型前缀 + 流程名简称 + APPROVAL，
     * 例如「报账出纳审批流」生成 BZ_CN_APPROVAL；重名时在简称后追加序号（BZ_CN2_APPROVAL）。
     * 使用类型前缀取自公共信息管理 APPROVAL_BIZ_TYPE 字典，新增使用类型不需要改代码。
     */
    private String generateFlowCode(Integer flowType, String flowName) {
        String bizPrefix = resolveBizPrefix(flowType);
        String shortName = flowNameShortPrefix(flowName);
        for (int seq = 1; seq <= 999; seq++) {
            String number = seq == 1 ? "" : String.valueOf(seq);
            String middle = shortName.isEmpty() ? number : shortName + number;
            String code = middle.isEmpty()
                    ? bizPrefix + "_" + FLOW_CODE_SUFFIX
                    : bizPrefix + "_" + middle + "_" + FLOW_CODE_SUFFIX;
            if (code.length() > 40) throw new BusinessValidationException("生成的审批流程编码超过40个字符，请简化审批流程名称");
            if (!codeExists(code, null)) return code;
        }
        throw new BusinessValidationException("审批流程编码生成失败，请调整审批流程名称");
    }

    /**
     * 解析审批流编码的使用类型前缀：取公共信息管理 APPROVAL_BIZ_TYPE 字典项，
     * 优先使用扩展值（如 BZ），未配置扩展值时按字典名称拼音首字母自动生成（如 报账 → BZ）。
     * 新增使用类型只需在公共信息管理中新增字典项，必要时填写扩展值即可。
     */
    private String resolveBizPrefix(Integer flowType) {
        SysCommon dict = flowType == null ? null : commonMapper.selectOne(new QueryWrapper<SysCommon>()
                .eq("dict_type", DICT_APPROVAL_BIZ_TYPE)
                .eq("dict_code", String.valueOf(flowType))
                .eq("is_del", 0)
                .eq("status", 1)
                .last("LIMIT 1"));
        if (dict == null) {
            throw new BusinessValidationException("审批流使用类型不存在或已停用，请先在公共信息管理中维护");
        }
        String prefix = normalizePrefix(dict.getExtValue(), BIZ_PREFIX_EXT_MAX);
        if (!prefix.isEmpty()) return prefix;
        prefix = pinyinInitials(dict.getDictName(), BIZ_PREFIX_MAX);
        return prefix.isEmpty() ? BIZ_PREFIX_FALLBACK : prefix;
    }

    /** 提取流程名简称：剔除报账/财务/审批流等通用词后，取剩余汉字和字母数字的拼音/字母首字，最多4位。 */
    private String flowNameShortPrefix(String flowName) {
        if (!StringUtils.hasText(flowName)) return "";
        String cleaned = flowName.trim();
        for (String word : FLOW_NAME_NOISE_WORDS) {
            cleaned = cleaned.replace(word, "");
        }
        return pinyinInitials(cleaned, FLOW_NAME_PREFIX_MAX);
    }

    /** 取文本中汉字拼音首字母和字母数字的大写首字，达到 maxLen 后停止。 */
    private String pinyinInitials(String text, int maxLen) {
        if (!StringUtils.hasText(text)) return "";
        StringBuilder builder = new StringBuilder();
        for (char ch : text.trim().toCharArray()) {
            if (Character.UnicodeScript.of(ch) == Character.UnicodeScript.HAN) {
                try {
                    String[] pinyins = PinyinHelper.toHanyuPinyinStringArray(ch, PINYIN_FORMAT);
                    if (pinyins != null && pinyins.length > 0 && !pinyins[0].isEmpty()) {
                        builder.append(Character.toUpperCase(pinyins[0].charAt(0)));
                    }
                } catch (BadHanyuPinyinOutputFormatCombination ignored) {
                    // 格式固定正确，忽略异常
                }
            } else if (Character.isLetterOrDigit(ch)) {
                builder.append(Character.toUpperCase(ch));
            }
            if (builder.length() >= maxLen) break;
        }
        return builder.toString();
    }

    /** 清洗字典扩展值作为编码前缀：仅保留 ASCII 字母数字并转大写，避免生成非法编码。 */
    private String normalizePrefix(String value, int maxLen) {
        if (!StringUtils.hasText(value)) return "";
        StringBuilder builder = new StringBuilder();
        for (char ch : value.trim().toCharArray()) {
            if (ch < 128 && Character.isLetterOrDigit(ch)) {
                builder.append(Character.toUpperCase(ch));
            }
            if (builder.length() >= maxLen) break;
        }
        return builder.toString();
    }

    private static HanyuPinyinOutputFormat createPinyinFormat() {
        HanyuPinyinOutputFormat format = new HanyuPinyinOutputFormat();
        format.setCaseType(HanyuPinyinCaseType.LOWERCASE);
        format.setToneType(HanyuPinyinToneType.WITHOUT_TONE);
        format.setVCharType(HanyuPinyinVCharType.WITH_V);
        return format;
    }

    /** 审批流编码唯一索引覆盖已逻辑删除的记录，因此查重必须包含已删除记录，避免删除后重建同名流触发唯一键冲突。 */
    private boolean codeExists(String code, Long excludeId) {
        return flowMapper.countCodeIncludingDeleted(code, excludeId) > 0;
    }

    /** 校验并整理节点列表：节点自定义方式按节点 assignType 判断，否则统一取流程配置方式；角色/人员必须有效。 */
    private List<SysApprovalFlowNode> buildNodes(ApprovalFlowSaveRequest request) {
        List<ApprovalFlowNodeRequest> requests = request.getNodes();
        if (requests == null || requests.isEmpty()) throw new BusinessValidationException("请至少配置一个审批节点");
        if (requests.size() > MAX_NODES) throw new BusinessValidationException("审批节点最多 " + MAX_NODES + " 个");
        int flowMode = request.getAssignMode();
        boolean customMode = Objects.equals(flowMode, BizEnums.ApprovalAssignMode.CUSTOM.getCode());
        List<SysApprovalFlowNode> nodes = new ArrayList<>();
        for (int i = 0; i < requests.size(); i++) {
            ApprovalFlowNodeRequest item = requests.get(i);
            if (item == null) throw new BusinessValidationException("第 " + (i + 1) + " 个审批节点不能为空");
            SysApprovalFlowNode node = new SysApprovalFlowNode();
            node.setSeqNo(i + 1);
            int assignType = customMode
                    ? (item.getAssignType() == null ? BizEnums.ApprovalAssignMode.ROLE.getCode() : item.getAssignType())
                    : flowMode;
            if (!Objects.equals(assignType, BizEnums.ApprovalAssignMode.ROLE.getCode())
                    && !Objects.equals(assignType, BizEnums.ApprovalAssignMode.STAFF.getCode())) {
                throw new BusinessValidationException("第 " + (i + 1) + " 个节点请选择按角色或按人员审批");
            }
            node.setAssignType(assignType);
            String name = StringUtils.hasText(item.getNodeName()) ? item.getNodeName().trim() : null;
            if (Objects.equals(assignType, BizEnums.ApprovalAssignMode.ROLE.getCode())) {
                if (item.getRoleId() == null) throw new BusinessValidationException("第 " + (i + 1) + " 个节点请选择角色");
                CtRole role = roleMapper.selectOne(new QueryWrapper<CtRole>()
                        .eq("role_id", item.getRoleId()).eq("status", 1).eq("is_del", 0).last("LIMIT 1"));
                if (role == null) {
                    throw new BusinessValidationException("第 " + (i + 1) + " 个节点的角色不存在或已停用");
                }
                node.setRoleId(role.getId());
                node.setRoleName(role.getRoleName());
                if (name == null) name = role.getRoleName();
            } else {
                if (item.getStaffId() == null) throw new BusinessValidationException("第 " + (i + 1) + " 个节点请选择人员");
                CtStaff staff = staffMapper.selectById(item.getStaffId());
                if (!isActive(staff)) throw new BusinessValidationException("第 " + (i + 1) + " 个节点的人员不存在或已停用");
                node.setStaffId(staff.getId());
                node.setStaffName(staff.getStaffName());
                if (name == null) name = staff.getStaffName();
            }
            if (name.length() > 100) throw new BusinessValidationException("节点名称不能超过100个字符");
            node.setNodeName(name);
            nodes.add(node);
        }
        return nodes;
    }

    private void saveNodes(Long flowId, List<SysApprovalFlowNode> nodes) {
        for (SysApprovalFlowNode node : nodes) {
            node.setId(null);
            node.setFlowId(flowId);
            node.setCreatedBy(currentUserId());
            nodeMapper.insert(node);
        }
    }

    /** 统计每个启用角色下的有效人员数量（含部门继承角色）。 */
    private Map<Long, Long> roleMemberCount() {
        Map<Long, Long> result = new HashMap<>();
        List<CtStaff> staffs = staffMapper.selectList(new QueryWrapper<CtStaff>()
                .in("status", 1, 2).eq("is_del", 0));
        Map<Long, List<CtRole>> staffRoles = authorizationService.effectiveRolesBatch(
                staffs.stream().map(CtStaff::getId).toList());
        for (CtStaff staff : staffs) {
            for (CtRole role : staffRoles.getOrDefault(staff.getId(), List.of())) {
                result.merge(role.getId(), 1L, Long::sum);
            }
        }
        return result;
    }

    private SysApprovalFlow requireFlow(Long id) {
        SysApprovalFlow flow = id == null ? null : flowMapper.selectById(id);
        if (flow == null) throw new BusinessValidationException("审批流不存在或已删除");
        if (CompanyContext.available()) {
            Long selected = CompanyContext.selectedCompanyId();
            Long home = CompanyContext.homeCompanyId();
            Long scopeCompanyId = selected != null && selected > 0 ? selected : (selected != null && selected == 0L ? null : home);
            if (scopeCompanyId != null && scopeCompanyId > 0
                    && flow.getCompanyId() != null && !Objects.equals(flow.getCompanyId(), scopeCompanyId)) {
                throw new BusinessValidationException("该审批流不属于当前公司，请切换到对应公司后再操作");
            }
        }
        return flow;
    }

    /** 解析并校验审批流适用公司：未传默认当前写入公司；非跨公司用户只能选择本公司。 */
    private Long resolveRequestCompanyId(Long requestCompanyId) {
        Long companyId = requestCompanyId;
        if (companyId == null || companyId <= 0) {
            companyId = CompanyContext.available() ? CompanyContext.currentWriteCompanyId() : null;
        }
        if (companyId == null || companyId <= 0) {
            throw new BusinessValidationException("请选择适用公司");
        }
        if (CompanyContext.available()) {
            Long home = CompanyContext.homeCompanyId();
            if (!CompanyContext.get().crossCompany() && !Objects.equals(companyId, home)) {
                throw new BusinessValidationException("当前账号只能配置本公司的审批流");
            }
        }
        companyService.requireCompany(companyId);
        return companyId;
    }

    /** 同一公司、同一业务类型只允许存在一条已启用审批流。 */
    private void ensureNoEnabledConflict(String bizTypeCode, Long companyId, Long excludeFlowId) {
        QueryWrapper<SysApprovalFlow> query = new QueryWrapper<SysApprovalFlow>()
                .eq("is_del", 0)
                .eq("company_id", companyId)
                .eq("biz_type_code", bizTypeCode)
                .eq("status", BizEnums.ApprovalFlowStatus.ENABLED.getCode());
        if (excludeFlowId != null) query.ne("flow_id", excludeFlowId);
        SysApprovalFlow conflict = flowMapper.selectOne(query.last("LIMIT 1"));
        if (conflict != null) {
            throw new BusinessValidationException("该公司已存在启用的【" + conflict.getFlowName()
                    + "】审批流，同一公司同一业务类型只能启用一条审批流");
        }
    }

    private boolean isActive(CtStaff staff) {
        return staff != null && (Objects.equals(staff.getStatus(), 1) || Objects.equals(staff.getStatus(), 2));
    }

    private Long currentUserId() {
        LoginUserContext.LoginUser user = LoginUserContext.get();
        return user == null ? null : user.id();
    }
}
