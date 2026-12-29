package com.chengtai.fashionmgmt.module.ms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.chengtai.fashionmgmt.common.LogicEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 其他事项可见人员关系，对应 ct_gm.t_ms_order_viewer。 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ct_gm.t_ms_order_viewer")
public class MsOrderViewer extends LogicEntity {
    @TableId(value = "viewer_id", type = IdType.AUTO)
    private Long id;
    private Long msOrderId;
    private Long staffId;
}