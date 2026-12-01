package com.chengtai.fashionmgmt.module.sm.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chengtai.fashionmgmt.module.sm.entity.SmSampleLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 样衣跟单记录持久层。 */
@Mapper
public interface SmSampleLogMapper extends BaseMapper<SmSampleLog> {

    /** 按样衣 ID 取全部未删除跟单记录，按记录时间倒序。 */
    List<SmSampleLog> listBySampleId(@Param("sampleId") Long sampleId);
}
