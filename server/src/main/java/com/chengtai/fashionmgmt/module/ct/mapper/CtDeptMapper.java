package com.chengtai.fashionmgmt.module.ct.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chengtai.fashionmgmt.module.ct.entity.CtDept;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface CtDeptMapper extends BaseMapper<CtDept> {

    /** 按部门编码取未删除部门（业务唯一键精确匹配，理由见 XML 注释）。 */
    CtDept selectActiveByCode(@Param("deptCode") String deptCode);

    /** 按部门名称取未删除部门（编码未维护时的兜底）。 */
    CtDept selectActiveByName(@Param("deptName") String deptName);

    /** 按主键取未删除部门。 */
    CtDept selectActiveById(@Param("deptId") Long deptId);
}
