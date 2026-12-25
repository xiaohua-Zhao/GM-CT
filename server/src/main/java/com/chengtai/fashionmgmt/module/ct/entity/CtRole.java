package com.chengtai.fashionmgmt.module.ct.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.chengtai.fashionmgmt.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.Objects;

/**
 * 角色管理实体，对应表 t_ct_role。
 *
 * <p>角色授权范围是 4 项互斥单选，前端统一读写 {@link #authScope}，
 * 数据库仍拆成 data_scope（公司内数据范围）与 cross_company（是否跨公司）两个字段：
 * 1 全公司 → (dataScope=1, crossCompany=1)；2 本公司全部 → (1, 0)；
 * 3 本部门及下级 → (2, 0)；4 仅本人 → (3, 0)。</p>
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ct_gm.t_ct_role")
public class CtRole extends BaseEntity {
    /** 授权范围：全公司（所有公司的数据）。 */
    public static final int AUTH_SCOPE_ALL_COMPANY = 1;
    /** 授权范围：本公司全部（仅登录人所属公司的全部数据）。 */
    public static final int AUTH_SCOPE_COMPANY_ALL = 2;
    /** 授权范围：本部门及下级（本公司内本部门及下级部门）。 */
    public static final int AUTH_SCOPE_DEPT_SUB = 3;
    /** 授权范围：仅本人（本公司内本人经手的数据）。 */
    public static final int AUTH_SCOPE_SELF = 4;

    @TableId(value = "role_id", type = IdType.AUTO)
    private Long id;
    private String roleCode; // 角色编码
    private String roleName; // 角色名称
    private Integer roleType = 2; // 角色类型
    private Integer dataScope; // 数据范围（公司内）：1 本公司全部 2 本部门及下级 3 仅本人（缺省由服务层补 2）
    private Integer crossCompany; // 是否跨公司授权（全公司）：1 是 0 否，仅允许与 dataScope=1 搭配
    private Integer inheritDept = 1; // 是否部门继承
    private Integer status = 1; // 状态
    private Integer sortNo = 0; // 排序
    private String remark; // 备注

    /**
     * 授权范围（前端单选值，非数据库字段）。
     * <p>写入时：请求体带 authScope 则由 CtRoleServiceImpl 换算成 data_scope + cross_company；
     * 读取时：未显式传入则由 data_scope + cross_company 推导，供列表和弹窗回显。</p>
     */
    @TableField(exist = false)
    private Integer authScope;

    /** 读取授权范围：优先取请求传入值，否则由 data_scope + cross_company 推导。 */
    public Integer getAuthScope() {
        if (authScope != null) return authScope;
        if (Objects.equals(dataScope, 1)) {
            return Objects.equals(crossCompany, 1) ? AUTH_SCOPE_ALL_COMPANY : AUTH_SCOPE_COMPANY_ALL;
        }
        if (Objects.equals(dataScope, 2)) return AUTH_SCOPE_DEPT_SUB;
        if (Objects.equals(dataScope, 3)) return AUTH_SCOPE_SELF;
        return null;
    }

    /** 接收前端提交的授权范围单选值，保存前由服务层换算为 data_scope + cross_company。 */
    public void setAuthScope(Integer authScope) {
        this.authScope = authScope;
    }

    /** 只取本次请求实际传入的授权范围（不推导），供服务层判断应按 authScope 还是旧字段处理。 */
    public Integer rawAuthScope() {
        return this.authScope;
    }
}