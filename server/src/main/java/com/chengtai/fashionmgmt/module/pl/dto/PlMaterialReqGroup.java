package com.chengtai.fashionmgmt.module.pl.dto;

import com.chengtai.fashionmgmt.module.pl.entity.PlMaterialReq;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 领料单聚合视图：把 t_pl_material_req 中同一 req_no 的多行明细组装成一张"单"。
 * <p>
 * 单头字段取自同单第一行（同单内 req_type / status / stock_out_no / issue_date 整体一致），
 * items 为按 seq_no 升序排列的明细行。
 */
@Data
public class PlMaterialReqGroup {
    private String reqNo; // 领料单号
    private Integer reqType; // 领料类型
    private String reqDate; // 申请日期
    private Long applicantId; // 申请人
    private Long prodPlanId; // 生产计划ID
    private Long orderId; // 订单ID
    private Integer status; // 领料状态
    private Integer orderSource; // 来源 1下发自动生成 2继续领料复制
    private String sourceReqNo; // 原领料单号
    private String stockOutNo; // 出库单号
    private String issueDate; // 发料日期
    private String remark; // 备注
    private List<PlMaterialReq> items = new ArrayList<>(); // 明细行
}
