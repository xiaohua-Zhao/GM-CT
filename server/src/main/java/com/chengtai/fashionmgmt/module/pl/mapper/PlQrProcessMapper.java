package com.chengtai.fashionmgmt.module.pl.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chengtai.fashionmgmt.module.pl.entity.PlQrProcess;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/** 二维码工序进度持久层。 */
@Mapper
public interface PlQrProcessMapper extends BaseMapper<PlQrProcess> {

    /** 加行锁读取工序进度行。 */
    @Select("SELECT * FROM ct_gm.t_pl_qr_process WHERE id = #{id} FOR UPDATE")
    PlQrProcess lockById(@Param("id") Long id);
}