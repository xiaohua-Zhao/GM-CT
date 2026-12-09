package com.chengtai.fashionmgmt.module.sys.controller;

import com.chengtai.fashionmgmt.common.CodeAwareCrudController;
import com.chengtai.fashionmgmt.common.BaseService;
import com.chengtai.fashionmgmt.common.Result;
import com.chengtai.fashionmgmt.module.sys.entity.SysBank;
import com.chengtai.fashionmgmt.module.sys.entity.SysSupplier;
import com.chengtai.fashionmgmt.module.sys.service.SysBankService;
import com.chengtai.fashionmgmt.module.sys.service.SysSupplierService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 供应商管理接口，调用链：Controller -> Service -> Mapper -> t_sys_supplier。 */
@Tag(name = "供应商管理")
@RestController
@RequestMapping("/api/sys/suppliers")
@RequiredArgsConstructor
public class SysSupplierController extends CodeAwareCrudController<SysSupplier> {
    private final SysSupplierService service;
    private final SysBankService bankService;

    /** 查询供应商名下的全部银行账户。 */
    @GetMapping("/{id}/bank-accounts")
    public Result<List<SysBank>> bankAccounts(@PathVariable Long id) {
        return Result.success(bankService.listByOwner(2, id));
    }

    /** 整组保存供应商银行账户。 */
    @PutMapping("/{id}/bank-accounts")
    public Result<List<SysBank>> saveBankAccounts(@PathVariable Long id, @RequestBody List<SysBank> rows) {
        return Result.success("供应商银行账户已保存", bankService.replaceByOwner(2, id, rows));
    }

    /** 采购供应商弹框：只返回启用供应商，名称和编码分别模糊过滤。 */
    @GetMapping("/enabled")
    public Result<List<SysSupplier>> enabled(@RequestParam(required = false) String nameKeyword,
                                             @RequestParam(required = false) String codeKeyword) {
        return Result.success(service.listEnabled(nameKeyword, codeKeyword));
    }

    /**
     * 返回供应商模块使用的自动编码业务类型。
     */
    @Override
    protected String codeBizType() { return "SUPPLIER"; }

    /**
     * 读取供应商实体的业务编码，用于新增时判断是否需要自动生成。
     */
    @Override
    protected String getBusinessCode(SysSupplier entity) { return entity.getSupCode(); }

    /**
     * 将后台生成的业务编码写回供应商实体。
     */
    @Override
    protected void setBusinessCode(SysSupplier entity, String code) { entity.setSupCode(code); }

    /**
     * 返回供应商模块的业务 Service，供通用 CRUD 基类完成分层调用。
     */
    @Override
    protected BaseService<SysSupplier> service() { return service; }

    /**
     * 返回供应商列表模糊查询使用的数据库字段名。
     */
    @Override
    protected String keywordField() { return "sup_name"; }

    /**
     * 返回“供应商”模块名称，用于接口日志、Swagger 描述和错误提示。
     */
    @Override
    protected String moduleName() { return "供应商管理"; }
}
