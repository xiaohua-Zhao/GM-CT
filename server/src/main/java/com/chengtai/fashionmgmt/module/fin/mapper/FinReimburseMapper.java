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
    /** 按当前用户可见范围分页查询报账单。roleIds 为当前用户的有效角色ID集合，用于匹配按角色审批的节点。 */
    IPage<FinReimburse> pageReimbursements(Page<FinReimburse> page,
                                           @Param("query") FinReimburseQuery query,
                                           @Param("userId") Long userId,
                                           @Param("financeManager") boolean financeManager,
                                           @Param("allData") boolean allData,
                                           @Param("roleIds") List<Long> roleIds);

    /** 统计引用某审批流的单据数量（含已删除单据，用于删除限制）。 */
    Long countByFlow(@Param("flowId") Long flowId);

    /** 统计某审批流下正在审批中的单据数量（用于编辑限制）。 */
    Long countRunningByFlow(@Param("flowId") Long flowId);

    /** 按审批流批量统计引用单据数量（含已删除单据），返回 flowId + cnt。 */
    List<java.util.Map<String, Object>> countUsedByFlowIds(@Param("flowIds") List<Long> flowIds);

    /** 按审批流批量统计审批中单据数量，返回 flowId + cnt。 */
    List<java.util.Map<String, Object>> countRunningByFlowIds(@Param("flowIds") List<Long> flowIds);

    /** 关联单据弹框查询。 */
    List<FinReimburseRelationOption> listRelationOptions(@Param("relatedType") Integer relatedType,
                                                         @Param("keyword") String keyword);

    /** 校验并读取单条关联单据。 */
    FinReimburseRelationOption findRelationOption(@Param("relatedType") Integer relatedType,
                                                  @Param("id") Long id);
}
