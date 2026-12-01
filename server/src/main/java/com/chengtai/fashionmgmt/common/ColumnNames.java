package com.chengtai.fashionmgmt.common;

import java.util.regex.Pattern;

/**
 * SQL 列名校验。
 * <p>
 * 分页列表的模糊查询字段由接口层以常量传入，XML 里用 ${} 直接拼列名；
 * 为防注入，拼接前必须经过本类校验，只接受字母开头的下划线式列名。
 */
public final class ColumnNames {

    private static final Pattern SAFE = Pattern.compile("[a-z][a-z0-9_]{0,63}");

    private ColumnNames() {
    }

    /**
     * 校验列名合法后原样返回，非法直接拒绝。
     *
     * @param column 待校验的列名
     * @return 合法的列名
     */
    public static String check(String column) {
        if (column == null || !SAFE.matcher(column).matches()) {
            throw new IllegalArgumentException("非法列名：" + column);
        }
        return column;
    }
}
