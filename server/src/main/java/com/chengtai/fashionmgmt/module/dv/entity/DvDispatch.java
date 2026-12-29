package com.chengtai.fashionmgmt.module.dv.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.chengtai.fashionmgmt.common.LogicEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/** 设备调度记录，对应表 ct_gm.t_dv_dispatch。 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ct_gm.t_dv_dispatch")
public class DvDispatch extends LogicEntity implements com.chengtai.fashionmgmt.common.CompanyOwned {
    private Long companyId;
    @TableField(exist = false)
    private String companyName;
    @TableId(value = "dispatch_id", type = IdType.AUTO)
    private Long id;

    private Long deptId;
    private String dispatchNo;
    private Long deviceId;
    private String deviceNo;
    private String deviceName;

    /** 调度前设备快照 */
    private Long sourceFactoryId;
    private String sourceFactoryName;
    private Long sourceDeptId;
    private String sourceDeptName;
    private String sourceLocation;
    private Long sourceKeeperId;
    private String sourceKeeperName;
    private Integer beforeDeviceStatus;

    /** 调度目标 */
    private Long toFactoryId;
    private String toFactoryName;
    private Long toDeptId;
    private String toDeptName;
    private String toLocation;
    private Long toKeeperId;
    private String toKeeperName;

    /** 运输与维修人员 */
    private Long driverId;
    private String driverName;
    private Long senderId;
    private String senderName;
    private Long repairerId;
    private String repairerName;

    /** 调度进度：10待拉货 20调度中 30已送达；处理进度：10待领取 20待维修 30已完成 */
    private String expectDispatchDate;
    private String actualDispatchDate;
    private Integer deliveryStatus;
    private Integer repairStatus;
    private String claimTime;
    private String completeTime;
    private String completeDate;
    private String completeResult;
    private BigDecimal completeCost;
    private String completeRemark;
    private String remark;
}