package com.chengtai.fashionmgmt.module.sys.service.impl;

import com.chengtai.fashionmgmt.common.AbstractBaseService;
import com.chengtai.fashionmgmt.module.sys.entity.SysSupplier;
import com.chengtai.fashionmgmt.module.sys.mapper.SysSupplierMapper;
import com.chengtai.fashionmgmt.module.sys.service.SysSupplierService;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;

/** 供应商管理服务实现，通过 Mapper 操作 t_sys_supplier。 */
@Service
public class SysSupplierServiceImpl extends AbstractBaseService<SysSupplierMapper, SysSupplier> implements SysSupplierService {
    /** 查询启用供应商，支持名称与编码模糊过滤。 */
    @Override
    public List<SysSupplier> listEnabled(String nameKeyword, String codeKeyword) {
        return baseMapper.listEnabled(
                StringUtils.hasText(nameKeyword) ? nameKeyword.trim() : null,
                StringUtils.hasText(codeKeyword) ? codeKeyword.trim() : null);
    }
}
