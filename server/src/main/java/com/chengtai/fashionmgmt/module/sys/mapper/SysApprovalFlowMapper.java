package com.chengtai.fashionmgmt.module.sys.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chengtai.fashionmgmt.module.sys.entity.SysApprovalFlow;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/** 审批流配置主表持久层。 */
@Mapper
public interface SysApprovalFlowMapper extends BaseMapper<SysApprovalFlow> {

    /** 统计指定编码的审批流数量（含已逻辑删除的记录，用于避开唯一索引冲突）。 */
    @Select("<script>SELECT COUNT(1) FROM ct_gm.t_sys_approval_flow WHERE flow_code = #{code}"
            + "<if test='excludeId != null'> AND flow_id != #{excludeId}</if></script>")
    long countCodeIncludingDeleted(@Param("code") String code, @Param("excludeId") Long excludeId);
}
