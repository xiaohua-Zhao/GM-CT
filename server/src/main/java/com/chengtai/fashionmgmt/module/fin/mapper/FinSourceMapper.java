package com.chengtai.fashionmgmt.module.fin.mapper;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chengtai.fashionmgmt.module.fin.dto.FinSettleOption;
import com.chengtai.fashionmgmt.module.fin.dto.FinSourceOption;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 新增应收/应付时关联单据选择器的查询。 */
@Mapper
public interface FinSourceMapper {
    /** 应收可选订单：已审核及之后状态，按客户编码/名称、订单号模糊查询（同一订单可多笔应收）。 */
    IPage<FinSourceOption> pageOrderSources(Page<FinSourceOption> page, @Param("keyword") String keyword);

    /** 应付可选采购单：已审及之后状态，按供应商编码/名称、采购单号模糊查询（同一采购单可多笔应付）。 */
    IPage<FinSourceOption> pagePurchaseSources(Page<FinSourceOption> page, @Param("keyword") String keyword);

    /** 新增应收/应付可选结算单：同一往来对象名下未作废的结算单（settleType 1 客户结算 / 2 供应商结算 / 3 委外结算）。 */
    List<FinSettleOption> listSettleOptions(@Param("settleTypes") List<Integer> settleTypes,
                                            @Param("partnerId") Long partnerId,
                                            @Param("keyword") String keyword);
}
