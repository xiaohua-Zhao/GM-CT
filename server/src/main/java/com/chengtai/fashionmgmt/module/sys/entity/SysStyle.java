package com.chengtai.fashionmgmt.module.sys.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.chengtai.fashionmgmt.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.math.BigDecimal;

/**
 * 款式管理实体，对应表 t_sys_style。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ct_gm.t_sys_style")
public class SysStyle extends BaseEntity {
    @TableId(value = "style_id", type = IdType.AUTO)
    private Long id;
    private Long deptId; // 归属部门ID
    @TableField(value = "created_by", fill = FieldFill.INSERT)
    private Long createdBy; // 创建人，新增时由审计填充写成当前登录账号
    private String styleCode; // 款号
    private String styleName; // 款式名称
    private String custStyleCode; // 客户款号
    private String category; // 品类
    private String season; // 季节
    private String year; // 年份
    private Integer gender; // 适用性别
    private String techDesc; // 工艺说明
    private BigDecimal quotePrice; // 报价（不含税）
    private BigDecimal materialLossRate; // 款式级物料损耗率（小数，0.05=5%），成本核算统一使用，替代 BOM 行损耗率
    private BigDecimal laborLossRate; // 款式级用工损耗率（小数，0.05=5%），用工成本=件价×难度×(1+损耗率)
    private String imgUrl; // 图片地址
    private Integer status = 1; // 状态
    private String remark; // 备注
}