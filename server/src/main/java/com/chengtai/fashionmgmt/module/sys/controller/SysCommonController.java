package com.chengtai.fashionmgmt.module.sys.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.chengtai.fashionmgmt.common.BaseCrudController;
import com.chengtai.fashionmgmt.common.BaseService;
import com.chengtai.fashionmgmt.module.sys.entity.SysCommon;
import com.chengtai.fashionmgmt.module.sys.service.SysCommonService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** 公共信息接口，调用链：Controller -> Service -> Mapper -> t_sys_common。 */
@Tag(name = "公共信息")
@RestController
@RequestMapping("/api/sys/commons")
@RequiredArgsConstructor
public class SysCommonController extends BaseCrudController<SysCommon> {
    private final SysCommonService service;

    /**
     * 返回公共信息模块的业务 Service，供通用 CRUD 基类完成分层调用。
     */
    @Override
    protected BaseService<SysCommon> service() { return service; }

    /**
     * 返回公共信息列表模糊查询使用的数据库字段名。
     */
    @Override
    protected String keywordField() { return "dict_name"; }

    /** 公共信息列表额外支持字典类型、字典编码、字典名称、页面名称、页面编码五个独立输入框模糊查询。 */
    @Override
    protected IPage<SysCommon> pageData(long current, long size, String keyword, Integer stage, Map<String, Object> filters) {
        String dictType = filterValue(filters, "dictType");
        String dictCode = filterValue(filters, "dictCode");
        String dictName = filterValue(filters, "dictName");
        String pageName = filterValue(filters, "pageName");
        String pageCode = filterValue(filters, "pageCode");
        return service.pageDicts(current, size, keyword, keywordField(), dictType, dictCode, dictName, pageName, pageCode);
    }

    private String filterValue(Map<String, Object> filters, String key) {
        if (filters == null) return null;
        Object value = filters.get(key);
        return value == null ? null : String.valueOf(value);
    }

    /**
     * 返回“公共信息”模块名称，用于接口日志、Swagger 描述和错误提示。
     */
    @Override
    protected String moduleName() { return "公共信息"; }
}
