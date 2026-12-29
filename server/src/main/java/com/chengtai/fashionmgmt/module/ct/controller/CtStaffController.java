package com.chengtai.fashionmgmt.module.ct.controller;

import com.chengtai.fashionmgmt.common.CodeAwareCrudController;
import com.chengtai.fashionmgmt.common.BaseService;
import com.chengtai.fashionmgmt.common.Result;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.chengtai.fashionmgmt.module.ct.dto.CtStaffOption;
import com.chengtai.fashionmgmt.module.ct.entity.CtStaff;
import com.chengtai.fashionmgmt.module.ct.service.CtStaffService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** 人员管理接口，调用链：Controller -> Service -> Mapper -> t_ct_staff。 */
@Tag(name = "人员管理")
@Slf4j
@RestController
@RequestMapping("/api/ct/staffs")
@RequiredArgsConstructor
public class CtStaffController extends CodeAwareCrudController<CtStaff> {
    private final CtStaffService service;

    /**
     * 返回员工模块使用的自动编码业务类型。
     */
    @Override
    protected String codeBizType() { return "STAFF"; }

    /**
     * 读取员工实体的业务编码，用于新增时判断是否需要自动生成。
     */
    @Override
    protected String getBusinessCode(CtStaff entity) { return entity.getStaffCode(); }

    /**
     * 将后台生成的业务编码写回员工实体。
     */
    @Override
    protected void setBusinessCode(CtStaff entity, String code) { entity.setStaffCode(code); }

    /**
     * 返回员工模块的业务 Service，供通用 CRUD 基类完成分层调用。
     */
    @Override
    protected BaseService<CtStaff> service() { return service; }

    /**
     * 返回员工列表模糊查询使用的数据库字段名。
     */
    @Override
    protected String keywordField() { return "staff_name"; }

    /** 人员列表分页：额外支持员工状态下拉筛选，状态值直接取 STAFF_STATUS 枚举值。 */
    @Override
    protected IPage<CtStaff> pageData(long current, long size, String keyword, Integer stage, Map<String, Object> filters) {
        Integer status = parseStatus(filters);
        return service.pageStaffs(current, size, keyword, keywordField(), status);
    }

    private Integer parseStatus(Map<String, Object> filters) {
        if (filters == null) return null;
        Object value = filters.get("status");
        if (value == null) return null;
        String text = String.valueOf(value).trim();
        if (!org.springframework.util.StringUtils.hasText(text)) return null;
        try {
            return Integer.valueOf(text);
        } catch (NumberFormatException error) {
            return null;
        }
    }

    /** 业务表单员工下拉选项：登录后可用，仅返回姓名/工号/部门等展示字段，按当前公司上下文过滤。 */
    @GetMapping("/options")
    public Result<List<CtStaffOption>> options(@RequestParam(required = false) String roleCode) {
        List<CtStaff> staffs = org.springframework.util.StringUtils.hasText(roleCode)
                ? service.listLookupOptionsByRole(roleCode)
                : service.listLookupOptions();
        List<CtStaffOption> result = staffs.stream()
                .map(staff -> new CtStaffOption(staff.getId(), staff.getStaffCode(), staff.getStaffName(),
                        staff.getDeptId(), staff.getPost(), staff.getStatus()))
                .toList();
        return Result.success(result);
    }

    /** 姓名转拼音预览：新增员工时用于默认填充登录名。 */
    @GetMapping("/pinyin")
    public Result<String> pinyin(@RequestParam(required = false) String name) {
        log.info("[CONTROLLER][人员管理][PINYIN][IN] name={}", name);
        return Result.success(service.previewPinyin(name));
    }

    /** 办理离职：状态改为离职、离职日期默认当天，并冻结部门、角色及直授权限关系。 */
    @PostMapping("/{id}/resign")
    public Result<CtStaff> resign(@PathVariable Long id) {
        log.info("[CONTROLLER][人员管理][RESIGN][IN] id={}", id);
        CtStaff result = service.resign(id);
        log.info("[CONTROLLER][人员管理][RESIGN][OUT] id={} status={} leaveDate={}",
                id, result.getStatus(), result.getLeaveDate());
        return Result.success("已办理离职，相关权限已冻结", result);
    }

    /** 启动未启用账号：仅未启用状态可启动，启动后状态改为试用。 */
    @PostMapping("/{id}/activate")
    public Result<CtStaff> activate(@PathVariable Long id) {
        log.info("[CONTROLLER][人员管理][ACTIVATE][IN] id={}", id);
        CtStaff result = service.activate(id);
        log.info("[CONTROLLER][人员管理][ACTIVATE][OUT] id={} status={}", id, result.getStatus());
        return Result.success("账号已启动，员工状态已变为试用", result);
    }

    /**
     * 返回“员工”模块名称，用于接口日志、Swagger 描述和错误提示。
     */
    @Override
    protected String moduleName() { return "人员管理"; }
}
