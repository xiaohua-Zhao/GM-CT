package com.chengtai.fashionmgmt.module.sys.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chengtai.fashionmgmt.common.AbstractBaseService;
import com.chengtai.fashionmgmt.common.BusinessValidationException;
import com.chengtai.fashionmgmt.common.enums.BizEnums;
import com.chengtai.fashionmgmt.module.auth.context.LoginUserContext;
import com.chengtai.fashionmgmt.module.auth.security.AuthorizationService;
import com.chengtai.fashionmgmt.module.ct.entity.CtDept;
import com.chengtai.fashionmgmt.module.ct.entity.CtRole;
import com.chengtai.fashionmgmt.module.ct.entity.CtStaff;
import com.chengtai.fashionmgmt.module.ct.mapper.CtDeptMapper;
import com.chengtai.fashionmgmt.module.ct.mapper.CtRoleMapper;
import com.chengtai.fashionmgmt.module.ct.mapper.CtStaffMapper;
import com.chengtai.fashionmgmt.module.fin.mapper.FinReimburseMapper;
import com.chengtai.fashionmgmt.module.sys.dto.ApprovalFlowNodeRequest;
import com.chengtai.fashionmgmt.module.sys.dto.ApprovalFlowOptionResponse;
import com.chengtai.fashionmgmt.module.sys.dto.ApprovalFlowSaveRequest;
import com.chengtai.fashionmgmt.module.sys.entity.SysApprovalFlow;
import com.chengtai.fashionmgmt.module.sys.entity.SysApprovalFlowNode;
import com.chengtai.fashionmgmt.module.sys.mapper.SysApprovalFlowMapper;
import com.chengtai.fashionmgmt.module.sys.mapper.SysApprovalFlowNodeMapper;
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
    /** 生成简称时先剔除的业务/审批通用词，按长词优先匹配。 */
    private static final List<String> FLOW_NAME_NOISE_WORDS = List.of(
            "订单记录", "审批流程", "审批流", "审批", "流程", "报账", "财务");
    private static final HanyuPinyinOutputFormat PINYIN_FORMAT = createPinyinFormat();

    private final SysApprovalFlowMapper flowMapper;
    private final SysApprovalFlowNodeMapper nodeMapper;
    private final CtRoleMapper roleMapper;
    private final CtStaffMapper staffMapper;
    private final CtDeptMapper deptMapper;
    private final FinReimburseMapper reimburseMapper;
    private final AuthorizationService authorizationService;

    /** 分页查询审批流主信息，并回填节点、使用次数和操作标记。 */
    public IPage<SysApprovalFlow> pageFlows(long current, long size, String keyword, Integer flowType, Integer status) {
        long pageNo = current < 1 ? 1 : current;
        long pageSize = size < 1 ? 10 : Math.min(size, 100);
        QueryWrapper<SysApprovalFlow> query = new QueryWrapper<SysApprovalFlow>()
                .eq("is_del", 0);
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
        List<SysApprovalFlowNode> nodes = buildNodes(request);
        SysApprovalFlow entity = new SysApprovalFlow();
        applyMain(entity, request);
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
        long used = usedCount(id);
        if (used > 0 && !Objects.equals(existing.getFlowType(), request.getFlowType())) {
            throw new BusinessValidationException("该审批流已被 " + used + " 张单据使用，不能修改使用类型");
        }
        List<SysApprovalFlowNode> nodes = buildNodes(request);
        applyMain(existing, request);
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
            for (CtRole role : authorizationService.effectiveRoles(staff.getId())) {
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

    /** 已被单据引用的总次数（含已删除单据，用于删除限制）。 */
    public long usedCount(Long flowId) {
        Long count = reimburseMapper.countByFlow(flowId);
        return count == null ? 0L : count;
    }

    /** 正在审批中的单据数量（用于编辑限制）。 */
    public long runningCount(Long flowId) {
        Long count = reimburseMapper.countRunningByFlow(flowId);
        return count == null ? 0L : count;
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
        for (SysApprovalFlow flow : flows) {
            flow.setNodes(nodeMap.getOrDefault(flow.getId(), new ArrayList<>()));
            long used = usedCount(flow.getId());
            long running = runningCount(flow.getId());
            flow.setUsedCount(used);
            flow.setRunningCount(running);
            flow.setCreatorName(creatorNames.get(flow.getCreatedBy()));
            flow.setCanEdit(running == 0);
            flow.setCanDelete(used == 0 && !BizEnums.ApprovalFlowStatus.ENABLED.matches(flow.getStatus()));
        }
    }

    private void validateMain(ApprovalFlowSaveRequest request) {
        if (request == null) throw new BusinessValidationException("审批流内容不能为空");
        if (!StringUtils.hasText(request.getFlowName())) throw new BusinessValidationException("请填写审批流程名称");
        if (request.getFlowName().trim().length() > 100) throw new BusinessValidationException("审批流程名称不能超过100个字符");
        if (request.getFlowType() == null || request.getFlowType() < 1 || request.getFlowType() > 3) {
            throw new BusinessValidationException("请选择正确的使用类型");
        }
        if (request.getAssignMode() == null
                || (!Objects.equals(request.getAssignMode(), BizEnums.ApprovalAssignMode.ROLE.getCode())
                && !Objects.equals(request.getAssignMode(), BizEnums.ApprovalAssignMode.STAFF.getCode()))) {
            throw new BusinessValidationException("请选择按角色或按人员配置");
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
     * 自动生成审批流程编码：业务类型前缀（报账BZ/财务CW/订单记录DD）+ 流程名简称 + APPROVAL，
     * 例如「报账出纳审批流」生成 BZ_CN_APPROVAL；重名时在简称后追加序号（BZ_CN2_APPROVAL）。
     */
    private String generateFlowCode(Integer flowType, String flowName) {
        String bizPrefix = switch (flowType == null ? 0 : flowType) {
            case 1 -> "BZ";
            case 2 -> "CW";
            case 3 -> "DD";
            default -> "SP";
        };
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

    /** 提取流程名简称：剔除报账/财务/审批流等通用词后，取剩余汉字和字母数字的拼音/字母首字，最多4位。 */
    private String flowNameShortPrefix(String flowName) {
        if (!StringUtils.hasText(flowName)) return "";
        String cleaned = flowName.trim();
        for (String word : FLOW_NAME_NOISE_WORDS) {
            cleaned = cleaned.replace(word, "");
        }
        StringBuilder builder = new StringBuilder();
        for (char ch : cleaned.toCharArray()) {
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
            if (builder.length() >= FLOW_NAME_PREFIX_MAX) break;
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

    private boolean codeExists(String code, Long excludeId) {
        QueryWrapper<SysApprovalFlow> query = new QueryWrapper<SysApprovalFlow>()
                .eq("flow_code", code).eq("is_del", 0);
        if (excludeId != null) query.ne("flow_id", excludeId);
        Long count = flowMapper.selectCount(query);
        return count != null && count > 0;
    }

    /** 校验并整理节点列表：配置方式必须与节点类型一致，角色/人员必须有效。 */
    private List<SysApprovalFlowNode> buildNodes(ApprovalFlowSaveRequest request) {
        List<ApprovalFlowNodeRequest> requests = request.getNodes();
        if (requests == null || requests.isEmpty()) throw new BusinessValidationException("请至少配置一个审批节点");
        if (requests.size() > MAX_NODES) throw new BusinessValidationException("审批节点最多 " + MAX_NODES + " 个");
        int mode = request.getAssignMode();
        boolean byRole = Objects.equals(mode, BizEnums.ApprovalAssignMode.ROLE.getCode());
        List<SysApprovalFlowNode> nodes = new ArrayList<>();
        for (int i = 0; i < requests.size(); i++) {
            ApprovalFlowNodeRequest item = requests.get(i);
            if (item == null) throw new BusinessValidationException("第 " + (i + 1) + " 个审批节点不能为空");
            SysApprovalFlowNode node = new SysApprovalFlowNode();
            node.setSeqNo(i + 1);
            node.setAssignType(mode);
            String name = StringUtils.hasText(item.getNodeName()) ? item.getNodeName().trim() : null;
            if (byRole) {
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
        for (CtStaff staff : staffs) {
            for (CtRole role : authorizationService.effectiveRoles(staff.getId())) {
                result.merge(role.getId(), 1L, Long::sum);
            }
        }
        return result;
    }

    private SysApprovalFlow requireFlow(Long id) {
        SysApprovalFlow flow = id == null ? null : flowMapper.selectById(id);
        if (flow == null) throw new BusinessValidationException("审批流不存在或已删除");
        return flow;
    }

    private boolean isActive(CtStaff staff) {
        return staff != null && (Objects.equals(staff.getStatus(), 1) || Objects.equals(staff.getStatus(), 2));
    }

    private Long currentUserId() {
        LoginUserContext.LoginUser user = LoginUserContext.get();
        return user == null ? null : user.id();
    }
}
