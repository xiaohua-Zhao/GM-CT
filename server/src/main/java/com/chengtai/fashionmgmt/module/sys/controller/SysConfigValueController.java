package com.chengtai.fashionmgmt.module.sys.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.chengtai.fashionmgmt.common.BaseCrudController;
import com.chengtai.fashionmgmt.common.BaseService;
import com.chengtai.fashionmgmt.module.sys.entity.SysConfigValue;
import com.chengtai.fashionmgmt.module.sys.service.SysConfigValueService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** 公共信息配置值接口。 */
@Tag(name = "公共信息配置值")
@RestController
@RequestMapping("/api/sys/config-values")
@RequiredArgsConstructor
public class SysConfigValueController extends BaseCrudController<SysConfigValue> {
    private final SysConfigValueService service;

    @Override protected BaseService<SysConfigValue> service() { return service; }
    @Override protected String keywordField() { return "set_desc"; }
    @Override protected String moduleName() { return "公共信息配置值"; }

    @Override
    protected IPage<SysConfigValue> pageData(long current, long size, String keyword, Integer stage,
                                             Map<String, Object> filters) {
        Object rawDefineId = filters == null ? null : filters.get("defineId");
        if (rawDefineId == null || String.valueOf(rawDefineId).isBlank()) {
            return super.pageData(current, size, keyword, stage, filters);
        }
        Long defineId;
        try {
            defineId = Long.valueOf(String.valueOf(rawDefineId).trim());
        } catch (NumberFormatException ex) {
            return super.pageData(current, size, keyword, stage, filters);
        }
        return service.pageByDefine(current, size, defineId, keyword);
    }
}
