package com.chengtai.fashionmgmt.module.ct.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.chengtai.fashionmgmt.common.AbstractBaseService;
import com.chengtai.fashionmgmt.module.ct.entity.CtStaff;
import com.chengtai.fashionmgmt.module.ct.entity.CtStaffDept;
import com.chengtai.fashionmgmt.module.ct.entity.CtStaffRole;
import com.chengtai.fashionmgmt.module.ct.mapper.CtStaffDeptMapper;
import com.chengtai.fashionmgmt.module.ct.mapper.CtStaffMapper;
import com.chengtai.fashionmgmt.module.ct.mapper.CtStaffRoleMapper;
import com.chengtai.fashionmgmt.module.ct.service.CtStaffService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 人员管理服务实现，通过 Mapper 操作 t_ct_staff。 */
@Service
@RequiredArgsConstructor
public class CtStaffServiceImpl extends AbstractBaseService<CtStaffMapper, CtStaff> implements CtStaffService {
    private final CtStaffDeptMapper staffDeptMapper;
    private final CtStaffRoleMapper staffRoleMapper;

    /**
     * 更新员工；员工状态变为离职或停用时，同步停用其部门关系和角色关系。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean update(CtStaff entity) {
        if (entity == null) return false;
        boolean success = super.update(entity);
        Integer status = entity.getStatus();
        if (success && entity.getId() != null && isInactiveStatus(status)) {
            disableRelations(entity.getId());
        }
        return success;
    }

    /**
     * 删除员工；同时删除其人员部门关系和人员角色关系，避免关系列表残留孤立数据。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean delete(Long id) {
        if (id == null) return false;
        staffDeptMapper.delete(new QueryWrapper<CtStaffDept>().eq("staff_id", id));
        staffRoleMapper.delete(new QueryWrapper<CtStaffRole>().eq("staff_id", id));
        return super.delete(id);
    }

    /** 员工状态 3 离职、4 停用视为不再生效。 */
    private boolean isInactiveStatus(Integer status) {
        return status != null && (status == 3 || status == 4);
    }

    /** 将员工关联的人员部门关系和人员角色关系置为停用（status=0）。 */
    private void disableRelations(Long staffId) {
        staffDeptMapper.update(null, new UpdateWrapper<CtStaffDept>()
                .eq("staff_id", staffId)
                .set("status", 0));
        staffRoleMapper.update(null, new UpdateWrapper<CtStaffRole>()
                .eq("staff_id", staffId)
                .set("status", 0));
    }
}