package com.chengtai.fashionmgmt.module.ct.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.chengtai.fashionmgmt.common.CodeAwareCrudController;
import com.chengtai.fashionmgmt.common.BaseService;
import com.chengtai.fashionmgmt.common.Result;
import com.chengtai.fashionmgmt.module.ct.entity.CtDept;
import com.chengtai.fashionmgmt.module.ct.service.CtDeptService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** 部门管理接口，调用链：Controller -> Service -> Mapper -> t_ct_dept。 */
@Tag(name = "部门管理")
@RestController
@RequestMapping("/api/ct/depts")
@RequiredArgsConstructor
public class CtDeptController extends CodeAwareCrudController<CtDept> {
    private final CtDeptService service;

    /** 业务表单部门下拉选项：登录后可用，按当前公司上下文返回启用部门，不依赖部门管理页面权限。 */
    @GetMapping("/options")
    public Result<List<CtDept>> options() {
        List<CtDept> result = service.listLookupOptions();
        return Result.success(result);
    }

    /**
     * 返回部门模块使用的自动编码业务类型。
     */
    @Override
    protected String codeBizType() { return "DEPT"; }

    /**
     * 读取部门实体的业务编码，用于新增时判断是否需要自动生成。
     */
    @Override
    protected String getBusinessCode(CtDept entity) { return entity.getDeptCode(); }

    /**
     * 将后台生成的业务编码写回部门实体，并按上级部门自动计算部门路径和层级，避免手工改错。
     */
    @Override
    protected void setBusinessCode(CtDept entity, String code) {
        entity.setDeptCode(code);
        applyHierarchy(entity, code);
    }

    /**
     * 根据上级部门计算 dept_path / dept_level：顶级部门路径为 /、层级为 1；
     * 子部门路径拼在上级路径后，上级为顶级（路径为 /）时拼上上级编码。
     */
    private void applyHierarchy(CtDept entity, String code) {
        Long parentId = entity.getParentId();
        if (parentId == null || parentId <= 0) {
            entity.setDeptPath("/");
            entity.setDeptLevel(1);
            return;
        }
        CtDept parent = service.findById(parentId);
        if (parent == null) {
            entity.setDeptPath("/");
            entity.setDeptLevel(1);
            return;
        }
        String parentPath = parent.getDeptPath();
        String basePath = StringUtils.hasText(parentPath) && !"/".equals(parentPath.trim())
            ? parentPath.replaceAll("/+$", "")
            : "/" + parent.getDeptCode();
        entity.setDeptPath(basePath + "/" + code);
        entity.setDeptLevel((parent.getDeptLevel() == null ? 1 : parent.getDeptLevel()) + 1);
    }

    /**
     * 返回部门模块的业务 Service，供通用 CRUD 基类完成分层调用。
     */
    @Override
    protected BaseService<CtDept> service() { return service; }

    /**
     * 返回部门列表模糊查询使用的数据库字段名。
     */
    @Override
    protected String keywordField() { return "dept_name"; }

    /**
     * 部门列表分页：在通用关键字查询基础上支持按上级部门下拉筛选。
     */
    @Override
    protected IPage<CtDept> pageData(long current, long size, String keyword, Integer stage, Map<String, Object> filters) {
        return service.pageDepts(current, size, keyword, keywordField(), parseParentId(filters));
    }

    /** 解析上级部门筛选值：空值不过滤，0 表示顶级部门，其余按部门 ID 精确匹配。 */
    private Long parseParentId(Map<String, Object> filters) {
        if (filters == null) return null;
        Object value = filters.get("parentId");
        if (value == null) return null;
        String text = String.valueOf(value).trim();
        if (!StringUtils.hasText(text)) return null;
        try {
            return Long.parseLong(text);
        } catch (NumberFormatException error) {
            return null;
        }
    }

    /**
     * 返回“部门”模块名称，用于接口日志、Swagger 描述和错误提示。
     */
    @Override
    protected String moduleName() { return "部门管理"; }
}
