package com.chengtai.fashionmgmt.module.sys.controller;

import com.chengtai.fashionmgmt.common.BaseCrudController;
import com.chengtai.fashionmgmt.common.BaseService;
import com.chengtai.fashionmgmt.module.sys.entity.SysConfigDefine;
import com.chengtai.fashionmgmt.module.sys.service.SysConfigDefineService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 公共信息配置定义接口。 */
@Tag(name = "公共信息配置定义")
@RestController
@RequestMapping("/api/sys/config-defines")
@RequiredArgsConstructor
public class SysConfigDefineController extends BaseCrudController<SysConfigDefine> {
    private final SysConfigDefineService service;

    @Override protected BaseService<SysConfigDefine> service() { return service; }
    @Override protected String keywordField() { return "biz_type_name"; }
    @Override protected String moduleName() { return "公共信息配置定义"; }
}
