package com.chengtai.fashionmgmt.module.sys.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chengtai.fashionmgmt.module.sys.entity.SysStyleProcess;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Options;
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
    @Select("/* 用途：按订单汇总款式工序，供生成生产计划的小工序任务使用；取订单明细款式对应的启用款式工序 */ "
            + "SELECT /* 主键统一别名为 id，供任务子表 t_pl_task_sub 引用 */"
            + " sp.style_process_id AS id, sp.style_id, sp.process_id, sp.process_name, sp.process_desc, sp.seq_no,"
            + " sp.std_minute, sp.piece_price, sp.difficulty_rate, sp.is_outsource, sp.eff_date,"
            + " sp.status, sp.remark, tp.process_type AS processType"
            + " /* 数据来源：订单明细 oi 提供 style_id */ FROM ct_gm.t_od_order_item oi"
            + " /* 只关联启用(status=1)且未逻辑删除的款式工序 */"
            + " JOIN ct_gm.t_sys_style_process sp ON sp.style_id = oi.style_id AND sp.is_del = 0 AND sp.status = 1"
            + " /* 左连工序主表取工序类型，主表缺失不影响返回 */"
            + " LEFT JOIN ct_gm.t_sys_process tp ON tp.process_id = sp.process_id AND tp.is_del = 0"
            + " /* 过滤：指定订单，忽略已删除的订单明细 */ WHERE oi.order_id = #{orderId} AND oi.is_del = 0"
            + " /* 排序：款式内工序顺序升序，同序按主键兜底保证结果稳定 */"
            + " ORDER BY sp.seq_no ASC, sp.style_process_id ASC")
    List<SysStyleProcess> selectByOrderId(@Param("orderId") Long orderId);

    /** 按款式取有效工序行，按工序顺序、主键升序。 */
    List<SysStyleProcess> listByStyle(@Param("styleId") Long styleId);

    /** 新增款式工序，使用显式 SQL 并回填主键。 */
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertBusiness(SysStyleProcess entity);

    /** 修改款式工序，使用显式 SQL。 */
    int updateBusiness(SysStyleProcess entity);

    /** 逻辑删除款式工序，使用显式 SQL。 */
    int deleteBusiness(@Param("id") Long id, @Param("styleId") Long styleId);
}
