package com.chengtai.fashionmgmt.module.sys.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chengtai.fashionmgmt.module.sys.entity.SysAttach;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 附件管理持久层，对应表 t_sys_attach。
 */
@Mapper
public interface SysAttachMapper extends BaseMapper<SysAttach> {

    /** 取某业务对象下未删除的附件，按版本号、创建时间倒序。 */
    List<SysAttach> listByBiz(@Param("bizType") String bizType, @Param("bizId") Long bizId);

    /** 取某业务对象下最大版本号附件（含已删除记录），供版本号递增使用。 */
    SysAttach findLatestVersion(@Param("bizType") String bizType, @Param("bizId") Long bizId);

    /** 统计某业务对象下未删除附件数量。 */
    int countByBiz(@Param("bizType") String bizType, @Param("bizId") Long bizId);

    /** 逻辑删除指定附件，同时校验业务类型与业务主键。 */
    int logicalDelete(@Param("attachId") Long attachId, @Param("bizType") String bizType, @Param("bizId") Long bizId);
}
