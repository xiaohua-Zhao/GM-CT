package com.chengtai.fashionmgmt.module.sys.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.chengtai.fashionmgmt.common.LogicEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 公共信息配置值表。 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ct_gm.t_sys_config_value")
public class SysConfigValue extends LogicEntity {
    @TableId(value = "value_id", type = IdType.AUTO)
    private Long id;

    private Long defineId;
    private String setCode;
    private String setValue;
    private String setDesc;
    private String extValue1;
    private String extValue2;
    private Integer sortNo = 0;
    private Integer status = 1;
}
