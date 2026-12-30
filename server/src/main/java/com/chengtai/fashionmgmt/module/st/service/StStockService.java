package com.chengtai.fashionmgmt.module.st.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chengtai.fashionmgmt.common.AbstractBaseService;
import com.chengtai.fashionmgmt.common.BusinessValidationException;
import com.chengtai.fashionmgmt.module.st.entity.StStock;
import com.chengtai.fashionmgmt.module.st.entity.StWarehouse;
import com.chengtai.fashionmgmt.module.st.mapper.StStockMapper;
import com.chengtai.fashionmgmt.module.st.mapper.StWarehouseMapper;
import com.chengtai.fashionmgmt.module.sys.entity.SysMaterial;
import com.chengtai.fashionmgmt.module.sys.entity.SysStyle;
import com.chengtai.fashionmgmt.module.sys.mapper.SysMaterialMapper;
import com.chengtai.fashionmgmt.module.sys.mapper.SysStyleMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 库存管理业务服务：列表支持多字段模糊查询，新增/编辑校验物品与数量。 */
@Service
public class StStockService extends AbstractBaseService<StStockMapper, StStock> {
    @Autowired
    private StWarehouseMapper warehouseMapper;
    @Autowired
    private SysMaterialMapper materialMapper;
    @Autowired
    private SysStyleMapper styleMapper;

    /** 关键字同时模糊匹配物品编码、物品名称、规格；其他筛选条件按字段等值过滤。 */
    @Override
    public IPage<StStock> page(long current, long size, String keyword, String keywordColumn) {
        return pageWithFilters(current, size, keyword, keywordColumn, null);
    }

