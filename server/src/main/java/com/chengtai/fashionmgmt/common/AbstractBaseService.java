package com.chengtai.fashionmgmt.common;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.metadata.TableFieldInfo;
import com.baomidou.mybatisplus.core.metadata.TableInfo;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.chengtai.fashionmgmt.module.auth.context.CompanyContext;
import com.chengtai.fashionmgmt.module.auth.security.DataScopeService;
import com.chengtai.fashionmgmt.module.ct.service.CompanyService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

public abstract class AbstractBaseService<M extends BaseMapper<T>, T extends BaseEntity>
        extends ServiceImpl<M, T> implements BaseService<T> {
    @Autowired
    protected DataScopeService dataScopeService;
    @Autowired
    protected CompanyService companyService;

    /**
     * 按页码、每页条数和可选关键字分页查询，并按创建时间倒序返回。
     */
    @Override
    public IPage<T> page(long current, long size, String keyword, String keywordColumn) {
        QueryWrapper<T> query = new QueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            query.like(keywordColumn, keyword.trim());
        }
        if (dataScopeService != null) dataScopeService.apply(query, getEntityClass());
        query.orderByDesc("created_at");
        IPage<T> result = page(new Page<>(current, size), query);
        if (companyService != null) companyService.fillCompanyNames(result.getRecords());
        return result;
    }

    /**
     * 带通用筛选条件的分页查询：筛选参数按实体字段名匹配，字符串字段做模糊匹配、数值/枚举字段做等值匹配，
     * 以 Start/End 结尾的键按日期区间处理；无法识别的参数忽略，避免不同页面筛选条件互相影响。
     */
    @Override
    public IPage<T> pageWithFilters(long current, long size, String keyword, String keywordColumn, Map<String, Object> filters) {
        QueryWrapper<T> query = new QueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            query.like(keywordColumn, keyword.trim());
        }
        applyFilters(query, filters);
        if (dataScopeService != null) dataScopeService.apply(query, getEntityClass());
        query.orderByDesc("created_at");
        IPage<T> result = page(new Page<>(current, size), query);
        if (companyService != null) companyService.fillCompanyNames(result.getRecords());
        return result;
    }

    /** 将列表筛选参数安全地转换为查询条件，只接受实体已映射的字段。 */
    protected void applyFilters(QueryWrapper<T> query, Map<String, Object> filters) {
        if (query == null || filters == null || filters.isEmpty()) return;
        TableInfo tableInfo = TableInfoHelper.getTableInfo(getEntityClass());
        if (tableInfo == null) return;
        Map<String, TableFieldInfo> fieldMap = new LinkedHashMap<>();
        for (TableFieldInfo field : tableInfo.getFieldList()) {
            fieldMap.put(field.getProperty(), field);
            fieldMap.putIfAbsent(field.getColumn(), field);
        }
        for (Map.Entry<String, Object> entry : filters.entrySet()) {
            String key = entry.getKey();
            Object raw = entry.getValue();
            if (!StringUtils.hasText(key) || raw == null) continue;
            if ("current".equals(key) || "size".equals(key) || "keyword".equals(key)) continue;
            String text = String.valueOf(raw).trim();
            if (text.isEmpty()) continue;
            boolean rangeStart = key.endsWith("Start");
            boolean rangeEnd = key.endsWith("End");
            String baseKey = rangeStart ? key.substring(0, key.length() - "Start".length())
                    : rangeEnd ? key.substring(0, key.length() - "End".length()) : key;
            TableFieldInfo field = fieldMap.get(baseKey);
            if (field == null) continue;
            String column = field.getColumn();
            if (rangeStart) {
                query.ge(column, text);
                continue;
            }
            if (rangeEnd) {
                query.le(column, text);
                continue;
            }
            Class<?> type = field.getPropertyType();
            if (type == String.class) {
                query.like(column, text);
            } else if (type == Integer.class || type == int.class) {
                try { query.eq(column, Integer.valueOf(text)); } catch (NumberFormatException ignored) { }
            } else if (type == Long.class || type == long.class) {
                try { query.eq(column, Long.valueOf(text)); } catch (NumberFormatException ignored) { }
            } else if (type == BigDecimal.class) {
                try { query.eq(column, new BigDecimal(text)); } catch (NumberFormatException ignored) { }
            } else if (type == Boolean.class || type == boolean.class) {
                query.eq(column, "true".equalsIgnoreCase(text) || "1".equals(text));
            } else {
                query.eq(column, text);
            }
        }
    }

    /**
     * 根据主键查询一条实体，供详情接口和内部业务复用。
     */
    @Override
    public T findById(Long id) {
        return getById(id);
    }

    /**
     * 使用 MyBatis-Plus 通用能力保存一条实体。
     */
    @Override
    public boolean create(T entity) {
        if (entity instanceof CompanyOwned owned && (owned.getCompanyId() == null || owned.getCompanyId() <= 0)) {
            if (CompanyContext.available()) {
                owned.setCompanyId(CompanyContext.requireWriteCompanyId());
            } else {
                Long companyId = CompanyContext.currentWriteCompanyId();
                if (companyId != null && companyId > 0) owned.setCompanyId(companyId);
            }
        }
        return save(entity);
    }

    /**
     * 使用 MyBatis-Plus 通用能力按主键更新实体。
     */
    @Override
    public boolean update(T entity) {
        return updateById(entity);
    }

    /**
     * 使用 MyBatis-Plus 通用能力按主键删除实体。
     */
    @Override
    public boolean delete(Long id) {
        return removeById(id);
    }
}
