package com.chengtai.fashionmgmt.module.pl.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chengtai.fashionmgmt.module.pl.entity.PlQrScan;
import org.apache.ibatis.annotations.Mapper;

/** 二维码扫码记录持久层。 */
@Mapper
public interface PlQrScanMapper extends BaseMapper<PlQrScan> {
}