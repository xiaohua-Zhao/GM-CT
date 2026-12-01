package com.chengtai.fashionmgmt.module.auth.security;

import lombok.Data;

import java.util.List;

/**
 * 数据范围条件描述。
 * <p>
 * 由 {@link DataScopeService#filter(Class, String)} 生成，交给 mapper XML 的
 * {@code DataScopeSql.Filter} 片段拼接成 SQL 条件；这样查询可以完全走手写 SQL，
 * 不必再为数据权限回退到 QueryWrapper。
 * <p>
 * mode 取值：
 * <ul>
 *   <li>NONE —— 不加条件（全部可见 / 未登录）</li>
 *   <li>OWN —— 按某一责任人列等值当前用户（column 为列名，value 为用户 ID）</li>
 *   <li>DEPT —— 按 dept_id IN (deptIds)</li>
 *   <li>DEPT_EMPTY —— 部门范围为空，等价于 dept_id = -1，查不到任何行</li>
 * </ul>
 */
@Data
public class DataScopeFilter {

    /** 不加任何条件的常量，便于调用方直接传入。 */
    public static final DataScopeFilter NONE = new DataScopeFilter("NONE", null, null, null, null);

    private final String mode;
    private final String alias;
    private final String column;
    private final Long value;
    private final List<Long> deptIds;

    public DataScopeFilter(String mode, String alias, String column, Long value, List<Long> deptIds) {
        this.mode = mode;
        this.alias = alias;
        this.column = column;
        this.value = value;
        this.deptIds = deptIds;
    }
}
