package com.chengtai.fashionmgmt.module.fin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chengtai.fashionmgmt.module.fin.dto.FinReimburseQuery;
import com.chengtai.fashionmgmt.module.fin.dto.FinReimburseRelationOption;
import com.chengtai.fashionmgmt.module.fin.entity.FinReimburse;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 报账主表持久层。 */
@Mapper
public interface FinReimburseMapper extends BaseMapper<FinReimburse> {
    /** 按当前用户可见范围分页查询报账单。 */
    IPage<FinReimburse> pageReimbursements(Page<FinReimburse> page,
                                           @Param("query") FinReimburseQuery query,
                                           @Param("userId") Long userId,
                                           @Param("financeManager") boolean financeManager,
                                           @Param("allData") boolean allData);

    /** 关联单据弹框查询。 */
    List<FinReimburseRelationOption> listRelationOptions(@Param("relatedType") Integer relatedType,
                                                         @Param("keyword") String keyword);

    /** 校验并读取单条关联单据。 */
    FinReimburseRelationOption findRelationOption(@Param("relatedType") Integer relatedType,
                                                  @Param("id") Long id);
}
