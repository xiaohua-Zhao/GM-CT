package com.chengtai.fashionmgmt.module.pl.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chengtai.fashionmgmt.module.pl.entity.PlQrCode;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/** 扫码计件二维码主表持久层。 */
@Mapper
public interface PlQrCodeMapper extends BaseMapper<PlQrCode> {

    /** 加行锁读取二维码，防止两人同时扫同一工序超扣。 */
    @Select("SELECT * FROM ct_gm.t_pl_qr_code WHERE qr_id = #{id} FOR UPDATE")
    PlQrCode lockById(@Param("id") Long id);

    /** 按二维码编号读取。 */
    @Select("SELECT * FROM ct_gm.t_pl_qr_code WHERE qr_no = #{qrNo} LIMIT 1")
    PlQrCode selectByNo(@Param("qrNo") String qrNo);
}