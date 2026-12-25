package com.chengtai.fashionmgmt.module.auth.security;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.TableFieldInfo;
import com.baomidou.mybatisplus.core.metadata.TableInfo;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.chengtai.fashionmgmt.module.auth.context.LoginUserContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Set;
import java.util.stream.Collectors;

/** 把角色数据范围转换成查询条件，避免列表和详情越权读取其他部门数据。 */
@Service
@RequiredArgsConstructor
public class DataScopeService {
    private final AuthorizationService authorizationService;
    private final CompanyChildScope companyChildScope;

    /** 给业务查询追加当前员工的数据范围条件。 */
    public <T> void apply(QueryWrapper<T> query, Class<T> entityClass) {
        LoginUserContext.LoginUser user = LoginUserContext.get();
        if (user == null || query == null || entityClass == null) return;
        // 基础资料/公共信息为全局共享数据，不按部门范围过滤（页面和动作权限仍由接口鉴权控制）。
        if (SharedDataScope.isShared(entityClass)) return;
        // 无 company_id 的子表通过父单 company_id 做公司隔离（先于范围判断，scope.all 也不能跳过）
        companyChildScope.applyCompanyFilter(query, entityClass);
        AuthorizationService.DataScope scope = authorizationService.dataScope(user.id());
        if (scope.all()) return;
        Set<String> columns = columns(entityClass);
        if (scope.ownOnly()) {
            if (columns.contains("staff_id")) {
                query.eq("staff_id", user.id());
                return;
            }
            if (columns.contains("salesman_id")) {
                query.eq("salesman_id", user.id());
                return;
            }
            if (columns.contains("operator_id")) {
                query.eq("operator_id", user.id());
                return;
            }
            if (columns.contains("uploader_id")) {
                query.eq("uploader_id", user.id());
                return;
            }
            if (columns.contains("created_by")) {
                query.eq("created_by", user.id());
                return;
            }
        }
        if (columns.contains("dept_id")) {
            if (scope.deptIds().isEmpty()) query.eq("dept_id", -1L);
            else query.in("dept_id", scope.deptIds());
        }
    }

    /** 详情、修改、删除接口的实体级数据范围校验。 */
    public boolean canAccess(Object entity) {
        LoginUserContext.LoginUser user = LoginUserContext.get();
        return user != null && authorizationService.canAccessEntity(user.id(), entity);
    }

    /**
     * 把手写 SQL 需要的数据范围解析成条件描述，供 mapper XML 的 DataScopeSql.Filter 片段使用。
     * <p>
     * 语义与 {@link #apply(QueryWrapper, Class)} 完全一致，只是不再依赖 QueryWrapper：
     * 未登录或全部可见 → NONE；只看自己 → 按 staff_id / salesman_id / operator_id /
     * uploader_id / created_by 中第一个存在的列等值；否则按 dept_id 取部门集合。
     *
     * @param entityClass 查询涉及的主实体，用于取列名集合
     * @param alias       该实体在 SQL 中的表别名，只接受字母开头的下划线式别名
     * @return 可用于 XML 片段的条件描述
     */
    public DataScopeFilter filter(Class<?> entityClass, String alias) {
        LoginUserContext.LoginUser user = LoginUserContext.get();
        if (user == null || entityClass == null) return DataScopeFilter.NONE;
        if (SharedDataScope.isShared(entityClass)) return DataScopeFilter.NONE;
        AuthorizationService.DataScope scope = authorizationService.dataScope(user.id());
        if (scope.all()) return DataScopeFilter.NONE;
        if (alias == null || !alias.matches("[a-z][a-z0-9_]{0,15}")) {
            throw new IllegalArgumentException("非法表别名：" + alias);
        }
        Set<String> columns = columns(entityClass);
        if (scope.ownOnly()) {
            for (String column : new String[]{"staff_id", "salesman_id", "operator_id", "uploader_id", "created_by"}) {
                if (columns.contains(column)) {
                    return new DataScopeFilter("OWN", alias, column, user.id(), null);
                }
            }
        }
        if (columns.contains("dept_id")) {
            if (scope.deptIds().isEmpty()) return new DataScopeFilter("DEPT_EMPTY", alias, "dept_id", null, null);
            return new DataScopeFilter("DEPT", alias, "dept_id", null, new java.util.ArrayList<>(scope.deptIds()));
        }
        return DataScopeFilter.NONE;
    }

    private Set<String> columns(Class<?> entityClass) {
        TableInfo tableInfo = TableInfoHelper.getTableInfo(entityClass);
        if (tableInfo == null) return java.util.Collections.emptySet();
        Set<String> columns = tableInfo.getFieldList().stream()
                .map(TableFieldInfo::getColumn)
                .collect(Collectors.toSet());
        if (tableInfo.getKeyColumn() != null) columns.add(tableInfo.getKeyColumn());
        return columns;
    }
}
