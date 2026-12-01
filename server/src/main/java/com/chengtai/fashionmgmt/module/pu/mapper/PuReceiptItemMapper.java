package com.chengtai.fashionmgmt.module.pu.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chengtai.fashionmgmt.module.pu.entity.PuReceiptItem;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 采购到货明细持久层。 */
@Mapper
public interface PuReceiptItemMapper extends BaseMapper<PuReceiptItem> {

    /** 按到货单 ID 取全部未删除明细，按明细主键升序。 */
    List<PuReceiptItem> listByReceiptId(@Param("receiptId") Long receiptId);
}
