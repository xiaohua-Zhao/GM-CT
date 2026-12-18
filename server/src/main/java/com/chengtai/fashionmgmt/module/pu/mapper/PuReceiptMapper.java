package com.chengtai.fashionmgmt.module.pu.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chengtai.fashionmgmt.module.auth.security.DataScopeFilter;
import com.chengtai.fashionmgmt.module.pu.dto.PuReceiptRecordVO;
import com.chengtai.fashionmgmt.module.pu.entity.PuReceipt;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface PuReceiptMapper extends BaseMapper<PuReceipt> {
    /** 查询已到自动入库截止时间且尚未处理的到货单。 */
    List<PuReceipt> listDueAutoConfirm(@Param("limit") int limit);

    /** 抢占自动入库任务，避免手工确认和定时任务重复处理。 */
    int claimAutoConfirm(@Param("id") Long id);

    /** 回写自动入库处理结果。 */
    int markAutoConfirmResult(@Param("id") Long id, @Param("status") int status);

    /** 到货记录分页：多条件筛选 + 数据范围过滤 + 明细汇总。 */
    IPage<PuReceiptRecordVO> pageRecords(Page<PuReceiptRecordVO> page,
                                         @Param("keyword") String keyword,
                                         @Param("status") Integer status,
                                         @Param("supplierId") Long supplierId,
                                         @Param("dateFrom") String dateFrom,
                                         @Param("dateTo") String dateTo,
                                         @Param("scope") DataScopeFilter scope);

    /** 按采购单查全部到货单，最近到货在前。 */
    List<PuReceipt> listByPoId(@Param("poId") Long poId);

    /** 采购单下的到货单总数（未作废）。 */
    int countByPoId(@Param("poId") Long poId);

    /** 采购单下待入库确认(status=10)的到货单数量。 */
    int countPendingByPoId(@Param("poId") Long poId);
}