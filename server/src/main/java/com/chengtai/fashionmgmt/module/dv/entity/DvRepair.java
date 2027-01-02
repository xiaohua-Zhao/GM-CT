package com.chengtai.fashionmgmt.module.dv.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.chengtai.fashionmgmt.common.LogicEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/** 设备报修记录，对应表 ct_gm.t_dv_repair。 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ct_gm.t_dv_repair")
public class DvRepair extends LogicEntity implements com.chengtai.fashionmgmt.common.CompanyOwned {
    private Long companyId;
    @TableField(exist = false)
    private String companyName;
    @TableId(value = "repair_id", type = IdType.AUTO)
    private Long id;

    private Long deptId;
    private String repairNo;
    private Long deviceId;
    private String deviceNo;
    private String deviceName;
    private String factoryName;
    private String location;
    private String reportDate;
    private String problemDesc;
    private Long reporterId;
    private String reporterName;
    private Integer beforeDeviceStatus;
    private Long repairerId;
    private String repairerName;
    /** 处理进度：10待领取 20待维修 30已完成 */
    private Integer repairStatus;
    private String claimTime;
    private String completeTime;
    private String completeDate;
    private String completeResult;
    private BigDecimal completeCost;
    private String completeRemark;
    private String remark;
    /** 业务类型：1报修 2保养 */
    private Integer bizType;
    /** 保养类型：日常保养/一级保养/二级保养/定期保养 */
    private String maintainType;
    /** 保养项目/内容 */
    private String maintainContent;
    /** 保养周期 */
    private String maintainCycle;
    /** 下次保养日期 */
    private String nextMaintainDate;
    /** 保养结果 */
    private String maintainResult;
}