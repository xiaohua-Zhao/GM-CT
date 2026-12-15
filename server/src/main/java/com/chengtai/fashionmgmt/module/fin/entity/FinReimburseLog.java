package com.chengtai.fashionmgmt.module.fin.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.chengtai.fashionmgmt.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 报账审批历史。 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ct_gm.t_fin_reimburse_log")
public class FinReimburseLog extends BaseEntity {
    @TableId(value = "log_id", type = IdType.AUTO)
    private Long id;

    private Long reimburseId;
    private String actionCode;
    private Integer fromStatus;
    private Integer toStatus;
    private Long operatorId;
    private String operatorName;
    private String operatorRole;
    private String opinion;
    private String actedAt;
}
