package com.chengtai.fashionmgmt.module.sys.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chengtai.fashionmgmt.module.sys.entity.SysStyleProcess;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 款式工序持久层，对应表 t_sys_style_process。
 */
@Mapper
public interface SysStyleProcessMapper extends BaseMapper<SysStyleProcess> {

    /**
     * 按订单查款式工序（订单明细款式 × 生效的款式工序），用于生成计划的小工序任务。
     */
    @Select("SELECT sp.style_process_id AS id, sp.style_id, sp.process_id, sp.process_name, sp.seq_no,"
            + " sp.std_minute, sp.piece_price, sp.difficulty_rate, sp.is_outsource, sp.eff_date,"
            + " sp.status, sp.remark, tp.process_type AS processType"
            + " FROM ct_gm.t_od_order_item oi"
            + " JOIN ct_gm.t_sys_style_process sp ON sp.style_id = oi.style_id AND sp.is_del = 0 AND sp.status = 1"
            + " LEFT JOIN ct_gm.t_sys_process tp ON tp.process_id = sp.process_id AND tp.is_del = 0"
            + " WHERE oi.order_id = #{orderId} AND oi.is_del = 0"
            + " ORDER BY sp.seq_no ASC, sp.style_process_id ASC")
    List<SysStyleProcess> selectByOrderId(@Param("orderId") Long orderId);
}
