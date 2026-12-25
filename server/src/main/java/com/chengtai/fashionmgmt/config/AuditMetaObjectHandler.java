package com.chengtai.fashionmgmt.config;

import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import com.chengtai.fashionmgmt.common.CompanyOwned;
import com.chengtai.fashionmgmt.module.auth.context.CompanyContext;
import com.chengtai.fashionmgmt.module.auth.context.LoginUserContext;
import org.apache.ibatis.reflection.MetaObject;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
public class AuditMetaObjectHandler implements MetaObjectHandler {
    /**
     * MyBatis-Plus 新增时自动填充创建时间、更新时间和创建人。
     */
    @Override
    public void insertFill(MetaObject metaObject) {
        LocalDateTime now = LocalDateTime.now();
        strictInsertFill(metaObject, "createdAt", LocalDateTime.class, now);
        strictInsertFill(metaObject, "updatedAt", LocalDateTime.class, now);
        if (metaObject.hasSetter("createdBy") && getFieldValByName("createdBy", metaObject) == null) {
            LoginUserContext.LoginUser user = LoginUserContext.get();
            if (user != null) {
                setFieldValByName("createdBy", user.id(), metaObject);
            }
        }
        if (metaObject.hasSetter("isDel") && getFieldValByName("isDel", metaObject) == null) {
            setFieldValByName("isDel", 0, metaObject);
        }
        // 公司归属实体：新增时未显式指定（继承来源单据）则默认填入当前写入公司
        Object original = metaObject.getOriginalObject();
        if (original instanceof CompanyOwned && metaObject.hasSetter("companyId")) {
            Object value = getFieldValByName("companyId", metaObject);
            boolean empty = value == null || (value instanceof Number number && number.longValue() <= 0);
            if (empty) {
                Long companyId = CompanyContext.currentWriteCompanyId();
                if (companyId != null && companyId > 0) {
                    setFieldValByName("companyId", companyId, metaObject);
                }
            }
        }
    }

    /**
     * MyBatis-Plus 修改时自动填充更新时间。
     */
    @Override
    public void updateFill(MetaObject metaObject) {
        strictUpdateFill(metaObject, "updatedAt", LocalDateTime.class, LocalDateTime.now());
    }
}
