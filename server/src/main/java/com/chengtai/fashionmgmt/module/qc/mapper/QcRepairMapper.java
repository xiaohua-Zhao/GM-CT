package com.chengtai.fashionmgmt.module.qc.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chengtai.fashionmgmt.module.qc.entity.QcRepair;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 返修单持久层。 */
@Mapper
public interface QcRepairMapper extends BaseMapper<QcRepair> {

    /** 按质检记录 ID 取该记录产生的全部返修单，按主键升序。 */
    List<QcRepair> listByRecordId(@Param("recordId") Long recordId);
}
