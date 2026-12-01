package com.chengtai.fashionmgmt.module.qc.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.chengtai.fashionmgmt.common.LogicEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 质检缺陷字典。 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ct_gm.t_qc_defect")
public class QcDefect extends LogicEntity {
    @TableId(value = "defect_id", type = IdType.AUTO)
    private Long id;
    private Long deptId;
    private String defectCode;
    private String defectName;
    private Integer defectLevel = 2;
    private String partName;
    private Integer sortNo = 0;
    private Integer status = 1;
    private String remark;
}
