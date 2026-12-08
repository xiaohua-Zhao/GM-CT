package com.chengtai.fashionmgmt.module.pl.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chengtai.fashionmgmt.module.pl.dto.PlMatReqTemplateItem;
import com.chengtai.fashionmgmt.module.pl.entity.PlMaterialReq;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 生产领料明细（单表 t_pl_material_req）持久层。 */
@Mapper
public interface PlMaterialReqMapper extends BaseMapper<PlMaterialReq> {

    /** 新增一行领料明细（自定义 SQL，便于显式控制默认值与审计字段）。 */
    int insertBusiness(@Param("item") PlMaterialReq item, @Param("createdBy") Long createdBy);

    /** 修改一行领料明细的业务字段（覆盖编辑时复用原行，避免唯一键 (req_no, seq_no) 冲突）。 */
    int updateBusiness(@Param("item") PlMaterialReq item);

    /** 回写某行的实发数量与金额。 */
    int updateIssueItem(@Param("item") PlMaterialReq item);

    /** 查询某生产计划下的全部有效领料行，按单号、行号排序，并联表带出材料编码/名称。 */
    List<PlMaterialReq> listByPlan(@Param("prodPlanId") Long prodPlanId);

    /** 按状态查询某生产计划下的领料行（下发生产取 status=2 已审）。 */
    List<PlMaterialReq> listByPlanStatus(@Param("prodPlanId") Long prodPlanId, @Param("status") Integer status);

    /** 查询某个领料单号下的全部有效明细行。 */
    List<PlMaterialReq> listByReqNo(@Param("reqNo") String reqNo);

    /** 统计某领料单中未选择发料仓库的行数。 */
    int countMissingWarehouse(@Param("reqNo") String reqNo);

    /** 统计某计划下已发料（含部分发料）的领料单数量，删除计划前兜底校验。 */
    int countIssuedByPlan(@Param("prodPlanId") Long prodPlanId);

    /** 统计某计划下有效领料行数量。 */
    int countByPlan(@Param("prodPlanId") Long prodPlanId);

    /** 取下一个行号：包含逻辑删除行在内取 MAX(seq_no)+1，避免唯一键 (req_no, seq_no) 冲突。 */
    int nextSeqNo(@Param("reqNo") String reqNo);

    /** 同单整体推进状态（新建→待出库、→作废等）。 */
    int updateStatusByReqNo(@Param("prodPlanId") Long prodPlanId,
                            @Param("reqNo") String reqNo,
                            @Param("status") Integer status);

    /** 下发生产：同单整体系上出库单号并置为待出库（2），此时不扣库存。 */
    int markWaitOut(@Param("prodPlanId") Long prodPlanId,
                    @Param("reqNo") String reqNo,
                    @Param("stockOutNo") String stockOutNo);

    /** 出库单确认后：同单整体置为已出库（3）并回写发料日期。 */
    int markOutDone(@Param("prodPlanId") Long prodPlanId,
                    @Param("reqNo") String reqNo,
                    @Param("issueDate") String issueDate);

    /** 组长确认领料后：同单整体置为已领料（4）。 */
    int markPicked(@Param("prodPlanId") Long prodPlanId,
                   @Param("reqNo") String reqNo);

    /** 领料明细模板：按订单明细 × 款式用料 × 材料带出，申请数量 = 单耗 × 件数 × (1+损耗率)。 */
    List<PlMatReqTemplateItem> selectTemplate(@Param("orderId") Long orderId);

    /** 按计划过滤：只带出计划选中的订单明细，以及计划工序类别对应的物料。 */
    List<PlMatReqTemplateItem> selectTemplateByPlan(@Param("prodPlanId") Long prodPlanId);
}
