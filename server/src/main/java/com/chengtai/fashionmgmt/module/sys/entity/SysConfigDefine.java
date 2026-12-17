package com.chengtai.fashionmgmt.module.sys.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.chengtai.fashionmgmt.common.LogicEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 公共信息配置定义表。 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ct_gm.t_sys_config_define")
public class SysConfigDefine extends LogicEntity {
    @TableId(value = "define_id", type = IdType.AUTO)
    private Long id;

    private String moduleId;
    private String moduleName;
    private String bizType;
    private String bizTypeName;
    private String setType;
    private String setDesc;
    private Integer status = 1;
    private Integer sortNo = 0;
}
