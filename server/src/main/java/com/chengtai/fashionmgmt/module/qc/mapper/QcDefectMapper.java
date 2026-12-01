package com.chengtai.fashionmgmt.module.qc.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chengtai.fashionmgmt.module.qc.entity.QcDefect;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/** 质检缺陷字典持久层。 */
@Mapper
public interface QcDefectMapper extends BaseMapper<QcDefect> {

    /** 取启用中的缺陷字典，按排序号升序。 */
    List<QcDefect> listEnabled();
}
