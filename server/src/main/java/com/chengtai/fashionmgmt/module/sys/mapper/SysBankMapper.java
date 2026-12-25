package com.chengtai.fashionmgmt.module.sys.mapper;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chengtai.fashionmgmt.module.fin.dto.FinCompanyAccountOption;
import com.chengtai.fashionmgmt.module.fin.dto.FinCompanyAccountStat;
import com.chengtai.fashionmgmt.module.sys.entity.SysBank;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 银行账户持久层，对应 t_sys_bank。 */
@Mapper
public interface SysBankMapper extends BaseMapper<SysBank> {
    /** 查询单位或供应商名下的全部有效银行账户。 */
    List<SysBank> listByOwner(@Param("ownerType") Integer ownerType, @Param("ownerId") Long ownerId);

    /** 新增银行账户并回填主键。 */
    @Options(useGeneratedKeys = true, keyProperty = "entity.id")
    int insertBusiness(@Param("entity") SysBank entity, @Param("createdBy") Long createdBy);

    /** 修改指定单位或供应商名下的银行账户。 */
    int updateBusiness(@Param("entity") SysBank entity);

    /** 逻辑删除指定单位或供应商名下的银行账户。 */
    int deleteBusiness(@Param("id") Long id, @Param("ownerType") Integer ownerType, @Param("ownerId") Long ownerId);

    /** 查询公司内部账户列表（含实时余额与当月/上月收支统计），公共账户聚合统计不受数据权限过滤。 */
    @InterceptorIgnore(dataPermission = "true")
    List<FinCompanyAccountStat> listCompanyAccountStats();

    /** 查询启用的公司内部账户下拉选项（含当前余额）；companyId>0 时只返回通用账户或该公司专属账户。 */
    @InterceptorIgnore(dataPermission = "true")
    List<FinCompanyAccountOption> listCompanyAccountOptions(@Param("companyId") Long companyId);

    /** 按主键查询未删除的公司内部账户。 */
    SysBank findCompanyAccount(@Param("id") Long id);

    /** 锁定未删除的公司内部账户行（SELECT ... FOR UPDATE），用于调度终审并发余额校验。 */
    SysBank lockCompanyAccount(@Param("id") Long id);

    /** 查询全部未删除公司内部账户的ID与名称（轻量查询，供调度单列表回填账户名称）。 */
    List<SysBank> listCompanyAccountNames();

    /** 查询单个公司内部账户的实时余额（期初余额 + 已审核流水），供调度余额校验。 */
    @InterceptorIgnore(dataPermission = "true")
    java.math.BigDecimal findCompanyAccountBalance(@Param("id") Long id);

    /** 统计同一公司内部账户中账号重复数量。 */
    int countCompanyAccountNo(@Param("accountNo") String accountNo, @Param("excludeId") Long excludeId);

    /** 清除公司内部账户默认标记（排除指定账户）。 */
    int clearCompanyDefault(@Param("excludeId") Long excludeId);

    /** 设置指定公司内部账户为默认账户。 */
    int setCompanyDefault(@Param("id") Long id);

    /** 新增公司内部账户。 */
    @Options(useGeneratedKeys = true, keyProperty = "entity.id")
    int insertCompanyAccount(@Param("entity") SysBank entity, @Param("createdBy") Long createdBy);

    /** 修改公司内部账户。 */
    int updateCompanyAccount(@Param("entity") SysBank entity);

    /** 逻辑删除公司内部账户。 */
    int deleteCompanyAccount(@Param("id") Long id);
}