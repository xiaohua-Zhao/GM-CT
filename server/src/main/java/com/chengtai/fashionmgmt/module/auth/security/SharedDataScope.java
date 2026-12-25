package com.chengtai.fashionmgmt.module.auth.security;

import com.chengtai.fashionmgmt.module.sys.entity.SysAttach;
import com.chengtai.fashionmgmt.module.sys.entity.SysBank;
import com.chengtai.fashionmgmt.module.sys.entity.SysCodeRule;
import com.chengtai.fashionmgmt.module.sys.entity.SysCodeSequence;
import com.chengtai.fashionmgmt.module.sys.entity.SysCommon;
import com.chengtai.fashionmgmt.module.sys.entity.SysMaterial;
import com.chengtai.fashionmgmt.module.sys.entity.SysProcess;
import com.chengtai.fashionmgmt.module.sys.entity.SysStyle;
import com.chengtai.fashionmgmt.module.sys.entity.SysStyleMaterial;
import com.chengtai.fashionmgmt.module.sys.entity.SysStyleProcess;
import com.chengtai.fashionmgmt.module.sys.entity.SysSupplier;
import com.chengtai.fashionmgmt.module.sys.entity.SysUnit;

import java.util.Set;

/**
 * 基础资料与公共信息的共享数据范围。
 *
 * <p>按既定口径，单位、供应商、银行账户、公共信息、款式、工序、物料及款式明细等基础资料
 * 由各公司共享查看，不按部门数据范围过滤；审批流需要区分公司，不在共享范围内。
 * 页面访问权限仍由接口权限校验控制，这里只放开行级数据范围。</p>
 */
public final class SharedDataScope {
    private static final Set<Class<?>> SHARED_ENTITIES = Set.of(
            SysUnit.class,
            SysSupplier.class,
            SysBank.class,
            SysCommon.class,
            SysStyle.class,
            SysProcess.class,
            SysMaterial.class,
            SysStyleProcess.class,
            SysStyleMaterial.class,
            SysAttach.class,
            SysCodeRule.class,
            SysCodeSequence.class
    );

    private SharedDataScope() {
    }

    public static boolean isShared(Class<?> entityClass) {
        return entityClass != null && SHARED_ENTITIES.contains(entityClass);
    }
}