package com.chengtai.fashionmgmt.module.pl.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 裁片包拆分请求。
 * <p>
 * AVG：勾选多条同规格包，按 partCount 平均拆成多份，余数依次分给前面的包；
 * CUSTOM：勾选一条包，按 qtys 指定的件数拆成多份，合计必须等于原件数。
 */
@Data
public class CutPackageSplitRequest {

    /** 待拆分的包ID。 */
    private List<Long> packageIds = new ArrayList<>();

    /** 拆分模式：AVG 平均拆分 / CUSTOM 自定义拆分。 */
    private String mode = "AVG";

    /** 平均拆分的份数。 */
    private Integer partCount;

    /** 自定义拆分每份件数。 */
    private List<BigDecimal> qtys = new ArrayList<>();

    /** 备注。 */
    private String remark;
}