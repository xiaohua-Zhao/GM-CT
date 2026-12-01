package com.chengtai.fashionmgmt.module.sys.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chengtai.fashionmgmt.module.sys.entity.SysCodeSequence;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * 编码序列持久层，使用 MySQL 行锁保证并发安全。
 */
@Mapper
public interface SysCodeSequenceMapper extends BaseMapper<SysCodeSequence> {
    /**
     * 确保编码序列记录存在，用于首次生成编码时初始化。
     */
    @Insert("/* 用途：首次取号时初始化当期序列行；已存在则由 ON DUPLICATE KEY 忽略，保证重复调用幂等 */ " +
            "INSERT INTO ct_gm.t_sys_code_sequence(rule_id,period_key,current_value,version,created_at,updated_at,is_del) " +
            "/* 初始计数取规则配置的起始序号，version 从 0 起算，is_del=0 表示有效行 */ " +
            "VALUES(#{ruleId},#{periodKey},#{initialValue},0,NOW(),NOW(),0) " +
            "/* 命中唯一键(rule_id+period_key)时不做修改，避免覆盖已有计数 */ " +
            "ON DUPLICATE KEY UPDATE sequence_id=sequence_id")
    int ensureSequence(@Param("ruleId") Long ruleId, @Param("periodKey") String periodKey,
                       @Param("initialValue") Long initialValue);

    /**
     * 使用 SELECT FOR UPDATE 锁定并读取当前编码序列记录。
     */
    @Select("/* 用途：取号前对当期序列行加行锁（FOR UPDATE），防止并发请求拿到同一个序号 */ " +
            "SELECT /* 主键别名为 id，兼容实体映射 */ sequence_id AS id,rule_id,period_key,current_value,version,created_at,updated_at " +
            "/* 仅锁定规则+周期键对应的有效行；周期键由重置策略(按天/按月/不重置)决定 */ " +
            "FROM ct_gm.t_sys_code_sequence WHERE rule_id=#{ruleId} AND period_key=#{periodKey} AND is_del=0 FOR UPDATE")
    SysCodeSequence selectForUpdate(@Param("ruleId") Long ruleId, @Param("periodKey") String periodKey);

    /**
     * 更新编码序列当前值并递增版本号。
     */
    @Update("/* 用途：取号成功后回写计数，当前值置为新序号并递增 version（版本号用于并发校验） */ " +
            "UPDATE ct_gm.t_sys_code_sequence SET current_value=#{currentValue},version=version+1,updated_at=NOW() " +
            "/* 按序列主键定位，必须与 selectForUpdate 取得的行一致 */ " +
            "WHERE sequence_id=#{sequenceId}")
    int updateCurrentValue(@Param("sequenceId") Long sequenceId, @Param("currentValue") Long currentValue);

    /**
     * 只读查询当期序列行（预览编码用，不加锁）。
     */
    @Select("/* 用途：预览编码时只读当期序列行，不加锁，不占用序列号 */ " +
            "SELECT /* 主键别名为 id，兼容实体映射 */ sequence_id AS id,rule_id,period_key,current_value,version,created_at,updated_at " +
            "/* 仅取规则+周期键对应的有效行 */ " +
            "FROM ct_gm.t_sys_code_sequence WHERE rule_id=#{ruleId} AND period_key=#{periodKey} AND is_del=0")
    SysCodeSequence findByRulePeriod(@Param("ruleId") Long ruleId, @Param("periodKey") String periodKey);
}
