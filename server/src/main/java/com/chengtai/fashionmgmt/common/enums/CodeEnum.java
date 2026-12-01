package com.chengtai.fashionmgmt.common.enums;

/**
 * 统一编码枚举接口：业务状态一律在此定义，前端通过 /api/sys/options 拉取展示名。
 */
public interface CodeEnum {
    /** 数据库存储值。 */
    int code();

    /** 中文展示名。 */
    String label();

    /** 统一获取数据库存储值。 */
    default int getCode() {
        return code();
    }

    /** 统一获取中文展示名称。 */
    default String getLabel() {
        return label();
    }

    /** 判断数据库值是否等于当前枚举。 */
    default boolean matches(Integer value) {
        return value != null && value == getCode();
    }
}
