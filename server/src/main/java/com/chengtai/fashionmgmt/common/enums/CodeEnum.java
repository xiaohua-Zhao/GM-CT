package com.chengtai.fashionmgmt.common.enums;

/**
 * 统一编码枚举接口：业务状态一律在此定义，前端通过 /api/sys/options 拉取展示名。
 */
public interface CodeEnum {
    /** 数据库存储值。 */
    int code();

    /** 中文展示名。 */
    String label();
}
