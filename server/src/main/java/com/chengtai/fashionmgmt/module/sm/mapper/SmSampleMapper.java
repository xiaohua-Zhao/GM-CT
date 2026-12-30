package com.chengtai.fashionmgmt.module.sm.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.chengtai.fashionmgmt.module.sm.entity.SmSample;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 样衣持久层。 */
@Mapper
public interface SmSampleMapper extends BaseMapper<SmSample> {

    /** 样衣编号唯一性校验。 */
    int countBySampleNo(@Param("sampleNo") String sampleNo, @Param("excludeId") Long excludeId);

    /** 样衣分页列表，keyword 对 keywordColumn 做前后模糊，可按状态筛选。 */
    IPage<SmSample> pageSamples(IPage<SmSample> page, @Param("keyword") String keyword,
                                @Param("keywordColumn") String keywordColumn, @Param("status") Integer status,
                                @Param("orderId") Long orderId, @Param("confirmResult") Integer confirmResult);

    /** 按订单 ID 取该订单全部样衣，按轮次、创建时间倒序。 */
    List<SmSample> listByOrderId(@Param("orderId") Long orderId);

    /** 按订单 ID 取该订单全部样衣，按创建时间升序（订单详情页口径）。 */
    List<SmSample> listByOrderIdAsc(@Param("orderId") Long orderId);

    /** 统计同订单同一订单明细是否已有样衣。 */
    int countByOrderItemId(@Param("orderId") Long orderId, @Param("orderItemId") Long orderItemId);

    /** 统计同订单同款式的样衣轮数（打样轮次递增依据）。 */
    int countByOrderAndStyle(@Param("orderId") Long orderId, @Param("styleId") Long styleId);
}
