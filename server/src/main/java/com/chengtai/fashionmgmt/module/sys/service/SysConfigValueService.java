package com.chengtai.fashionmgmt.module.sys.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chengtai.fashionmgmt.common.AbstractBaseService;
import com.chengtai.fashionmgmt.common.BusinessValidationException;
import com.chengtai.fashionmgmt.module.sys.entity.SysConfigValue;
import com.chengtai.fashionmgmt.module.sys.mapper.SysConfigValueMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

/** 公共信息配置值服务。 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SysConfigValueService extends AbstractBaseService<SysConfigValueMapper, SysConfigValue> {
    @Override
    @Transactional
    public boolean create(SysConfigValue entity) {
        log.info("[SYS_CONFIG][VALUE][CREATE][IN] defineId={} setValue={}", entity.getDefineId(), entity.getSetValue());
        entity.setId(null);
        validate(entity);
        if (exists(entity.getDefineId(), entity.getSetCode(), entity.getSetValue(), null)) {
            throw new BusinessValidationException("该配置值已经存在，请勿重复");
        }
        if (entity.getStatus() == null) entity.setStatus(1);
        if (entity.getSortNo() == null) entity.setSortNo(0);
        return save(entity);
    }

    @Override
    @Transactional
    public boolean update(SysConfigValue entity) {
        SysConfigValue existing = getById(entity.getId());
        if (existing == null) throw new BusinessValidationException("配置值不存在");
        validate(entity);
        if (exists(entity.getDefineId(), entity.getSetCode(), entity.getSetValue(), entity.getId())) {
            throw new BusinessValidationException("该配置值已经存在，请勿重复");
        }
        if (entity.getStatus() == null) entity.setStatus(existing.getStatus());
        if (entity.getSortNo() == null) entity.setSortNo(existing.getSortNo());
        return updateById(entity);
    }

    /** 分页查询某个配置定义下的值。 */
    public IPage<SysConfigValue> pageByDefine(long current, long size, Long defineId, String keyword) {
        QueryWrapper<SysConfigValue> query = new QueryWrapper<>();
        if (defineId != null) query.eq("define_id", defineId);
        if (StringUtils.hasText(keyword)) {
            query.and(wrapper -> wrapper.like("set_code", keyword.trim()).or()
                    .like("set_value", keyword.trim()).or().like("set_desc", keyword.trim()));
        }
        query.orderByAsc("sort_no", "value_id");
        return page(new Page<>(Math.max(1, current), Math.min(200, Math.max(1, size))), query);
    }

    /** 查询一个配置定义下启用值。 */
    public List<SysConfigValue> listEnabled(Long defineId) {
        if (defineId == null) return List.of();
        return list(new QueryWrapper<SysConfigValue>()
                .eq("define_id", defineId).eq("status", 1).eq("is_del", 0)
                .orderByAsc("sort_no", "value_id"));
    }

    private boolean exists(Long defineId, String code, String value, Long excludeId) {
        QueryWrapper<SysConfigValue> query = new QueryWrapper<SysConfigValue>()
                .eq("define_id", defineId).eq("is_del", 0);
        if (StringUtils.hasText(code)) query.eq("set_code", code.trim());
        else query.eq("set_value", value);
        if (excludeId != null) query.ne("value_id", excludeId);
        Long count = count(query);
        return count != null && count > 0;
    }

    private void validate(SysConfigValue entity) {
        if (entity == null) throw new BusinessValidationException("配置值不能为空");
        if (entity.getDefineId() == null) throw new BusinessValidationException("配置编号不能为空");
        if (!StringUtils.hasText(entity.getSetCode())) throw new BusinessValidationException("设置编码不能为空");
        if (!StringUtils.hasText(entity.getSetValue())) throw new BusinessValidationException("设置值不能为空");
        entity.setSetCode(entity.getSetCode().trim());
        entity.setSetValue(entity.getSetValue().trim());
        if (entity.getSetDesc() != null) entity.setSetDesc(entity.getSetDesc().trim());
        if (entity.getExtValue1() != null) entity.setExtValue1(entity.getExtValue1().trim());
        if (entity.getExtValue2() != null) entity.setExtValue2(entity.getExtValue2().trim());
    }
}
