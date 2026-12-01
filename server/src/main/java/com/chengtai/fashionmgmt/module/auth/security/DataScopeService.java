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

    /** 给业务查询追加当前员工的数据范围条件。 */
    public <T> void apply(QueryWrapper<T> query, Class<T> entityClass) {
        LoginUserContext.LoginUser user = LoginUserContext.get();
        if (user == null || query == null || entityClass == null) return;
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