    @Override
    public IPage<StStock> pageWithFilters(long current, long size, String keyword, String keywordColumn,
                                          Map<String, Object> filters) {
        QueryWrapper<StStock> query = new QueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            String kw = keyword.trim();
            query.and(w -> w.like("item_code", kw).or().like("item_name", kw).or().like("spec", kw));
        }
        applyFilters(query, filters);
        if (dataScopeService != null) dataScopeService.apply(query, getEntityClass());
        query.orderByDesc("created_at");
        IPage<StStock> result = page(new Page<>(current, size), query);
        if (companyService != null) companyService.fillCompanyNames(result.getRecords());
        return result;
    }

    /** 新增库存：从所选仓库带入公司与部门，校验数量并防止同仓库、同物品、同颜色重复建账。 */
    @Override
    public boolean create(StStock entity) {
        if (entity == null) {
            throw new BusinessValidationException("请填写库存信息");
        }
        entity.setId(null);
        if (entity.getWarehouseId() == null) {
            throw new BusinessValidationException("请选择仓库");
        }
        StWarehouse warehouse = warehouseMapper.selectById(entity.getWarehouseId());
        if (warehouse == null) {
            throw new BusinessValidationException("仓库不存在或已删除，请重新选择");
        }
        if (entity.getItemType() == null || (entity.getItemType() != 1 && entity.getItemType() != 2)) {
            throw new BusinessValidationException("请选择物品类型");
        }
        if (entity.getItemId() == null || !StringUtils.hasText(entity.getItemCode()) || !StringUtils.hasText(entity.getItemName())) {
            throw new BusinessValidationException("请通过弹框选择物品");
        }
        normalizeText(entity);
        normalizeNumbers(entity);
        StStock existing = baseMapper.selectByWarehouseItem(entity.getWarehouseId(), entity.getItemType(),
                entity.getItemId(), entity.getColor());
        if (existing != null) {
            throw new BusinessValidationException("该仓库下「" + entity.getItemName() + "」已经有库存记录了，请直接编辑原记录调整数量");
        }
        entity.setCompanyId(warehouse.getCompanyId());
        entity.setDeptId(warehouse.getDeptId());
        if (entity.getStatus() == null) entity.setStatus(1);
        return super.create(entity);
    }

    /** 修改库存：仓库和物品身份不可改，只调整数量、金额、状态和备注。 */
    @Override
    public boolean update(StStock entity) {
        if (entity == null || entity.getId() == null) {
            throw new BusinessValidationException("库存记录不存在");
        }
        StStock existing = getById(entity.getId());
        if (existing == null) {
            throw new BusinessValidationException("库存记录不存在");
        }
        if (entity.getQtyOnHand() != null) existing.setQtyOnHand(entity.getQtyOnHand());
        if (entity.getLockedQty() != null) existing.setLockedQty(entity.getLockedQty());
        if (entity.getAvgPrice() != null) existing.setAvgPrice(entity.getAvgPrice());
        if (entity.getSafetyQty() != null) existing.setSafetyQty(entity.getSafetyQty());
        if (entity.getStatus() != null) existing.setStatus(entity.getStatus());
        if (entity.getRemark() != null) existing.setRemark(entity.getRemark());
        normalizeNumbers(existing);
        return super.update(existing);
    }

    /** 新增库存弹框的物品选单：按类型返回启用中的物料或成品款式，支持编码/名称/规格模糊搜索。 */
    public List<Map<String, Object>> itemOptions(Integer itemType, String keyword) {
        List<Map<String, Object>> result = new ArrayList<>();
        int type = itemType == null ? 1 : itemType;
        String kw = keyword == null ? "" : keyword.trim();
        if (type == 1) {
            QueryWrapper<SysMaterial> wrapper = new QueryWrapper<>();
            wrapper.eq("status", 1);
            if (!kw.isEmpty()) {
                wrapper.and(w -> w.like("mat_code", kw).or().like("mat_name", kw).or().like("spec", kw));
            }
            wrapper.orderByAsc("mat_code").last("LIMIT 1000");
            for (SysMaterial material : materialMapper.selectList(wrapper)) {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("itemType", 1);
                row.put("itemId", material.getId());
                row.put("itemCode", material.getMatCode());
                row.put("itemName", material.getMatName());
                row.put("spec", material.getSpec());
                row.put("color", material.getColor());
                row.put("size", "");
                row.put("unit", material.getUnit());
                row.put("price", material.getStdPrice());
                row.put("safetyQty", material.getSafetyQty());
                result.add(row);
            }
        } else {
            QueryWrapper<SysStyle> wrapper = new QueryWrapper<>();
            wrapper.eq("status", 1);
            if (!kw.isEmpty()) {
                wrapper.and(w -> w.like("style_code", kw).or().like("style_name", kw).or().like("category", kw));
            }
            wrapper.orderByAsc("style_code").last("LIMIT 1000");
            for (SysStyle style : styleMapper.selectList(wrapper)) {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("itemType", 2);
                row.put("itemId", style.getId());
                row.put("itemCode", style.getStyleCode());
                row.put("itemName", style.getStyleName());
                row.put("spec", String.join(" ", nonBlank(style.getCategory(), style.getSeason())).trim());
                row.put("color", "");
                row.put("size", "");
                row.put("unit", "件");
                row.put("price", style.getQuotePrice());
                row.put("safetyQty", BigDecimal.ZERO);
                result.add(row);
            }
        }
        return result;
    }

    private void normalizeText(StStock entity) {
        entity.setItemCode(entity.getItemCode() == null ? null : entity.getItemCode().trim());
        entity.setItemName(entity.getItemName() == null ? null : entity.getItemName().trim());
        entity.setSpec(trimToEmpty(entity.getSpec()));
        entity.setColor(trimToEmpty(entity.getColor()));
        entity.setSize(trimToEmpty(entity.getSize()));
        entity.setUnit(trimToEmpty(entity.getUnit()));
    }

    private String trimToEmpty(String value) {
        return value == null ? "" : value.trim();
    }

    private List<String> nonBlank(String... values) {
        List<String> parts = new ArrayList<>();
        for (String value : values) {
            if (StringUtils.hasText(value)) parts.add(value.trim());
        }
        return parts;
    }

    private void normalizeNumbers(StStock entity) {
        if (entity.getQtyOnHand() == null) entity.setQtyOnHand(BigDecimal.ZERO);
        if (entity.getLockedQty() == null) entity.setLockedQty(BigDecimal.ZERO);
        if (entity.getAvgPrice() == null) entity.setAvgPrice(BigDecimal.ZERO);
        if (entity.getSafetyQty() == null) entity.setSafetyQty(BigDecimal.ZERO);
        if (entity.getQtyOnHand().compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessValidationException("现存数量不能小于 0");
        }
        if (entity.getLockedQty().compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessValidationException("占用数量不能小于 0");
        }
        if (entity.getLockedQty().compareTo(entity.getQtyOnHand()) > 0) {
            throw new BusinessValidationException("占用数量不能大于现存数量");
        }
        if (entity.getAvgPrice().compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessValidationException("结存均价不能小于 0");
        }
        if (entity.getSafetyQty().compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessValidationException("安全库存不能小于 0");
        }
    }
}
