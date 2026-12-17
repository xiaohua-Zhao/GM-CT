package com.chengtai.fashionmgmt.module.sys.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.chengtai.fashionmgmt.common.AbstractBaseService;
import com.chengtai.fashionmgmt.common.BusinessValidationException;
import com.chengtai.fashionmgmt.module.sys.entity.SysConfigDefine;
import com.chengtai.fashionmgmt.module.sys.entity.SysConfigValue;
import com.chengtai.fashionmgmt.module.sys.mapper.SysConfigDefineMapper;
import com.chengtai.fashionmgmt.module.sys.mapper.SysConfigValueMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

/** 公共信息配置定义服务。 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SysConfigDefineService extends AbstractBaseService<SysConfigDefineMapper, SysConfigDefine> {
    private final SysConfigValueMapper valueMapper;

    @Override
    @Transactional
    public boolean create(SysConfigDefine entity) {
        log.info("[SYS_CONFIG][DEFINE][CREATE][IN] moduleId={} bizType={}", entity.getModuleId(), entity.getBizType());
        entity.setId(null);
        validate(entity);
        if (exists(entity.getModuleId(), entity.getBizType(), null)) {
            throw new BusinessValidationException("该模块和业务类型已经配置，请勿重复新增");
        }
        if (entity.getStatus() == null) entity.setStatus(1);
        if (entity.getSortNo() == null) entity.setSortNo(0);
        return save(entity);
    }

    @Override
    @Transactional
    public boolean update(SysConfigDefine entity) {
        SysConfigDefine existing = getById(entity.getId());
        if (existing == null) throw new BusinessValidationException("配置定义不存在");
        validate(entity);
        if (exists(entity.getModuleId(), entity.getBizType(), entity.getId())) {
            throw new BusinessValidationException("该模块和业务类型已经配置，请勿重复");
        }
        if (entity.getStatus() == null) entity.setStatus(existing.getStatus());
        if (entity.getSortNo() == null) entity.setSortNo(existing.getSortNo());
        return updateById(entity);
    }

    @Override
    @Transactional
    public boolean delete(Long id) {
        Long count = valueMapper.selectCount(new QueryWrapper<SysConfigValue>()
                .eq("define_id", id).eq("is_del", 0));
        if (count != null && count > 0) throw new BusinessValidationException("请先删除该配置定义下的配置值");
        return super.delete(id);
    }

    /** 查询启用的配置定义。 */
    public SysConfigDefine activeDefine(String moduleId, String bizType) {
        return getOne(new QueryWrapper<SysConfigDefine>()
                .eq("module_id", moduleId).eq("biz_type", bizType)
                .eq("status", 1).eq("is_del", 0).last("LIMIT 1"));
    }

    public List<SysConfigDefine> listEnabled() {
        return list(new QueryWrapper<SysConfigDefine>()
                .eq("status", 1).eq("is_del", 0).orderByAsc("sort_no", "define_id"));
    }

    private boolean exists(String moduleId, String bizType, Long excludeId) {
        QueryWrapper<SysConfigDefine> query = new QueryWrapper<SysConfigDefine>()
                .eq("module_id", moduleId).eq("biz_type", bizType).eq("is_del", 0);
        if (excludeId != null) query.ne("define_id", excludeId);
        Long count = count(query);
        return count != null && count > 0;
    }

    private void validate(SysConfigDefine entity) {
        if (entity == null) throw new BusinessValidationException("配置定义不能为空");
        if (!StringUtils.hasText(entity.getModuleId())) throw new BusinessValidationException("模块代码不能为空");
        if (!StringUtils.hasText(entity.getModuleName())) throw new BusinessValidationException("模块说明不能为空");
        if (!StringUtils.hasText(entity.getBizType())) throw new BusinessValidationException("业务类型不能为空");
        if (!StringUtils.hasText(entity.getBizTypeName())) throw new BusinessValidationException("业务类型说明不能为空");
        entity.setModuleId(entity.getModuleId().trim());
        entity.setModuleName(entity.getModuleName().trim());
        entity.setBizType(entity.getBizType().trim());
        entity.setBizTypeName(entity.getBizTypeName().trim());
        if (!StringUtils.hasText(entity.getSetType())) entity.setSetType("TEXT");
        else entity.setSetType(entity.getSetType().trim());
    }
}
