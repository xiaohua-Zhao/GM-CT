package com.chengtai.fashionmgmt.module.pu.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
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
}
