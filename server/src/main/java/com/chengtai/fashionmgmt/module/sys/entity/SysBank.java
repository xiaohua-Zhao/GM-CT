package com.chengtai.fashionmgmt.module.sys.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.chengtai.fashionmgmt.common.BaseEntity;
import com.chengtai.fashionmgmt.common.Constants;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * 银行账户实体，对应表 t_sys_bank。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ct_gm.t_sys_bank")
public class SysBank extends BaseEntity {
    @TableId(value = "bank_id", type = IdType.AUTO)
    private Long id;
    private Integer ownerType; // 所属类型 1单位 2供应商 3公司公共账户，由业务服务显式赋值
    private Long ownerId; // 所属对象ID（公共账户固定为0）
    private Integer accountForm = 1; // 账户形态 1 银行账户 2 虚拟账户
    private Integer accountType = 1; // 账户类型 1 银行 2 现金 3 微信 4 支付宝 5 其他虚拟
    private String bankName; // 开户行
    private String branchName; // 开户支行
    private String accountName; // 账户名称
    private String accountNo; // 账号
    private String currency = Constants.DefaultValue.CURRENCY_CNY; // 币种
    private BigDecimal openingBalance = BigDecimal.ZERO; // 期初余额
    private Integer isDefault = 0; // 是否默认
    private Long managerId; // 账户管理人员 关联 t_ct_staff.staff_id
    private Integer status = 1; // 状态
    private String effDate; // 启用日期
    private String remark; // 备注
    private Long useCompanyId = 0L; // 适用公司ID：0=通用，>0=仅指定公司使用

    @TableField(exist = false)
    private String managerName; // 账户管理人员姓名
    @TableField(exist = false)
    private String useCompanyName; // 适用公司名称（通用显示空）

    @TableField(exist = false)
    private BigDecimal currentBalance; // 当前余额（期初 + 已审核流水实时计算）
}
