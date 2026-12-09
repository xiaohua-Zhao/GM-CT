package com.chengtai.fashionmgmt.module.sys.service.impl;

import com.chengtai.fashionmgmt.common.AbstractBaseService;
import com.chengtai.fashionmgmt.common.BusinessValidationException;
import com.chengtai.fashionmgmt.common.Constants;
import com.chengtai.fashionmgmt.module.auth.context.LoginUserContext;
import com.chengtai.fashionmgmt.module.sys.entity.SysBank;
import com.chengtai.fashionmgmt.module.sys.mapper.SysBankMapper;
import com.chengtai.fashionmgmt.module.sys.service.SysBankService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/** 银行账户服务实现，通过 Mapper 操作 t_sys_bank。 */
@Slf4j
@Service
public class SysBankServiceImpl extends AbstractBaseService<SysBankMapper, SysBank> implements SysBankService {
    /** 查询单位或供应商名下银行账户。 */
    @Override
    public List<SysBank> listByOwner(Integer ownerType, Long ownerId) {
        validateOwner(ownerType, ownerId);
        return baseMapper.listByOwner(ownerType, ownerId);
    }

    /**
     * 整组保存银行账户：新增、修改、删除都在同一事务内完成。
     * ownerType=1 单位，ownerType=2 供应商。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<SysBank> replaceByOwner(Integer ownerType, Long ownerId, List<SysBank> rows) {
        validateOwner(ownerType, ownerId);
        List<SysBank> existing = baseMapper.listByOwner(ownerType, ownerId);
        Set<Long> existingIds = new HashSet<>();
        existing.forEach(row -> existingIds.add(row.getId()));

        List<SysBank> inputs = rows == null ? new ArrayList<>() : rows;
        Set<Long> submittedIds = new HashSet<>();
        Set<String> accountNos = new HashSet<>();
        boolean defaultAssigned = false;
        boolean hadDefault = hasDefault(inputs);

        for (int index = 0; index < inputs.size(); index++) {
            SysBank row = inputs.get(index);
            if (row.getId() != null && !existingIds.contains(row.getId())) {
                throw new BusinessValidationException("银行账户不属于当前单位或供应商");
            }
            if (row.getId() != null && !submittedIds.add(row.getId())) {
                throw new BusinessValidationException("银行账户不能重复提交");
            }
            normalize(row, ownerType, ownerId, index == 0 && !hadDefault);
            if (!accountNos.add(row.getAccountNo())) {
                throw new BusinessValidationException("同一单位或供应商的银行账号不能重复：" + row.getAccountNo());
            }
            if (Objects.equals(row.getIsDefault(), 1)) {
                if (defaultAssigned) row.setIsDefault(0);
                else defaultAssigned = true;
            }
        }

        for (SysBank old : existing) {
            if (!submittedIds.contains(old.getId())) {
                baseMapper.deleteBusiness(old.getId(), ownerType, ownerId);
            }
        }

        Long userId = currentUserId();
        for (SysBank row : inputs) {
            int affected = row.getId() == null
                    ? baseMapper.insertBusiness(row, userId)
                    : baseMapper.updateBusiness(row);
            if (affected != 1) throw new BusinessValidationException("保存银行账户失败：" + row.getAccountNo());
        }
        log.info("[SYS_BANK][REPLACE][OUT] ownerType={} ownerId={} count={}", ownerType, ownerId, inputs.size());
        return baseMapper.listByOwner(ownerType, ownerId);
    }

    /** 判断提交数据中是否已经指定默认账户。 */
    private boolean hasDefault(List<SysBank> rows) {
        return rows.stream().anyMatch(row -> Objects.equals(row.getIsDefault(), 1));
    }

    /** 规范化银行账户字段并校验必填项。 */
    private void normalize(SysBank row, Integer ownerType, Long ownerId, boolean forceDefault) {
        if (row == null) throw new BusinessValidationException("银行账户数据不能为空");
        row.setOwnerType(ownerType);
        row.setOwnerId(ownerId);
        row.setBankName(trim(row.getBankName()));
        row.setBranchName(trim(row.getBranchName()));
        row.setAccountName(trim(row.getAccountName()));
        row.setAccountNo(trim(row.getAccountNo()));
        row.setRemark(trim(row.getRemark()));
        if (!StringUtils.hasText(row.getBankName())) throw new BusinessValidationException("开户行不能为空");
        if (!StringUtils.hasText(row.getAccountName())) throw new BusinessValidationException("账户名称不能为空");
        if (!StringUtils.hasText(row.getAccountNo())) throw new BusinessValidationException("银行账号不能为空");
        if (row.getAccountType() == null) row.setAccountType(1);
        if (!StringUtils.hasText(row.getCurrency())) row.setCurrency(Constants.DefaultValue.CURRENCY_CNY);
        if (row.getStatus() == null) row.setStatus(1);
        row.setIsDefault(forceDefault ? 1 : (Objects.equals(row.getIsDefault(), 1) ? 1 : 0));
        if (!StringUtils.hasText(row.getEffDate())) row.setEffDate(null);
    }

    /** 只允许维护单位和供应商银行账户。 */
    private void validateOwner(Integer ownerType, Long ownerId) {
        if (!Objects.equals(ownerType, 1) && !Objects.equals(ownerType, 2)) {
            throw new BusinessValidationException("银行账户归属类型只能是单位或供应商");
        }
        if (ownerId == null) throw new BusinessValidationException("请先保存单位或供应商");
    }

    /** 去除文本首尾空白。 */
    private String trim(String value) {
        return value == null ? null : value.trim();
    }

    /** 获取当前登录用户 ID。 */
    private Long currentUserId() {
        LoginUserContext.LoginUser user = LoginUserContext.get();
        return user == null ? null : user.id();
    }
}