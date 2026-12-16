package com.chengtai.fashionmgmt.module.fin.mapper;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chengtai.fashionmgmt.module.fin.dto.FinSourceOption;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 新增应收/应付时关联单据选择器的查询。 */
@Mapper
public interface FinSourceMapper {
    /** 应收可选订单：已审核及之后状态，按客户编码/名称、订单号模糊查询。 */
    IPage<FinSourceOption> pageOrderSources(Page<FinSourceOption> page, @Param("keyword") String keyword);

    /** 应付可选采购单：已审及之后状态，按供应商编码/名称、采购单号模糊查询。 */
    IPage<FinSourceOption> pagePurchaseSources(Page<FinSourceOption> page, @Param("keyword") String keyword);
}
