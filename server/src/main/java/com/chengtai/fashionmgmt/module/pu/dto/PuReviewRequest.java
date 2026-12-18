package com.chengtai.fashionmgmt.module.pu.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/** 采购评审请求：submit-review 传 reviewerId；review 传 result + reason。 */
@Data
public class PuReviewRequest {
    @Schema(description = "指定评审人ID（提交评审时必填）")
    private Long reviewerId;

    @Schema(description = "评审结果：1 通过 2 不通过（评审人评审时必填）")
    private Integer result;

    @Schema(description = "评审未通过原因（不通过时必填）")
    private String reason;
}