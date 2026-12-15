-- GM-CT 完整数据库建表脚本（70 张表）
-- 仅包含 CREATE DATABASE、USE 和 CREATE TABLE，不包含业务数据
-- 不包含 DROP TABLE，可在新数据库执行

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;


CREATE DATABASE /*!32312 IF NOT EXISTS*/ `ct_gm` /*!40100 DEFAULT CHARACTER SET utf8mb4 */;

USE `ct_gm`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `t_ct_dept` (
  `dept_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键 部门唯一标识',
  `dept_code` varchar(20) NOT NULL COMMENT '部门编码 如 d1、d4，全表唯一，数据范围计算用',
  `dept_name` varchar(50) NOT NULL COMMENT '部门名称 厂部 / 生产部 / 车缝一组',
  `short_name` varchar(20) DEFAULT NULL COMMENT '简称 列表与打印用，省宽度',
  `parent_id` bigint(20) DEFAULT NULL COMMENT '上级部门 根部门为空，支持多级',
  `dept_path` varchar(200) NOT NULL COMMENT '部门路径 如 /d1/d4/d5，子树查询与可见范围用',
  `dept_level` tinyint(4) NOT NULL DEFAULT '1' COMMENT '层级 1 一级，2 二级，便于报表分组',
  `leader_staff_id` bigint(20) DEFAULT NULL COMMENT '负责人 负责人自动继承部门角色',
  `status` tinyint(4) NOT NULL DEFAULT '1' COMMENT '部门状态 1 启用 0 停用 2 待生效 3 已撤销',
  `effective_date` date DEFAULT NULL COMMENT '生效日期 到期生效的部门先建后启用',
  `expire_date` date DEFAULT NULL COMMENT '失效日期 到期自动置为停用',
  `sort_no` int(11) NOT NULL DEFAULT '0' COMMENT '排序 同层部门排序',
  `remark` varchar(200) DEFAULT NULL COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间 审计字段，全表统一',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间 变更时自动刷新',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人 关联 t_ct_staff.id（跨模块）',
  `is_del` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除 0 正常 1 已删',
  PRIMARY KEY (`dept_id`),
  UNIQUE KEY `uk_dept_code` (`dept_code`),
  KEY `idx_parent_id` (`parent_id`),
  KEY `idx_leader_staff_id` (`leader_staff_id`),
  KEY `idx_created_by` (`created_by`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='部门表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `t_ct_dept_role` (
  `dept_role_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `dept_id` bigint(20) NOT NULL COMMENT '部门ID',
  `role_id` bigint(20) NOT NULL COMMENT '角色ID',
  `status` tinyint(4) NOT NULL DEFAULT '1' COMMENT '关系状态 1 生效 0 停用；停用后不再继承',
  `effective_date` date DEFAULT NULL COMMENT '生效日期 配合部门成立/调整时间',
  `remark` varchar(100) DEFAULT NULL COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间 审计字段，全表统一',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间 变更时自动刷新',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人 关联 t_ct_staff.id（跨模块）',
  `is_del` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除 0 正常 1 已删',
  PRIMARY KEY (`dept_role_id`),
  UNIQUE KEY `uk_dept_role` (`dept_id`,`role_id`),
  KEY `idx_role_id` (`role_id`),
  KEY `idx_created_by` (`created_by`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='部门-角色关系表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `t_ct_page` (
  `page_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `page_code` varchar(40) NOT NULL COMMENT '页面编码 如 order.list、stock.index，前后端共用',
  `page_name` varchar(50) NOT NULL COMMENT '页面名称 订单管理 / 库存查询',
  `module_code` varchar(20) NOT NULL COMMENT '所属模块 order/production/wage/fin/sys',
  `route_path` varchar(100) DEFAULT NULL COMMENT '路由地址 如 #/order，前端跳转用',
  `page_type` tinyint(4) NOT NULL DEFAULT '1' COMMENT '页面类型 1 列表 2 详情 3 看板 4 报表 5 系统',
  `parent_page_id` bigint(20) DEFAULT NULL COMMENT '上级页面 菜单分组用',
  `is_menu` tinyint(4) NOT NULL DEFAULT '1' COMMENT '是否进菜单 1 菜单可见 0 仅内部跳转',
  `icon` varchar(40) DEFAULT NULL COMMENT '图标 图标名，非图片',
  `sort_no` int(11) NOT NULL DEFAULT '0' COMMENT '排序 同级菜单顺序',
  `status` tinyint(4) NOT NULL DEFAULT '1' COMMENT '页面状态 1 启用 0 停用（下线页面即收回全部权限）',
  `remark` varchar(200) DEFAULT NULL COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间 审计字段，全表统一',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间 变更时自动刷新',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人 关联 t_ct_staff.id（跨模块）',
  `is_del` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除 0 正常 1 已删',
  PRIMARY KEY (`page_id`),
  UNIQUE KEY `uk_page_code` (`page_code`),
  KEY `idx_parent_page_id` (`parent_page_id`),
  KEY `idx_created_by` (`created_by`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='页面管理表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `t_ct_permission` (
  `permission_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `subject_type` tinyint(4) NOT NULL DEFAULT '1' COMMENT '主体类型 1 角色 2 部门 3 人员（人员优先级最高）',
  `subject_id` bigint(20) NOT NULL COMMENT '主体ID 按 subject_type 指向对应表的主键',
  `page_id` bigint(20) NOT NULL COMMENT '页面ID 授权的最小单位是页面',
  `action_code` varchar(30) NOT NULL DEFAULT 'view' COMMENT '动作码 view/add/edit/delete/approve/export/print',
  `oper_state` tinyint(4) NOT NULL DEFAULT '1' COMMENT '操作状态 1 授予 0 收回 2 待审；0 可覆盖继承的授予',
  `grant_source` tinyint(4) NOT NULL DEFAULT '1' COMMENT '来源 1 手工配置 2 部门继承 3 默认开通',
  `eff_time` datetime DEFAULT NULL COMMENT '生效时间 定时生效的授权',
  `expire_time` datetime DEFAULT NULL COMMENT '失效时间 临时授权到期自动收回',
  `remark` varchar(100) DEFAULT NULL COMMENT '备注 授权原因，审计用',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间 审计字段，全表统一',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间 变更时自动刷新',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人 关联 t_ct_staff.id（跨模块）',
  `is_del` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除 0 正常 1 已删',
  PRIMARY KEY (`permission_id`),
  UNIQUE KEY `uk_perm` (`subject_type`,`subject_id`,`page_id`,`action_code`),
  KEY `idx_page_id` (`page_id`),
  KEY `idx_created_by` (`created_by`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='权限表（中间表）';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `t_ct_role` (
  `role_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `role_code` varchar(30) NOT NULL COMMENT '角色编码 ADMIN/BIZ/MERCH/PATTERN/BUYER/WAREHOUSE/LEADER/WORKER/QC/FIN/BOSS/LABOR/BANK_CASHIER/CASH_CASHIER/EQUIPMENT/SAFETY',
  `role_name` varchar(40) NOT NULL COMMENT '角色名称 管理员/业务员/跟单员…',
  `role_type` tinyint(4) NOT NULL DEFAULT '2' COMMENT '角色类型 1 系统内置（不可删） 2 业务角色',
  `data_scope` tinyint(4) NOT NULL DEFAULT '2' COMMENT '数据范围 1 全部 2 本部门及下级 3 仅本人 4 指定部门',
  `inherit_dept` tinyint(4) NOT NULL DEFAULT '1' COMMENT '是否可部门继承 1 可继承 0 只能直授给人',
  `status` tinyint(4) NOT NULL DEFAULT '1' COMMENT '角色状态 1 启用 0 停用；停用即整体失效',
  `sort_no` int(11) NOT NULL DEFAULT '0' COMMENT '排序',
  `remark` varchar(200) DEFAULT NULL COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间 审计字段，全表统一',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间 变更时自动刷新',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人 关联 t_ct_staff.id（跨模块）',
  `is_del` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除 0 正常 1 已删',
  PRIMARY KEY (`role_id`),
  UNIQUE KEY `uk_role_code` (`role_code`),
  KEY `idx_created_by` (`created_by`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `t_ct_staff` (
  `staff_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `dept_id` bigint(20) DEFAULT NULL COMMENT '主部门 关联 t_ct_dept；主部门冗余，列表按部门筛人不用连关系表',
  `supervisor_id` bigint(20) DEFAULT NULL COMMENT '默认上级审核人 关联 t_ct_staff',
  `staff_code` varchar(20) NOT NULL COMMENT '工号 扫码报工、工牌都用它',
  `staff_name` varchar(30) NOT NULL COMMENT '姓名',
  `login_name` varchar(50) DEFAULT NULL COMMENT '登录名 手机号或工号；无账号时为空',
  `password_hash` varchar(100) DEFAULT NULL COMMENT '密码 BCrypt 密文，禁止明文',
  `gender` tinyint(4) DEFAULT NULL COMMENT '性别 1 男 2 女',
  `phone` varchar(20) DEFAULT NULL COMMENT '手机号 找回密码、短信通知',
  `post` varchar(30) DEFAULT NULL COMMENT '岗位 业务员/质检员/车缝工/财务',
  `status` tinyint(4) NOT NULL DEFAULT '1' COMMENT '人员状态 1 试用 2 在职 3 离职 4 停用',
  `hire_date` date DEFAULT NULL COMMENT '入职日期',
  `leave_date` date DEFAULT NULL COMMENT '离职日期 离职后自动停用账号与派工',
  `last_login_at` datetime DEFAULT NULL COMMENT '最后登录',
  `remark` varchar(200) DEFAULT NULL COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间 审计字段，全表统一',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间 变更时自动刷新',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人 关联 t_ct_staff.id（跨模块）',
  `is_del` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除 0 正常 1 已删',
  PRIMARY KEY (`staff_id`),
  UNIQUE KEY `uk_staff_code` (`staff_code`),
  UNIQUE KEY `uk_login_name` (`login_name`),
  KEY `idx_dept_id` (`dept_id`),
  KEY `idx_staff_supervisor` (`supervisor_id`),
  KEY `idx_created_by` (`created_by`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='人员表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `t_ct_staff_dept` (
  `staff_dept_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `staff_id` bigint(20) NOT NULL COMMENT '人员ID',
  `dept_id` bigint(20) NOT NULL COMMENT '部门ID',
  `is_primary` tinyint(4) NOT NULL DEFAULT '0' COMMENT '是否主部门 1 主部门；一人只能有一条为 1',
  `join_date` date DEFAULT NULL COMMENT '加入日期 用于工龄与部门成本分摊',
  `status` tinyint(4) NOT NULL DEFAULT '1' COMMENT '关系状态 1 有效 0 已解除',
  `remark` varchar(100) DEFAULT NULL COMMENT '备注 借调、代管说明',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间 审计字段，全表统一',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间 变更时自动刷新',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人 关联 t_ct_staff.id（跨模块）',
  `is_del` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除 0 正常 1 已删',
  PRIMARY KEY (`staff_dept_id`),
  UNIQUE KEY `uk_staff_dept` (`staff_id`,`dept_id`),
  KEY `idx_dept_id` (`dept_id`),
  KEY `idx_created_by` (`created_by`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='人员-部门关系表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `t_ct_staff_role` (
  `staff_role_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `staff_id` bigint(20) NOT NULL COMMENT '人员ID',
  `role_id` bigint(20) NOT NULL COMMENT '角色ID',
  `grant_type` tinyint(4) NOT NULL DEFAULT '1' COMMENT '授予方式 1 手工授予 2 随部门继承',
  `status` tinyint(4) NOT NULL DEFAULT '1' COMMENT '关系状态 1 有效 0 已解除',
  `remark` varchar(100) DEFAULT NULL COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间 审计字段，全表统一',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间 变更时自动刷新',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人 关联 t_ct_staff.id（跨模块）',
  `is_del` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除 0 正常 1 已删',
  PRIMARY KEY (`staff_role_id`),
  UNIQUE KEY `uk_staff_role` (`staff_id`,`role_id`),
  KEY `idx_role_id` (`role_id`),
  KEY `idx_created_by` (`created_by`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='人员-角色关系表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `t_dv_device` (
  `device_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `dept_id` bigint(20) DEFAULT NULL COMMENT '归属部门 关联 t_ct_dept；单据默认取创建部门，可改；所有列表与报表按此维度筛选',
  `device_no` varchar(30) NOT NULL COMMENT '设备编号 如 DV-CJ-001，按分厂+组编号，便于贴标签',
  `device_name` varchar(60) NOT NULL COMMENT '设备名称 平缝机 / 包缝机 / 裁床 / 整烫台',
  `device_type` tinyint(4) NOT NULL DEFAULT '1' COMMENT '设备类型 1 缝纫机 2 裁剪设备 3 整烫设备 4 锁钉/包缝 5 特种机 6 检测设备 7 其他 8 消防设备',
  `brand` varchar(40) DEFAULT NULL COMMENT '品牌 杰克 / 中捷 / 兄弟',
  `model` varchar(60) DEFAULT NULL COMMENT '型号',
  `serial_no` varchar(60) DEFAULT NULL COMMENT '出厂编号 报修与保修核对用',
  `factory_id` bigint(20) DEFAULT NULL COMMENT '归属分厂 关联 t_ct_dept 的一级部门；借调不改这里，只改借入方',
  `location` varchar(80) DEFAULT NULL COMMENT '存放位置 车间/工位，如 二车间3排12号',
  `keeper_id` bigint(20) DEFAULT NULL COMMENT '保管人 关联 t_ct_staff，组内负责这台机的人',
  `purchase_date` date DEFAULT NULL COMMENT '购入日期',
  `price` decimal(14,2) NOT NULL DEFAULT '0.00' COMMENT '设备原值 0 表示租入或未建账',
  `status` tinyint(4) NOT NULL DEFAULT '1' COMMENT '设备状态 1 在用 2 闲置 3 维修 4 借出 5 报废',
  `borrow_factory_id` bigint(20) DEFAULT NULL COMMENT '借入分厂 status=4 时填，借到哪个分厂',
  `borrow_dept_id` bigint(20) DEFAULT NULL COMMENT '借入组 借到哪个组，归还后置空',
  `borrow_date` date DEFAULT NULL COMMENT '借调日期 设备离场的日子',
  `transport_by` varchar(30) DEFAULT NULL COMMENT '调度运输人 谁把设备运过去的（人名字，可含电话）',
  `expect_return_date` date DEFAULT NULL COMMENT '预计归还 超期未还按此列表跟催',
  `return_date` date DEFAULT NULL COMMENT '实际归还 归还时回填，同时清空借入方并置回在用',
  `remark` varchar(200) DEFAULT NULL COMMENT '备注 借调原因、维修记录摘要',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间 审计字段，全表统一',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间 变更时自动刷新',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人 关联 t_ct_staff.id（跨模块）',
  `is_del` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除 0 正常 1 已删',
  PRIMARY KEY (`device_id`),
  UNIQUE KEY `uk_device_no` (`device_no`),
  KEY `idx_dept_id` (`dept_id`),
  KEY `idx_factory_id` (`factory_id`),
  KEY `idx_keeper_id` (`keeper_id`),
  KEY `idx_borrow_factory_id` (`borrow_factory_id`),
  KEY `idx_borrow_dept_id` (`borrow_dept_id`),
  KEY `idx_created_by` (`created_by`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='设备台账表（含借调）';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `t_dv_device_log` (
  `device_log_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `dept_id` bigint(20) DEFAULT NULL COMMENT '归属部门',
  `device_id` bigint(20) NOT NULL COMMENT '设备ID',
  `log_no` varchar(30) NOT NULL COMMENT '记录单号',
  `log_type` tinyint(4) NOT NULL COMMENT '类型 1点检 2保养 3维修 4借调 5报废',
  `log_date` date NOT NULL COMMENT '记录日期',
  `handler_id` bigint(20) DEFAULT NULL COMMENT '处理人',
  `fault_desc` varchar(500) DEFAULT NULL COMMENT '故障描述',
  `log_content` varchar(1000) DEFAULT NULL COMMENT '处理内容',
  `cost_amount` decimal(14,2) NOT NULL DEFAULT '0.00' COMMENT '维修/保养费用',
  `next_date` date DEFAULT NULL COMMENT '下次保养日期',
  `status` tinyint(4) NOT NULL DEFAULT '1' COMMENT '状态 1完成 2处理中 3作废',
  `attach_count` int(11) NOT NULL DEFAULT '0' COMMENT '附件数',
  `remark` varchar(200) DEFAULT NULL COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `is_del` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`device_log_id`),
  UNIQUE KEY `uk_device_log_no` (`log_no`),
  KEY `idx_device_log_device` (`device_id`,`log_date`),
  KEY `idx_device_log_type` (`log_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='设备保养维修记录表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `t_fin_flow` (
  `fin_flow_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `dept_id` bigint(20) DEFAULT NULL COMMENT '归属部门 关联 t_ct_dept；单据默认取创建部门，可改；所有列表与报表按此维度筛选',
  `flow_no` varchar(30) NOT NULL COMMENT '流水单号 如 FF20261119001；应收应付与收付款各自独立单号',
  `business_key` varchar(100) DEFAULT NULL COMMENT '业务幂等键，防止同一业务重复入账',
  `flow_type` tinyint(4) NOT NULL DEFAULT '1' COMMENT '流水类型 1 应收 2 应付 3 收款 4 付款 5 费用支出 6 其他收入；1/3/6 为进，2/4/5 为出。生成时点：应收=发货签收或销售出库时、应付=采购入库验收时/委外回货时/工资单审批通过时，系统生成的直接 status=2 已审',
  `flow_category` tinyint(4) NOT NULL DEFAULT '0' COMMENT '往来类别 应收:1货款 2加工费 3其他收入；应付:1面料 2辅料 3委外加工 4工资 5费用 6其他',
  `partner_type` tinyint(4) NOT NULL DEFAULT '1' COMMENT '往来对象类型 1 客户单位 2 供应商 3 员工 4 其他',
  `partner_id` bigint(20) NOT NULL COMMENT '往来对象ID 按 partner_type 指向 t_sys_unit / t_sys_supplier / t_ct_staff',
  `partner_name` varchar(80) DEFAULT NULL COMMENT '往来对象名称 快照，便于对账与打印',
  `source_type` tinyint(4) NOT NULL DEFAULT '1' COMMENT '来源单据类型 1 销售订单 2 采购单 3 其他订单 4 委外单 5 工资单 6 手工新增 7 受托加工单 8 报账单',
  `source_id` bigint(20) DEFAULT NULL COMMENT '来源单据ID 按 source_type 指向对应主键',
  `source_no` varchar(30) DEFAULT NULL COMMENT '来源单号 冗余单号，列表直接显示不联查',
  `biz_date` date NOT NULL COMMENT '业务发生日 应收应付取单据日期，收付款取实际收付日',
  `due_date` date DEFAULT NULL COMMENT '到期日 应收应付必填，用于逾期提醒与账龄',
  `amount` decimal(14,2) NOT NULL DEFAULT '0.00' COMMENT '发生金额 应收应付为未税应收应付额，收付款为实收实付额',
  `tax_rate` decimal(5,4) NOT NULL DEFAULT '0.0000' COMMENT '税率 0.13=13%，按未税金额计算税额',
  `tax_amount` decimal(14,2) NOT NULL DEFAULT '0.00' COMMENT '税额，不含税金额=amount，价税合计=amount+tax_amount',
  `settled_amount` decimal(14,2) NOT NULL DEFAULT '0.00' COMMENT '已核销金额 由收付款行累计回写，禁手填',
  `settle_status` tinyint(4) NOT NULL DEFAULT '0' COMMENT '结清状态 0 未结 1 部分结清 2 已结清 3 逾期；应收应付专用',
  `source_flow_id` bigint(20) DEFAULT NULL COMMENT '核销对象ID 收付款行指向被核销的应收/应付行；一笔收付款可拆多行分别核销',
  `fin_settle_id` bigint(20) DEFAULT NULL COMMENT '结算单ID 归属哪张结算单；结算后收付款核销到结算单层面',
  `fin_plan_id` bigint(20) DEFAULT NULL COMMENT '收付款计划ID 对应收付款计划的哪个节点，收到/付完回写该节点的 paid_amount',
  `account_id` bigint(20) DEFAULT NULL COMMENT '收付账户 关联 t_sys_bank（owner_type=3 本厂主体或4员工），现金/微信可建现金账户',
  `pay_method` tinyint(4) NOT NULL DEFAULT '1' COMMENT '收付方式 1 银行转账 2 现金 3 微信/支付宝 4 承兑 5 其他',
  `invoice_no` varchar(40) DEFAULT NULL COMMENT '发票号 冗余票号，正式发票信息在 t_fin_invoice',
  `operator_id` bigint(20) DEFAULT NULL COMMENT '经办人 关联 t_ct_staff，谁去收的钱/付的钱',
  `salesman_id` bigint(20) DEFAULT NULL COMMENT '业务员/采购员 关联 t_ct_staff',
  `salesman_name` varchar(40) DEFAULT NULL COMMENT '业务员/采购员姓名快照',
  `status` tinyint(4) NOT NULL DEFAULT '1' COMMENT '审核状态 1 待审 2 已审 3 作废；已审才参与账龄与合计',
  `remark` varchar(200) DEFAULT NULL COMMENT '备注 定金、差额、折扣说明',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间 审计字段，全表统一',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间 变更时自动刷新',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人 关联 t_ct_staff.id（跨模块）',
  `is_del` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除 0 正常 1 已删',
  PRIMARY KEY (`fin_flow_id`),
  UNIQUE KEY `uk_flow_no` (`flow_no`),
  UNIQUE KEY `uk_business_key` (`business_key`),
  KEY `idx_dept_id` (`dept_id`),
  KEY `idx_created_by` (`created_by`),
  KEY `idx_partner` (`partner_type`,`partner_id`),
  KEY `idx_source` (`source_type`,`source_id`),
  KEY `idx_settle_flow` (`fin_settle_id`,`flow_type`),
  KEY `idx_kill` (`source_flow_id`),
  KEY `idx_fin_flow_ledger` (`flow_type`,`status`,`biz_date`),
  KEY `idx_fin_flow_due` (`flow_type`,`status`,`settle_status`,`due_date`),
  KEY `idx_fin_flow_category` (`flow_type`,`flow_category`,`status`),
  KEY `idx_fin_flow_salesman` (`salesman_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='财务流水表（应收/应付/收付款）';

CREATE TABLE `t_fin_reimburse` (
  `reimburse_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '报账单主键',
  `dept_id` bigint(20) DEFAULT NULL COMMENT '归属部门',
  `reimburse_no` varchar(30) NOT NULL COMMENT '报账单号',
  `reimburse_type` tinyint(4) NOT NULL DEFAULT '1' COMMENT '报销类型，取 DICT:REIMBURSE_TYPE',
  `amount` decimal(14,2) NOT NULL DEFAULT '0.00' COMMENT '报销金额',
  `fill_date` date NOT NULL COMMENT '填写日期',
  `item` varchar(200) NOT NULL COMMENT '报销事项',
  `reason` varchar(1000) NOT NULL COMMENT '报销事由',
  `applicant_id` bigint(20) NOT NULL COMMENT '报账人，关联 t_ct_staff',
  `applicant_name` varchar(40) NOT NULL COMMENT '报账人姓名快照',
  `supervisor_id` bigint(20) NOT NULL COMMENT '上级审核人',
  `supervisor_name` varchar(40) NOT NULL COMMENT '上级审核人姓名快照',
  `status` tinyint(4) NOT NULL DEFAULT '10' COMMENT '10初始 20待上级审核 25已驳回 30待财务审核 40审核通过 50已报销',
  `reject_stage` tinyint(4) DEFAULT NULL COMMENT '驳回阶段 1上级 2财务',
  `reject_reason` varchar(500) DEFAULT NULL COMMENT '驳回原因',
  `reject_by` bigint(20) DEFAULT NULL COMMENT '驳回人',
  `reject_time` datetime DEFAULT NULL COMMENT '驳回时间',
  `submit_time` datetime DEFAULT NULL COMMENT '递交时间',
  `supervisor_audit_time` datetime DEFAULT NULL COMMENT '上级审核时间',
  `finance_reviewer_id` bigint(20) DEFAULT NULL COMMENT '财务审核人',
  `finance_reviewer_name` varchar(40) DEFAULT NULL COMMENT '财务审核人姓名快照',
  `finance_audit_time` datetime DEFAULT NULL COMMENT '财务审核时间',
  `reimbursed_by` bigint(20) DEFAULT NULL COMMENT '报销确认人',
  `reimbursed_at` datetime DEFAULT NULL COMMENT '报销确认时间',
  `pay_method` tinyint(4) DEFAULT '5' COMMENT '付款方式',
  `account_id` bigint(20) DEFAULT NULL COMMENT '付款账户',
  `payment_flow_id` bigint(20) DEFAULT NULL COMMENT '生成的付款流水ID',
  `attach_count` int(11) NOT NULL DEFAULT '0' COMMENT '附件数量',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `created_by` bigint(20) DEFAULT NULL,
  `is_del` tinyint(4) NOT NULL DEFAULT '0',
  PRIMARY KEY (`reimburse_id`),
  UNIQUE KEY `uk_reimburse_no` (`reimburse_no`),
  KEY `idx_reimburse_applicant` (`applicant_id`),
  KEY `idx_reimburse_supervisor` (`supervisor_id`),
  KEY `idx_reimburse_status` (`status`),
  KEY `idx_reimburse_finance` (`finance_reviewer_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='报账单表';

CREATE TABLE `t_fin_reimburse_relation` (
  `relation_id` bigint(20) NOT NULL AUTO_INCREMENT,
  `reimburse_id` bigint(20) NOT NULL,
  `related_type` tinyint(4) NOT NULL COMMENT '1订单 2采购单 3其他订单',
  `related_id` bigint(20) NOT NULL,
  `related_no` varchar(40) DEFAULT NULL,
  `related_name` varchar(100) DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `created_by` bigint(20) DEFAULT NULL,
  `is_del` tinyint(4) NOT NULL DEFAULT '0',
  PRIMARY KEY (`relation_id`),
  KEY `idx_reimburse_relation` (`reimburse_id`),
  KEY `idx_reimburse_related` (`related_type`,`related_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='报账关联单据表';

CREATE TABLE `t_fin_reimburse_log` (
  `log_id` bigint(20) NOT NULL AUTO_INCREMENT,
  `reimburse_id` bigint(20) NOT NULL,
  `action_code` varchar(30) NOT NULL,
  `from_status` tinyint(4) DEFAULT NULL,
  `to_status` tinyint(4) DEFAULT NULL,
  `operator_id` bigint(20) DEFAULT NULL,
  `operator_name` varchar(40) DEFAULT NULL,
  `operator_role` varchar(20) DEFAULT NULL,
  `opinion` varchar(500) DEFAULT NULL,
  `acted_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`log_id`),
  KEY `idx_reimburse_log` (`reimburse_id`,`acted_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='报账审批历史表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `t_fin_invoice` (
  `fin_invoice_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `dept_id` bigint(20) DEFAULT NULL COMMENT '归属部门 关联 t_ct_dept；单据默认取创建部门，可改；所有列表与报表按此维度筛选',
  `invoice_no` varchar(40) NOT NULL COMMENT '发票号码 八位/二十位号码，存文本防丢前导零',
  `invoice_type` tinyint(4) NOT NULL DEFAULT '1' COMMENT '进销项 1 销项（开给客户）2 进项（供应商开来）',
  `invoice_kind` tinyint(4) NOT NULL DEFAULT '1' COMMENT '发票种类 1 增值税专用发票 2 普通发票 3 电子发票 4 收据',
  `invoice_title` varchar(80) NOT NULL COMMENT '发票抬头 开票单位名称',
  `tax_no` varchar(30) DEFAULT NULL COMMENT '纳税人识别号',
  `partner_type` tinyint(4) NOT NULL DEFAULT '1' COMMENT '往来对象类型 1 客户单位 2 供应商 3 员工 4 其他',
  `partner_id` bigint(20) DEFAULT NULL COMMENT '往来对象ID',
  `partner_name` varchar(80) DEFAULT NULL COMMENT '往来对象名称 快照',
  `order_id` bigint(20) DEFAULT NULL COMMENT '关联销售订单',
  `order_no` varchar(30) DEFAULT NULL COMMENT '订单号快照',
  `po_id` bigint(20) DEFAULT NULL COMMENT '关联采购订单',
  `po_no` varchar(30) DEFAULT NULL COMMENT '采购单号快照',
  `fin_settle_id` bigint(20) DEFAULT NULL COMMENT '结算单ID 按结算单开票时填',
  `fin_flow_id` bigint(20) DEFAULT NULL COMMENT '财务流水ID 单笔开票时直接挂流水',
  `amount` decimal(14,2) NOT NULL DEFAULT '0.00' COMMENT '不含税金额',
  `tax_rate` decimal(5,4) NOT NULL DEFAULT '0.0000' COMMENT '税率 0.13 = 13%',
  `tax_amount` decimal(14,2) NOT NULL DEFAULT '0.00' COMMENT '税额 公式：不含税 × 税率',
  `total_amount` decimal(14,2) NOT NULL DEFAULT '0.00' COMMENT '价税合计',
  `invoice_date` date NOT NULL COMMENT '开票日期',
  `status` tinyint(4) NOT NULL DEFAULT '1' COMMENT '状态 1 待开票 2 已开票 3 已红冲 4 作废',
  `remark` varchar(200) DEFAULT NULL COMMENT '备注 红冲原因、票号换开说明',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间 审计字段，全表统一',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间 变更时自动刷新',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人 关联 t_ct_staff.id（跨模块）',
  `is_del` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除 0 正常 1 已删',
  PRIMARY KEY (`fin_invoice_id`),
  UNIQUE KEY `uk_invoice_no` (`invoice_no`),
  KEY `idx_dept_id` (`dept_id`),
  KEY `idx_created_by` (`created_by`),
  KEY `idx_settle` (`fin_settle_id`),
  KEY `idx_flow` (`fin_flow_id`),
  KEY `idx_partner` (`partner_type`,`partner_id`),
  KEY `idx_invoice_order` (`order_id`),
  KEY `idx_invoice_po` (`po_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='发票表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `t_fin_plan` (
  `fin_plan_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `dept_id` bigint(20) DEFAULT NULL COMMENT '归属部门 关联 t_ct_dept；单据默认取创建部门，可改；所有列表与报表按此维度筛选',
  `plan_no` varchar(30) NOT NULL COMMENT '计划单号 如 PP20261119001',
  `direction` tinyint(4) NOT NULL DEFAULT '1' COMMENT '方向 1 收（对客户）2 付（对供应商/其他）',
  `source_type` tinyint(4) NOT NULL DEFAULT '1' COMMENT '来源单据类型 1 销售订单 2 采购单 3 其他订单 4 委外单 5 手工 6 受托加工单；受托加工是收加工费，必须能挂进来',
  `source_id` bigint(20) NOT NULL COMMENT '来源单据ID 按 source_type 指向对应主键',
  `source_no` varchar(30) DEFAULT NULL COMMENT '来源单号 冗余回显，列表不联查',
  `partner_type` tinyint(4) NOT NULL DEFAULT '1' COMMENT '往来对象类型 1 客户单位 2 供应商 3 员工 4 其他',
  `partner_id` bigint(20) DEFAULT NULL COMMENT '往来对象ID 按 partner_type 指向对应主键',
  `partner_code` varchar(30) DEFAULT NULL COMMENT '客户/往来单位编码快照',
  `partner_name` varchar(80) DEFAULT NULL COMMENT '往来对象名称 快照',
  `partner_phone` varchar(30) DEFAULT NULL COMMENT '客户/往来单位联系方式快照',
  `seq_no` int(11) NOT NULL DEFAULT '1' COMMENT '节点序号 同一单据内顺序，与来源单据组合唯一',
  `node_type` tinyint(4) NOT NULL DEFAULT '1' COMMENT '节点类型 1 定金/预付 2 进度款/到货款 3 尾款 4 补款 5 质保金 6 检查/服务费',
  `ratio` decimal(5,2) DEFAULT NULL COMMENT '占比 如 30.00；尾款可空按差额算',
  `plan_date` date NOT NULL COMMENT '预计日期 收：预计收款日；付：预计付款日',
  `plan_amount` decimal(14,2) NOT NULL DEFAULT '0.00' COMMENT '计划金额 含税口径',
  `paid_amount` decimal(14,2) NOT NULL DEFAULT '0.00' COMMENT '已收/已付金额 由财务流水收付款行累计回写，禁手填',
  `paid_date` date DEFAULT NULL COMMENT '实际收付日 末次收付日',
  `status` tinyint(4) NOT NULL DEFAULT '0' COMMENT '状态 0 未收付 1 部分 2 已结清 3 逾期',
  `remark` varchar(200) DEFAULT NULL COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间 审计字段，全表统一',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间 变更时自动刷新',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人 关联 t_ct_staff.id（跨模块）',
  `is_del` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除 0 正常 1 已删',
  PRIMARY KEY (`fin_plan_id`),
  UNIQUE KEY `uk_plan_no` (`plan_no`),
  UNIQUE KEY `uk_src_seq` (`source_type`,`source_id`,`seq_no`),
  KEY `idx_dept_id` (`dept_id`),
  KEY `idx_created_by` (`created_by`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='收付款计划表（收付合一）';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `t_fin_plan_flow_relation` (
  `relation_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `fin_plan_id` bigint(20) NOT NULL COMMENT '收付款计划ID',
  `fin_flow_id` bigint(20) NOT NULL COMMENT '应收/应付流水ID',
  `allocated_amount` decimal(14,2) NOT NULL DEFAULT '0.00' COMMENT '本计划分配到该应收/应付的核销金额',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `created_by` bigint(20) DEFAULT NULL,
  `is_del` tinyint(4) NOT NULL DEFAULT '0',
  PRIMARY KEY (`relation_id`),
  UNIQUE KEY `uk_plan_flow` (`fin_plan_id`,`fin_flow_id`),
  KEY `idx_plan_flow_plan` (`fin_plan_id`),
  KEY `idx_plan_flow_flow` (`fin_flow_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='收付款计划与应收应付多对多关系';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `t_fin_settle` (
  `fin_settle_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `dept_id` bigint(20) DEFAULT NULL COMMENT '归属部门 关联 t_ct_dept；单据默认取创建部门，可改；所有列表与报表按此维度筛选',
  `settle_no` varchar(30) NOT NULL COMMENT '结算单号 如 ST20261119001',
  `settle_type` tinyint(4) NOT NULL DEFAULT '1' COMMENT '结算类型 1 客户结算（应收）2 供应商结算（应付）3 委外结算 4 员工工资结算',
  `partner_type` tinyint(4) NOT NULL DEFAULT '1' COMMENT '往来对象类型 1 客户单位 2 供应商 3 员工 4 其他',
  `partner_id` bigint(20) DEFAULT NULL COMMENT '往来对象ID',
  `partner_name` varchar(80) DEFAULT NULL COMMENT '往来对象名称 快照，打印对账单用',
  `period_start` date DEFAULT NULL COMMENT '结算起日 按月结算填月初；单笔结算可空',
  `period_end` date DEFAULT NULL COMMENT '结算止日',
  `flow_cnt` int(11) NOT NULL DEFAULT '0' COMMENT '汇总笔数 本单纳入的应收/应付行数，只读',
  `amount_total` decimal(14,2) NOT NULL DEFAULT '0.00' COMMENT '应收/应付合计 纳入各笔金额合计，只读',
  `discount_amount` decimal(14,2) NOT NULL DEFAULT '0.00' COMMENT '折让金额 尾数抹零、质量扣减，须备注原因',
  `settle_amount` decimal(14,2) NOT NULL DEFAULT '0.00' COMMENT '结算金额 公式：合计 - 折让，双方确认的应付/应收额',
  `paid_amount` decimal(14,2) NOT NULL DEFAULT '0.00' COMMENT '已收/已付金额 结算后收付款累计回写',
  `settle_date` date NOT NULL COMMENT '结算日期 对账确认日，账龄从这里重新起算',
  `status` tinyint(4) NOT NULL DEFAULT '1' COMMENT '状态 1 待确认 2 已确认 3 部分收付 4 已结清 5 作废',
  `confirm_by` bigint(20) DEFAULT NULL COMMENT '确认人 关联 t_ct_staff，财务或业务负责人',
  `confirm_time` datetime DEFAULT NULL COMMENT '确认时间',
  `remark` varchar(200) DEFAULT NULL COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间 审计字段，全表统一',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间 变更时自动刷新',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人 关联 t_ct_staff.id（跨模块）',
  `is_del` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除 0 正常 1 已删',
  PRIMARY KEY (`fin_settle_id`),
  UNIQUE KEY `uk_settle_no` (`settle_no`),
  KEY `idx_dept_id` (`dept_id`),
  KEY `idx_created_by` (`created_by`),
  KEY `idx_partner_period` (`partner_type`,`partner_id`,`period_end`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='结算单表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `t_ms_order` (
  `ms_order_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `misc_no` varchar(30) NOT NULL COMMENT '其他单号 如 MS20261101001',
  `title` varchar(80) NOT NULL COMMENT '事由 买裁床 / 消防年检 / 车间装修',
  `order_type` tinyint(4) NOT NULL DEFAULT '1' COMMENT '单据类型 1 设备采购 2 固定资产 3 装修工程 4 消防检查 5 年检认证 6 其他费用',
  `ref_type` tinyint(4) NOT NULL DEFAULT '0' COMMENT '关联类型 0 不关联 1 销售订单 2 采购单',
  `ref_no` varchar(30) DEFAULT NULL COMMENT '关联单号 ref_type 决定指向哪张单；0 时留空',
  `unit_id` bigint(20) DEFAULT NULL COMMENT '往来单位 外包/服务方，与供应商二选一',
  `supplier_id` bigint(20) DEFAULT NULL COMMENT '供应商 设备或服务供应商',
  `applicant_id` bigint(20) DEFAULT NULL COMMENT '申请人 关联 t_ct_staff',
  `dept_id` bigint(20) DEFAULT NULL COMMENT '申请部门 关联 t_ct_dept，成本归口',
  `apply_date` date NOT NULL COMMENT '申请日期',
  `contract_no` varchar(40) DEFAULT NULL COMMENT '合同/发票号',
  `amount` decimal(14,2) NOT NULL DEFAULT '0.00' COMMENT '金额 不含税',
  `tax_rate` decimal(5,4) NOT NULL DEFAULT '0.1300' COMMENT '税率 不可抵扣时填 0',
  `amount_tax` decimal(14,2) NOT NULL DEFAULT '0.00' COMMENT '价税合计',
  `pay_date_plan` date DEFAULT NULL COMMENT '预计付款日期 尾款或检查费的付款日',
  `expect_date` date DEFAULT NULL COMMENT '预计完成日 设备到货/工程完工/检查日',
  `finish_date` date DEFAULT NULL COMMENT '实际完成日',
  `next_due_date` date DEFAULT NULL COMMENT '下次到期日 消防检查、年检类必填，到期提醒',
  `cert_no` varchar(40) DEFAULT NULL COMMENT '证书/验收单号 检查报告或验收单编号',
  `status` tinyint(4) NOT NULL DEFAULT '1' COMMENT '单据状态 1 草稿 2 审批中 3 执行中 4 已完成 5 取消',
  `attach_count` int(11) NOT NULL DEFAULT '0' COMMENT '附件数 发票/合同/检查报告张数，正文在 t_sys_attach',
  `remark` varchar(300) DEFAULT NULL COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间 审计字段，全表统一',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间 变更时自动刷新',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人 关联 t_ct_staff.id（跨模块）',
  `is_del` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除 0 正常 1 已删',
  PRIMARY KEY (`ms_order_id`),
  UNIQUE KEY `uk_misc_no` (`misc_no`),
  KEY `idx_unit_id` (`unit_id`),
  KEY `idx_supplier_id` (`supplier_id`),
  KEY `idx_applicant_id` (`applicant_id`),
  KEY `idx_dept_id` (`dept_id`),
  KEY `idx_created_by` (`created_by`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='其他订单表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `t_ms_order_item` (
  `ms_order_item_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `dept_id` bigint(20) DEFAULT NULL COMMENT '归属部门 继承头表 dept_id，冗余落行，便于按部门直接汇总明细',
  `ms_order_id` bigint(20) NOT NULL COMMENT '其他单ID',
  `seq_no` int(11) NOT NULL DEFAULT '1' COMMENT '行号',
  `item_name` varchar(60) NOT NULL COMMENT '项目名称 电脑平车 20 台 / 消防喷淋改造',
  `spec` varchar(60) DEFAULT NULL COMMENT '规格型号',
  `unit` varchar(10) NOT NULL DEFAULT '项' COMMENT '单位 台/套/项/次',
  `qty` decimal(12,2) NOT NULL DEFAULT '1.00' COMMENT '数量',
  `price` decimal(12,4) NOT NULL DEFAULT '0.0000' COMMENT '单价',
  `amount` decimal(14,2) NOT NULL DEFAULT '0.00' COMMENT '金额',
  `asset_flag` tinyint(4) NOT NULL DEFAULT '0' COMMENT '是否入固资 1 计入固定资产（设备类），0 费用化',
  `use_dept_id` bigint(20) DEFAULT NULL COMMENT '使用部门 固定资产归属部门',
  `remark` varchar(100) DEFAULT NULL COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间 审计字段，全表统一',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间 变更时自动刷新',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人 关联 t_ct_staff.id（跨模块）',
  `is_del` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除 0 正常 1 已删',
  PRIMARY KEY (`ms_order_item_id`),
  KEY `idx_dept_id` (`dept_id`),
  KEY `idx_ms_order_id` (`ms_order_id`),
  KEY `idx_use_dept_id` (`use_dept_id`),
  KEY `idx_created_by` (`created_by`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='其他订单明细表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `t_oc_in_item` (
  `in_item_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `dept_id` bigint(20) DEFAULT NULL COMMENT '归属部门 继承头表 dept_id，冗余落行，便于按部门直接汇总明细',
  `in_order_id` bigint(20) NOT NULL COMMENT '受托单ID',
  `style_id` bigint(20) NOT NULL COMMENT '款式ID',
  `color` varchar(30) DEFAULT NULL COMMENT '颜色',
  `size` varchar(20) DEFAULT NULL COMMENT '尺码',
  `qty` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '数量',
  `price` decimal(12,4) NOT NULL DEFAULT '0.0000' COMMENT '单价',
  `amount` decimal(14,2) NOT NULL DEFAULT '0.00' COMMENT '金额',
  `remark` varchar(100) DEFAULT NULL COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间 审计字段，全表统一',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间 变更时自动刷新',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人 关联 t_ct_staff.id（跨模块）',
  `is_del` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除 0 正常 1 已删',
  PRIMARY KEY (`in_item_id`),
  KEY `idx_dept_id` (`dept_id`),
  KEY `idx_in_order_id` (`in_order_id`),
  KEY `idx_style_id` (`style_id`),
  KEY `idx_created_by` (`created_by`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='受托单明细表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `t_oc_in_order` (
  `in_order_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `dept_id` bigint(20) DEFAULT NULL COMMENT '归属部门 关联 t_ct_dept；单据默认取创建部门，可改；所有列表与报表按此维度筛选',
  `in_no` varchar(30) NOT NULL COMMENT '受托单号 如 OI20261101001',
  `order_id` bigint(20) NOT NULL COMMENT '订单ID 受托业务也走统一订单，便于生产计划复用',
  `unit_id` bigint(20) NOT NULL COMMENT '委托单位 关联 t_sys_unit',
  `style_id` bigint(20) DEFAULT NULL COMMENT '款式ID 单款时填；多款走明细',
  `qty_in` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '受托数量',
  `price` decimal(12,4) NOT NULL DEFAULT '0.0000' COMMENT '加工单价',
  `amount` decimal(14,2) NOT NULL DEFAULT '0.00' COMMENT '加工金额',
  `material_source` tinyint(4) NOT NULL DEFAULT '1' COMMENT '来料方式 1 客供料 2 我方采购',
  `receive_date` date DEFAULT NULL COMMENT '接单日期',
  `deliver_date_plan` date NOT NULL COMMENT '约定交付日',
  `deliver_date_act` date DEFAULT NULL COMMENT '实际交付日',
  `status` tinyint(4) NOT NULL DEFAULT '1' COMMENT '受托状态 1 待接单 2 已接单 3 生产中 4 已交付 5 结算完成 6 取消',
  `settle_no` varchar(30) DEFAULT NULL COMMENT '结算单号 应收结算凭证',
  `remark` varchar(200) DEFAULT NULL COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间 审计字段，全表统一',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间 变更时自动刷新',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人 关联 t_ct_staff.id（跨模块）',
  `is_del` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除 0 正常 1 已删',
  PRIMARY KEY (`in_order_id`),
  UNIQUE KEY `uk_in_no` (`in_no`),
  KEY `idx_dept_id` (`dept_id`),
  KEY `idx_order_id` (`order_id`),
  KEY `idx_unit_id` (`unit_id`),
  KEY `idx_style_id` (`style_id`),
  KEY `idx_created_by` (`created_by`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='受托加工单表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `t_oc_out_item` (
  `out_item_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `dept_id` bigint(20) DEFAULT NULL COMMENT '归属部门 继承头表 dept_id，冗余落行，便于按部门直接汇总明细',
  `out_order_id` bigint(20) NOT NULL COMMENT '委外单ID',
  `style_id` bigint(20) NOT NULL COMMENT '款式ID',
  `color` varchar(30) DEFAULT NULL COMMENT '颜色',
  `size` varchar(20) DEFAULT NULL COMMENT '尺码',
  `qty` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '数量',
  `price` decimal(12,4) NOT NULL DEFAULT '0.0000' COMMENT '单价',
  `amount` decimal(14,2) NOT NULL DEFAULT '0.00' COMMENT '金额',
  `remark` varchar(100) DEFAULT NULL COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间 审计字段，全表统一',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间 变更时自动刷新',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人 关联 t_ct_staff.id（跨模块）',
  `is_del` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除 0 正常 1 已删',
  PRIMARY KEY (`out_item_id`),
  KEY `idx_dept_id` (`dept_id`),
  KEY `idx_out_order_id` (`out_order_id`),
  KEY `idx_style_id` (`style_id`),
  KEY `idx_created_by` (`created_by`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='委外单明细表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `t_oc_out_order` (
  `out_order_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `dept_id` bigint(20) DEFAULT NULL COMMENT '归属部门 关联 t_ct_dept；单据默认取创建部门，可改；所有列表与报表按此维度筛选',
  `out_no` varchar(30) NOT NULL COMMENT '委外单号 如 OS20261101001',
  `order_id` bigint(20) NOT NULL COMMENT '订单ID 委外必须能追回订单',
  `prod_plan_id` bigint(20) DEFAULT NULL COMMENT '计划ID 工序外发时挂计划',
  `supplier_id` bigint(20) NOT NULL COMMENT '外协厂 关联 t_sys_supplier(category=3)',
  `out_type` tinyint(4) NOT NULL DEFAULT '1' COMMENT '委外类型 1 整单外发 2 工序外发',
  `process_stage` tinyint(4) DEFAULT NULL COMMENT '外发工序 工序外发时必填：1 裁剪…5 包装',
  `qty_out` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '外发数量',
  `price` decimal(12,4) NOT NULL DEFAULT '0.0000' COMMENT '加工单价 元/件，快照落单',
  `amount` decimal(14,2) NOT NULL DEFAULT '0.00' COMMENT '加工金额 公式：数量 × 单价',
  `send_date` date DEFAULT NULL COMMENT '发出日期',
  `expect_back_date` date DEFAULT NULL COMMENT '预计回货日 超期影响交期，需预警',
  `back_date` date DEFAULT NULL COMMENT '实际回货日',
  `qty_back` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '已回货数量 分批回货累计',
  `status` tinyint(4) NOT NULL DEFAULT '1' COMMENT '委外状态 1 待发出 2 已发出 3 加工中 4 已回货 5 结算完成 6 取消',
  `settle_no` varchar(30) DEFAULT NULL COMMENT '结算单号 应付结算凭证',
  `remark` varchar(200) DEFAULT NULL COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间 审计字段，全表统一',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间 变更时自动刷新',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人 关联 t_ct_staff.id（跨模块）',
  `is_del` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除 0 正常 1 已删',
  PRIMARY KEY (`out_order_id`),
  UNIQUE KEY `uk_out_no` (`out_no`),
  KEY `idx_dept_id` (`dept_id`),
  KEY `idx_order_id` (`order_id`),
  KEY `idx_prod_plan_id` (`prod_plan_id`),
  KEY `idx_supplier_id` (`supplier_id`),
  KEY `idx_created_by` (`created_by`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='委外加工单表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `t_oc_out_schedule` (
  `out_schedule_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `dept_id` bigint(20) DEFAULT NULL COMMENT '归属部门 继承头表 dept_id，冗余落行，便于按部门直接汇总明细',
  `out_order_id` bigint(20) NOT NULL COMMENT '委外单ID',
  `seq_no` int(11) NOT NULL DEFAULT '1' COMMENT '节点序号',
  `sched_type` tinyint(4) NOT NULL DEFAULT '1' COMMENT '节点类型 1 发料 2 回货 3 补料 4 返修',
  `plan_date` date NOT NULL COMMENT '计划日期',
  `qty` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '计划数量',
  `status` tinyint(4) NOT NULL DEFAULT '0' COMMENT '执行状态 0 未执行 1 已执行 2 逾期',
  `act_date` date DEFAULT NULL COMMENT '实际日期',
  `remark` varchar(100) DEFAULT NULL COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间 审计字段，全表统一',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间 变更时自动刷新',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人 关联 t_ct_staff.id（跨模块）',
  `is_del` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除 0 正常 1 已删',
  PRIMARY KEY (`out_schedule_id`),
  UNIQUE KEY `uk_out_seq` (`out_order_id`,`seq_no`),
  KEY `idx_dept_id` (`dept_id`),
  KEY `idx_created_by` (`created_by`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='委外进度计划表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `t_od_order` (
  `order_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `dept_id` bigint(20) DEFAULT NULL COMMENT '归属部门 关联 t_ct_dept；单据默认取创建部门，可改；所有列表与报表按此维度筛选',
  `order_no` varchar(30) NOT NULL COMMENT '订单号 如 SO20261101001，服务端生成',
  `order_type` tinyint(4) NOT NULL DEFAULT '1' COMMENT '订单类型 1 内销订单 2 加工单 3 返单',
  `unit_id` bigint(20) NOT NULL COMMENT '客户单位 关联 t_sys_unit',
  `salesman_id` bigint(20) DEFAULT NULL COMMENT '业务员 关联 t_ct_staff，算提成',
  `order_date` date NOT NULL COMMENT '订单创建日期 下单当天，报表按此归期',
  `start_date` date DEFAULT NULL COMMENT '订单起始日期 要求开工日，计划排产参考',
  `delivery_date_plan` date NOT NULL COMMENT '预计交付日期 对客户的承诺交期',
  `delivery_date_act` date DEFAULT NULL COMMENT '实际交付日期 尾款与考核用',
  `currency` char(3) NOT NULL DEFAULT 'CNY' COMMENT '币种',
  `qty_total` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '订单总数量 由明细汇总回写',
  `amount_total` decimal(14,2) NOT NULL DEFAULT '0.00' COMMENT '订单金额 不含税，明细汇总回写',
  `tax_rate` decimal(5,4) NOT NULL DEFAULT '0.1300' COMMENT '税率 整单默认税率，明细可覆盖',
  `amount_tax` decimal(14,2) NOT NULL DEFAULT '0.00' COMMENT '价税合计 公式：金额 × (1+税率)',
  `cost_plan` decimal(14,2) NOT NULL DEFAULT '0.00' COMMENT '预计成本 核价得出，用于毛利预警',
  `cost_act` decimal(14,2) DEFAULT '0.00' COMMENT '实际成本 完工结算后回填',
  `deposit_amount` decimal(14,2) NOT NULL DEFAULT '0.00' COMMENT '已收定金 收款单回写，不得超过价税合计',
  `pay_date_plan` date DEFAULT NULL COMMENT '预计首款日期 客户应付第一笔款的日期',
  `is_producible` tinyint(4) NOT NULL DEFAULT '0' COMMENT '是否允许生产 0 未放行 1 已放行；样衣确认后置 1',
  `release_time` datetime DEFAULT NULL COMMENT '放行时间 谁在什么时候放的行，审计用',
  `status` tinyint(4) NOT NULL DEFAULT '1' COMMENT '10 初始，15 待复议，20 已审核，30 样衣生成中，40 样衣已完成，50 待生产，60 生产中，70 生产完成，80 已关闭，85 暂停，90 部分交付，95 已完成，96 延期',
  `review_result` tinyint(1) NOT NULL DEFAULT '0' COMMENT '评审结论 0未评审 1可做 2不可做',
  `review_by` bigint(20) DEFAULT NULL COMMENT '评审人',
  `review_time` datetime DEFAULT NULL COMMENT '评审时间',
  `close_reason_type` tinyint(4) DEFAULT NULL COMMENT '关闭原因类型 1成本 2交期 3客户取消 4其他',
  `close_reason` varchar(200) DEFAULT NULL COMMENT '关闭原因说明',
  `close_by` bigint(20) DEFAULT NULL COMMENT '关闭人',
  `close_time` datetime DEFAULT NULL COMMENT '关闭时间',
  `audit_remark` varchar(200) DEFAULT NULL COMMENT '审核备注',
  `delay_days` int(11) NOT NULL DEFAULT '0' COMMENT '逾期天数 实际-预计，负数提前；置延期状态时刷新',
  `remark` varchar(300) DEFAULT NULL COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间 审计字段，全表统一',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间 变更时自动刷新',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人 关联 t_ct_staff.id（跨模块）',
  `is_del` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除 0 正常 1 已删',
  PRIMARY KEY (`order_id`),
  UNIQUE KEY `uk_order_no` (`order_no`),
  KEY `idx_dept_id` (`dept_id`),
  KEY `idx_unit_id` (`unit_id`),
  KEY `idx_salesman_id` (`salesman_id`),
  KEY `idx_created_by` (`created_by`),
  KEY `idx_od_order_review_result` (`review_result`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单主表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `t_od_order_item` (
  `order_item_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `dept_id` bigint(20) DEFAULT NULL COMMENT '归属部门 继承头表 dept_id，冗余落行，便于按部门直接汇总明细',
  `order_id` bigint(20) NOT NULL COMMENT '订单ID',
  `item_no` varchar(10) NOT NULL DEFAULT '1' COMMENT '行号 同一订单内顺序号',
  `style_id` bigint(20) NOT NULL COMMENT '款式ID 关联 t_sys_style',
  `style_code` varchar(30) NOT NULL COMMENT '款号（快照） 款式改名不影响历史单据',
  `color` varchar(30) DEFAULT NULL COMMENT '颜色 取 t_sys_common(color)',
  `size` varchar(20) DEFAULT NULL COMMENT '尺码 取 t_sys_common(size)',
  `qty` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '数量 件数',
  `unit_price` decimal(12,4) NOT NULL DEFAULT '0.0000' COMMENT '单价 不含税，快照落行',
  `amount` decimal(14,2) NOT NULL DEFAULT '0.00' COMMENT '金额 公式：数量 × 单价',
  `tax_rate` decimal(5,4) NOT NULL DEFAULT '0.1300' COMMENT '税率 空则取订单头',
  `delivery_date_plan` date DEFAULT NULL COMMENT '行交期 分批发货时逐行不同',
  `delivery_date_1` date DEFAULT NULL COMMENT '一交期日期',
  `delivery_qty_1` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '一交期数量',
  `delivery_date_2` date DEFAULT NULL COMMENT '二交期日期',
  `delivery_qty_2` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '二交期数量',
  `delivery_date_3` date DEFAULT NULL COMMENT '三交期日期',
  `delivery_qty_3` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '三交期数量',
  `qty_shipped` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '已发数量 发货单回写',
  `tech_desc` varchar(300) DEFAULT NULL COMMENT '行工艺要求 印绣花、洗水标等补充',
  `remark` varchar(200) DEFAULT NULL COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间 审计字段，全表统一',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间 变更时自动刷新',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人 关联 t_ct_staff.id（跨模块）',
  `is_del` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除 0 正常 1 已删',
  PRIMARY KEY (`order_item_id`),
  UNIQUE KEY `uk_order_item` (`order_id`,`item_no`),
  KEY `idx_dept_id` (`dept_id`),
  KEY `idx_style_id` (`style_id`),
  KEY `idx_created_by` (`created_by`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单明细表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `t_od_order_status_log` (
  `order_status_log_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `dept_id` bigint(20) DEFAULT NULL COMMENT '归属部门',
  `order_id` bigint(20) NOT NULL COMMENT '订单ID',
  `from_status` tinyint(4) DEFAULT NULL COMMENT '原状态',
  `to_status` tinyint(4) NOT NULL COMMENT '新状态',
  `operator_id` bigint(20) DEFAULT NULL COMMENT '操作人',
  `remark` varchar(200) DEFAULT NULL COMMENT '变更说明',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '变更时间',
  PRIMARY KEY (`order_status_log_id`),
  KEY `idx_order_status_order` (`order_id`,`created_at`),
  KEY `idx_order_status_operator` (`operator_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单状态历史表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `t_pl_mat_requisition` (
  `requisition_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '领料单ID',
  `dept_id` bigint(20) DEFAULT NULL COMMENT '归属部门',
  `requisition_no` varchar(40) NOT NULL COMMENT '领料单号(MR+日期+序号)',
  `prod_plan_id` bigint(20) NOT NULL COMMENT '生产计划ID',
  `order_id` bigint(20) NOT NULL COMMENT '订单ID',
  `requisition_type` tinyint(4) NOT NULL DEFAULT '1' COMMENT '领料类型：1主料 2辅料 3补料',
  `status` tinyint(4) NOT NULL DEFAULT '1' COMMENT '状态：1待审 2已审 3已发料 4已作废',
  `applicant_id` bigint(20) DEFAULT NULL COMMENT '申请人',
  `apply_date` varchar(10) DEFAULT NULL COMMENT '申请日期',
  `audit_by` bigint(20) DEFAULT NULL COMMENT '审核人',
  `audit_at` varchar(19) DEFAULT NULL COMMENT '审核时间',
  `issue_by` bigint(20) DEFAULT NULL COMMENT '发料人',
  `issue_at` varchar(19) DEFAULT NULL COMMENT '发料时间',
  `outbound_no` varchar(40) DEFAULT NULL COMMENT '回写出库单号',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `created_by` bigint(20) DEFAULT NULL,
  `is_del` tinyint(4) NOT NULL DEFAULT '0',
  PRIMARY KEY (`requisition_id`),
  UNIQUE KEY `uk_requisition_no` (`requisition_no`),
  KEY `idx_prod_plan` (`prod_plan_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='生产领料单';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `t_pl_mat_requisition_item` (
  `item_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '明细ID',
  `requisition_id` bigint(20) NOT NULL COMMENT '领料单ID',
  `seq_no` int(11) NOT NULL DEFAULT '1' COMMENT '行号',
  `material_id` bigint(20) NOT NULL COMMENT '材料ID',
  `material_code` varchar(40) DEFAULT NULL COMMENT '材料编码快照',
  `material_name` varchar(100) NOT NULL COMMENT '材料名称快照',
  `part` varchar(50) DEFAULT NULL COMMENT '使用部位',
  `color` varchar(50) DEFAULT NULL COMMENT '颜色',
  `size` varchar(50) DEFAULT NULL COMMENT '尺码',
  `unit` varchar(20) DEFAULT NULL COMMENT '单位',
  `unit_consume` decimal(18,4) NOT NULL DEFAULT '0.0000' COMMENT '单耗快照',
  `loss_rate` decimal(10,4) NOT NULL DEFAULT '0.0000' COMMENT '损耗率快照',
  `apply_qty` decimal(18,4) NOT NULL DEFAULT '0.0000' COMMENT '申请数量',
  `issue_qty` decimal(18,4) NOT NULL DEFAULT '0.0000' COMMENT '实发数量',
  `warehouse_id` bigint(20) DEFAULT NULL COMMENT '发料仓库',
  `remark` varchar(200) DEFAULT NULL COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `created_by` bigint(20) DEFAULT NULL,
  `is_del` tinyint(4) NOT NULL DEFAULT '0',
  PRIMARY KEY (`item_id`),
  KEY `idx_requisition` (`requisition_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='生产领料单明细';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `t_pl_material_req` (
  `material_req_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `dept_id` bigint(20) DEFAULT NULL COMMENT '归属部门 关联 t_ct_dept；单据默认取创建部门，可改；所有列表与报表按此维度筛选',
  `req_no` varchar(30) NOT NULL COMMENT '领料单号 同一次申请共用，如 MR20261101001',
  `seq_no` int(11) NOT NULL DEFAULT '1' COMMENT '行号 同单内顺序号，与单号组合唯一',
  `prod_plan_id` bigint(20) NOT NULL COMMENT '计划ID 领料挂计划，不直接挂订单',
  `order_id` bigint(20) DEFAULT NULL COMMENT '订单ID 冗余便于按订单核算',
  `order_item_id` bigint(20) DEFAULT NULL COMMENT '订单明细ID',
  `style_code` varchar(30) DEFAULT NULL COMMENT '款号快照',
  `process_stage` tinyint(4) DEFAULT NULL COMMENT '工序类型',
  `req_type` tinyint(4) NOT NULL DEFAULT '1' COMMENT '领料类型 1 主料 2 辅料 3 补料，同一单号内一致',
  `item_type` tinyint(4) NOT NULL DEFAULT '1' COMMENT '行类型 1主料2辅料3补料',
  `req_date` date NOT NULL COMMENT '申请日期',
  `applicant_id` bigint(20) DEFAULT NULL COMMENT '申请人 关联 t_ct_staff',
  `warehouse_id` bigint(20) DEFAULT NULL COMMENT '发料仓库 仓储模块的仓库主键，暂存 ID',
  `issue_date` date DEFAULT NULL COMMENT '发料日期',
  `status` tinyint(4) NOT NULL DEFAULT '1' COMMENT '领料状态 1 新建 2 待出库 3 已出库 4 已领料 5 作废',
  `stock_out_no` varchar(30) DEFAULT NULL COMMENT '出库单号 仓储模块回写，用于对账与追溯',
  `material_id` bigint(20) NOT NULL COMMENT '材料ID 关联 t_sys_material',
  `part` varchar(20) NOT NULL DEFAULT '整件' COMMENT '使用部位 与 BOM 部位口径一致',
  `color` varchar(50) DEFAULT NULL COMMENT '颜色 与库存按 仓库+材料+颜色 匹配',
  `unit` varchar(10) NOT NULL DEFAULT '米' COMMENT '单位',
  `qty_req` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '申请数量 按单耗 × 件数 + 损耗算',
  `qty_issued` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '实发数量 仓库发料时填，可小于申请',
  `price` decimal(12,4) NOT NULL DEFAULT '0.0000' COMMENT '单价 成本核算用，快照落行',
  `amount` decimal(14,2) NOT NULL DEFAULT '0.00' COMMENT '金额 公式：实发 × 单价',
  `remark` varchar(200) DEFAULT NULL COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间 审计字段，全表统一',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间 变更时自动刷新',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人 关联 t_ct_staff.id（跨模块）',
  `is_del` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除 0 正常 1 已删',
  PRIMARY KEY (`material_req_id`),
  UNIQUE KEY `uk_req_seq` (`req_no`,`seq_no`),
  KEY `idx_dept_id` (`dept_id`),
  KEY `idx_order_id` (`order_id`),
  KEY `idx_applicant_id` (`applicant_id`),
  KEY `idx_material_id` (`material_id`),
  KEY `idx_created_by` (`created_by`),
  KEY `idx_prod_plan_id` (`prod_plan_id`),
  KEY `idx_req_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='生产领料单表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `t_pl_plan_process` (
  `plan_process_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '计划工序主键',
  `prod_plan_id` bigint(20) NOT NULL COMMENT '生产计划ID',
  `order_id` bigint(20) NOT NULL COMMENT '订单ID（冗余，便于按订单过滤）',
  `order_item_id` bigint(20) DEFAULT NULL COMMENT '订单明细ID',
  `process_stage` tinyint(4) NOT NULL COMMENT '所属大工序 1裁剪2缝制3剪线4整烫5包装6质检',
  `seq_no` int(11) NOT NULL DEFAULT '1' COMMENT '工序顺序',
  `process_id` bigint(20) DEFAULT NULL COMMENT '工序字典ID t_sys_process.process_id',
  `style_process_id` bigint(20) DEFAULT NULL COMMENT '款式工序ID t_sys_style_process.id',
  `process_name` varchar(60) NOT NULL COMMENT '工序名称',
  `process_desc` varchar(500) DEFAULT NULL COMMENT '工序说明快照',
  `qty_plan` decimal(10,2) NOT NULL DEFAULT '0.00' COMMENT '计划件数',
  `qty_done` decimal(10,2) NOT NULL DEFAULT '0.00' COMMENT '已完成件数',
  `price` decimal(10,4) NOT NULL DEFAULT '0.0000' COMMENT '计件单价',
  `status` tinyint(4) DEFAULT '1' COMMENT '工序状态 1待开工 2进行中 3已完成 4已驳回',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `is_del` tinyint(4) NOT NULL DEFAULT '0' COMMENT '0正常1删除',
  `reject_reason` varchar(200) DEFAULT NULL COMMENT '驳回原因',
  `reject_at` datetime DEFAULT NULL COMMENT '驳回时间',
  PRIMARY KEY (`plan_process_id`),
  UNIQUE KEY `uk_plan_process_seq` (`prod_plan_id`,`seq_no`),
  KEY `idx_plan_process_plan` (`prod_plan_id`),
  KEY `idx_plan_process_order` (`order_id`,`process_stage`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='生产计划工序表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `t_pl_prod_plan` (
  `prod_plan_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `dept_id` bigint(20) DEFAULT NULL COMMENT '归属部门 关联 t_ct_dept；单据默认取创建部门，可改；所有列表与报表按此维度筛选',
  `prod_plan_no` varchar(30) NOT NULL COMMENT '生产计划单号 如 PP20261101001',
  `order_id` bigint(20) NOT NULL COMMENT '订单ID 一张订单一张大计划，整单投产',
  `prod_qty` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '生产数量 本计划投产件数，默认取订单数量',
  `prod_process` tinyint(4) DEFAULT NULL COMMENT '生产工序：1裁剪 2缝制 3剪线 4整烫 5包装 6质检',
  `start_date` date NOT NULL COMMENT '计划开工日',
  `end_date` date NOT NULL COMMENT '计划完工日 不得晚于订单预计交期',
  `status` tinyint(4) DEFAULT '1' COMMENT '生产计划状态 1 待下达 2 已下达（可生产）3 生产中 4 已完工 5 暂停 6 取消 7 已驳回',
  `planner_id` bigint(20) DEFAULT NULL COMMENT '跟单员/生产主管 下发这张生产计划的人',
  `release_by` bigint(20) DEFAULT NULL COMMENT '下达人 确认物料到位、可生产的审批人',
  `release_time` datetime DEFAULT NULL COMMENT '下达时间 下达后组长端才可见任务',
  `remark` varchar(200) DEFAULT NULL COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间 审计字段，全表统一',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间 变更时自动刷新',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人 关联 t_ct_staff.id（跨模块）',
  `is_del` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除 0 正常 1 已删',
  `reject_stage` tinyint(4) DEFAULT NULL COMMENT '驳回工序：1裁剪 2缝制 3剪线 4整烫 5包装 6质检',
  `reject_reason` varchar(200) DEFAULT NULL COMMENT '驳回原因',
  `reject_by` bigint(20) DEFAULT NULL COMMENT '驳回人 关联 t_ct_staff.id',
  `reject_at` datetime DEFAULT NULL COMMENT '驳回时间',
  PRIMARY KEY (`prod_plan_id`),
  UNIQUE KEY `uk_prod_plan_no` (`prod_plan_no`),
  KEY `idx_dept_id` (`dept_id`),
  KEY `idx_order_id` (`order_id`),
  KEY `idx_planner_id` (`planner_id`),
  KEY `idx_release_by` (`release_by`),
  KEY `idx_created_by` (`created_by`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='生产计划表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `t_pl_task` (
  `task_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `prod_plan_id` bigint(20) NOT NULL COMMENT '生产计划ID',
  `task_no` varchar(30) NOT NULL COMMENT '工序任务号，服务端生成',
  `seq_no` int(11) NOT NULL DEFAULT '1' COMMENT '同一计划同一工序的拆分序号',
  `process_stage` tinyint(4) NOT NULL DEFAULT '1' COMMENT '工序阶段 1 裁剪 2 缝制 3 剪线 4 整烫 5 包装',
  `dept_id` bigint(20) DEFAULT NULL COMMENT '执行组 关联 t_ct_dept，如裁剪组、车缝一组；任务表的部门即执行组',
  `leader_id` bigint(20) DEFAULT NULL COMMENT '组长 关联 t_ct_staff，接任务的组长',
  `status` tinyint(4) DEFAULT '1' COMMENT '任务状态 1待下发 2已下发 3组长已领取 4生产中 5已完成 6暂停 7取消 8已驳回',
  `issued_by` bigint(20) DEFAULT NULL COMMENT '任务下发人',
  `issued_at` datetime DEFAULT NULL COMMENT '任务下发时间',
  `claimed_by` bigint(20) DEFAULT NULL COMMENT '领取任务的组长/操作人',
  `claimed_at` datetime DEFAULT NULL COMMENT '领取时间',
  `actual_start_at` datetime DEFAULT NULL COMMENT '实际开始时间',
  `actual_finish_at` datetime DEFAULT NULL COMMENT '实际完成时间',
  `qty_plan` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '计划数量',
  `qty_done` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '完成数量 报工审批后累计回写',
  `start_date_plan` date DEFAULT NULL COMMENT '计划开始',
  `end_date_plan` date DEFAULT NULL COMMENT '计划结束',
  `qc_need` tinyint(4) NOT NULL DEFAULT '1' COMMENT '是否需质检 1 需检 0 免检；下达时按款带出，裁剪/缝制/包装默认需检，剪线/整烫按款定',
  `qc_status` tinyint(4) NOT NULL DEFAULT '0' COMMENT '质检状态 0 未检 1 待检（报完工自动置）2 已检合格 3 已检不合格 4 返修中；合格才允许流入下道工序',
  `qc_type` tinyint(4) NOT NULL DEFAULT '2' COMMENT '质检类型 1 首件 2 巡检 3 终检 4 出货抽检 5 客户验货；这一行主要按哪种方式检',
  `qc_qty_check` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '累计抽检量 由质检流水累计回写，禁手填',
  `qc_qty_pass` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '累计合格量 流水 qty_pass 累计；整单合格率 = Σ合格 / Σ抽检',
  `qc_qty_reject` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '累计不合格量 流水 qty_reject 累计，超阈值可锁下道工序',
  `qc_inspector_id` bigint(20) DEFAULT NULL COMMENT '责任质检员 关联 t_ct_staff；可按组指派，也可逐次在流水里记录实际检的人',
  `qc_last_date` date DEFAULT NULL COMMENT '最近检验日 最后一次有效检验日期，便于巡检频次监控',
  `remark` varchar(200) DEFAULT NULL COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间 审计字段，全表统一',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间 变更时自动刷新',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人 关联 t_ct_staff.id（跨模块）',
  `is_del` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除 0 正常 1 已删',
  `reject_reason` varchar(200) DEFAULT NULL COMMENT '驳回原因',
  `reject_by` bigint(20) DEFAULT NULL COMMENT '驳回人 关联 t_ct_staff.id',
  `reject_at` datetime DEFAULT NULL COMMENT '驳回时间',
  PRIMARY KEY (`task_id`),
  UNIQUE KEY `uk_task_no` (`task_no`),
  UNIQUE KEY `uk_plan_stage_dept_seq` (`prod_plan_id`,`process_stage`,`dept_id`,`seq_no`),
  KEY `idx_dept_id` (`dept_id`),
  KEY `idx_leader_id` (`leader_id`),
  KEY `idx_qc_inspector_id` (`qc_inspector_id`),
  KEY `idx_created_by` (`created_by`),
  KEY `idx_task_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='生产工序任务表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `t_pl_task_status_log` (
  `task_status_log_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `dept_id` bigint(20) DEFAULT NULL COMMENT '归属部门',
  `task_id` bigint(20) NOT NULL COMMENT '工序任务ID',
  `from_status` tinyint(4) DEFAULT NULL COMMENT '原状态',
  `to_status` tinyint(4) NOT NULL COMMENT '新状态',
  `operator_id` bigint(20) DEFAULT NULL COMMENT '操作人',
  `remark` varchar(200) DEFAULT NULL COMMENT '变更说明',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '变更时间',
  PRIMARY KEY (`task_status_log_id`),
  KEY `idx_task_status_task` (`task_id`,`created_at`),
  KEY `idx_task_status_operator` (`operator_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='生产任务状态历史表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `t_pl_task_sub` (
  `sub_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `task_id` bigint(20) NOT NULL COMMENT '所属工序任务ID 关联 t_pl_task',
  `prod_plan_id` bigint(20) NOT NULL COMMENT '生产计划ID',
  `style_process_id` bigint(20) DEFAULT NULL COMMENT '款式工序ID 关联 t_sys_style_process',
  `sub_seq` int(11) NOT NULL DEFAULT '1' COMMENT '小工序顺序 同任务内递增',
  `sub_name` varchar(60) NOT NULL COMMENT '小工序名称',
  `process_stage` tinyint(4) NOT NULL DEFAULT '1' COMMENT '工序阶段 1裁剪2缝制3剪线4整烫5包装',
  `qty_plan` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '计划件数',
  `qty_done` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '累计完成件数 报工回写',
  `price` decimal(12,4) NOT NULL DEFAULT '0.0000' COMMENT '计件单价 款式工序单价快照',
  `status` tinyint(4) NOT NULL DEFAULT '1' COMMENT '1待生产 2生产中 3已完成',
  `remark` varchar(200) DEFAULT NULL COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `is_del` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除 0正常 1已删',
  PRIMARY KEY (`sub_id`),
  UNIQUE KEY `uk_task_sub_seq` (`task_id`,`sub_seq`),
  KEY `idx_plan` (`prod_plan_id`),
  KEY `idx_task` (`task_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='生产小工序任务表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `t_pr_report` (
  `report_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `dept_id` bigint(20) DEFAULT NULL COMMENT '归属部门 关联 t_ct_dept；单据默认取创建部门，可改；所有列表与报表按此维度筛选',
  `report_no` varchar(30) NOT NULL COMMENT '报工批次号 同一次提交共用一个批次号，如 RG20261119001；财务按批次整批审批',
  `seq_no` int(11) NOT NULL DEFAULT '1' COMMENT '行号 批次内顺序号，与批次号组合唯一',
  `prod_plan_id` bigint(20) NOT NULL COMMENT '生产计划ID',
  `task_id` bigint(20) NOT NULL COMMENT '工序任务ID 计件单元就是这一行任务',
  `sub_id` bigint(20) DEFAULT NULL COMMENT '小工序任务ID 关联 t_pl_task_sub；为空表示按整道工序报工',
  `plan_process_id` bigint(20) DEFAULT NULL COMMENT '计划工序ID',
  `order_id` bigint(20) NOT NULL COMMENT '订单ID 冗余落单，按订单算人工成本',
  `process_stage` tinyint(4) NOT NULL DEFAULT '2' COMMENT '工序 1 裁剪 2 缝制 3 剪线 4 整烫 5 包装',
  `leader_id` bigint(20) DEFAULT NULL COMMENT '提交组长 关联 t_ct_staff，谁报的谁负责',
  `staff_id` bigint(20) NOT NULL COMMENT '工人 关联 t_ct_staff，钱算到他头上',
  `work_date` date NOT NULL COMMENT '报工日期',
  `qty` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '完成件数 该工人本批完成件数',
  `qty_reject` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '不合格件数 由质检回写，不计件',
  `qc_record_id` bigint(20) DEFAULT NULL COMMENT '关联质检单 无质检记录时为空，按全额计件并留痕',
  `price` decimal(12,4) NOT NULL DEFAULT '0.0000' COMMENT '单件工价 取 t_sm_sample_process，快照落行',
  `amount` decimal(14,2) NOT NULL DEFAULT '0.00' COMMENT '计件金额 公式：(完成件数 - 不合格件数) × 工价',
  `status` tinyint(4) NOT NULL DEFAULT '1' COMMENT '状态 1 待审批 2 已审批 3 已结算 4 驳回；同一批次整批置状态',
  `auditor_id` bigint(20) DEFAULT NULL COMMENT '财务审批人 关联 t_ct_staff',
  `audit_time` datetime DEFAULT NULL COMMENT '审批时间 反审要留痕',
  `remark` varchar(200) DEFAULT NULL COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间 审计字段，全表统一',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间 变更时自动刷新',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人 关联 t_ct_staff.id（跨模块）',
  `is_del` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除 0 正常 1 已删',
  PRIMARY KEY (`report_id`),
  UNIQUE KEY `uk_report_seq` (`report_no`,`seq_no`),
  KEY `idx_dept_id` (`dept_id`),
  KEY `idx_prod_plan_id` (`prod_plan_id`),
  KEY `idx_order_id` (`order_id`),
  KEY `idx_leader_id` (`leader_id`),
  KEY `idx_staff_id` (`staff_id`),
  KEY `idx_qc_record_id` (`qc_record_id`),
  KEY `idx_auditor_id` (`auditor_id`),
  KEY `idx_created_by` (`created_by`),
  KEY `idx_task_id` (`task_id`),
  KEY `idx_work_date` (`work_date`),
  KEY `idx_report_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='报工流水表（工资明细）';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `t_pu_order` (
  `po_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `dept_id` bigint(20) DEFAULT NULL COMMENT '归属部门 关联 t_ct_dept；单据默认取创建部门，可改；所有列表与报表按此维度筛选',
  `po_no` varchar(30) NOT NULL COMMENT '采购单号 如 PO20261101001',
  `order_id` bigint(20) DEFAULT NULL COMMENT '关联订单 按订单采购时必填，备货采购可空',
  `prod_plan_id` bigint(20) DEFAULT NULL COMMENT '关联计划 按计划补料时填',
  `source_type` tinyint(4) NOT NULL DEFAULT '1' COMMENT '需求来源 1订单采购 2计划补料 3备货',
  `supplier_id` bigint(20) NOT NULL COMMENT '供应商 关联 t_sys_supplier',
  `po_type` tinyint(4) NOT NULL DEFAULT '1' COMMENT '采购类型 1 面料 2 辅料 3 包装 4 外协',
  `po_date` date NOT NULL COMMENT '采购日期',
  `expect_arrive_date` date DEFAULT NULL COMMENT '预计到货日 晚于投产日即缺料风险',
  `qty_total` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '采购数量 明细汇总',
  `amount` decimal(14,2) NOT NULL DEFAULT '0.00' COMMENT '采购金额 不含税',
  `tax_rate` decimal(5,4) NOT NULL DEFAULT '0.1300' COMMENT '税率',
  `amount_tax` decimal(14,2) NOT NULL DEFAULT '0.00' COMMENT '价税合计',
  `qty_received` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '已到货数量 入库单回写',
  `status` tinyint(4) NOT NULL DEFAULT '1' COMMENT '采购状态 1 待审 2 已审 3 部分到货 4 已到货 5 已入库 6 取消',
  `stock_in_no` varchar(30) DEFAULT NULL COMMENT '汇总入库单号；实际分批到货见 t_pu_receipt',
  `buyer_id` bigint(20) DEFAULT NULL COMMENT '采购员 关联 t_ct_staff',
  `currency` varchar(10) NOT NULL DEFAULT 'CNY' COMMENT '币种',
  `audit_by` bigint(20) DEFAULT NULL COMMENT '审核人',
  `audit_time` datetime DEFAULT NULL COMMENT '审核时间',
  `remark` varchar(200) DEFAULT NULL COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间 审计字段，全表统一',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间 变更时自动刷新',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人 关联 t_ct_staff.id（跨模块）',
  `is_del` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除 0 正常 1 已删',
  PRIMARY KEY (`po_id`),
  UNIQUE KEY `uk_po_no` (`po_no`),
  KEY `idx_dept_id` (`dept_id`),
  KEY `idx_order_id` (`order_id`),
  KEY `idx_prod_plan_id` (`prod_plan_id`),
  KEY `idx_supplier_id` (`supplier_id`),
  KEY `idx_buyer_id` (`buyer_id`),
  KEY `idx_created_by` (`created_by`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='采购单表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `t_pu_order_item` (
  `po_item_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `dept_id` bigint(20) DEFAULT NULL COMMENT '归属部门 继承头表 dept_id，冗余落行，便于按部门直接汇总明细',
  `po_id` bigint(20) NOT NULL COMMENT '采购单ID',
  `material_id` bigint(20) NOT NULL COMMENT '材料ID',
  `material_code` varchar(30) DEFAULT NULL COMMENT '材料编码快照',
  `material_name` varchar(80) DEFAULT NULL COMMENT '材料名称快照',
  `spec` varchar(80) DEFAULT NULL COMMENT '规格快照',
  `color` varchar(30) DEFAULT NULL COMMENT '颜色快照',
  `part` varchar(20) NOT NULL DEFAULT '整件' COMMENT '使用部位 与 BOM 口径一致，便于按款核算',
  `unit` varchar(10) NOT NULL DEFAULT '米' COMMENT '单位',
  `qty` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '采购数量',
  `price` decimal(12,4) NOT NULL DEFAULT '0.0000' COMMENT '单价 快照落行，历史价不变',
  `amount` decimal(14,2) NOT NULL DEFAULT '0.00' COMMENT '金额',
  `tax_rate` decimal(5,4) DEFAULT NULL COMMENT '行税率',
  `qty_received` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '已到货',
  `arrive_date` date DEFAULT NULL COMMENT '本行到货日 分批到货逐行记',
  `batch_no` varchar(30) DEFAULT NULL COMMENT '最近到货批次/缸号',
  `remark` varchar(100) DEFAULT NULL COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间 审计字段，全表统一',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间 变更时自动刷新',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人 关联 t_ct_staff.id（跨模块）',
  `is_del` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除 0 正常 1 已删',
  PRIMARY KEY (`po_item_id`),
  UNIQUE KEY `uk_po_mat_part` (`po_id`,`material_id`,`part`),
  KEY `idx_dept_id` (`dept_id`),
  KEY `idx_material_id` (`material_id`),
  KEY `idx_created_by` (`created_by`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='采购单明细表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `t_pu_receipt` (
  `receipt_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `dept_id` bigint(20) DEFAULT NULL COMMENT '归属部门',
  `receipt_no` varchar(30) NOT NULL COMMENT '到货/入库单号',
  `po_id` bigint(20) NOT NULL COMMENT '采购单ID',
  `supplier_id` bigint(20) NOT NULL COMMENT '供应商ID',
  `warehouse_id` bigint(20) NOT NULL COMMENT '入库仓库ID',
  `receipt_date` date NOT NULL COMMENT '到货日期',
  `auto_confirm_deadline` datetime DEFAULT NULL COMMENT '24小时自动入库截止时间',
  `confirm_mode` tinyint(4) NOT NULL DEFAULT '1' COMMENT '确认方式 1手工 2系统自动',
  `confirmed_by` bigint(20) DEFAULT NULL COMMENT '确认人',
  `confirmed_at` datetime DEFAULT NULL COMMENT '确认时间',
  `auto_confirmed_at` datetime DEFAULT NULL COMMENT '自动确认时间',
  `auto_confirm_status` tinyint(4) NOT NULL DEFAULT '0' COMMENT '自动确认状态 0待确认 1成功 2失败 3无需自动',
  `status` tinyint(4) NOT NULL DEFAULT '1' COMMENT '状态 1待检 2部分合格 3已入库 4作废',
  `inspector_id` bigint(20) DEFAULT NULL COMMENT '验收人',
  `stock_in_no` varchar(30) DEFAULT NULL COMMENT '库存流水单号',
  `remark` varchar(200) DEFAULT NULL COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `is_del` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`receipt_id`),
  UNIQUE KEY `uk_pu_receipt_no` (`receipt_no`),
  KEY `idx_pu_receipt_po` (`po_id`,`receipt_date`),
  KEY `idx_pu_receipt_supplier` (`supplier_id`),
  KEY `idx_pu_receipt_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='采购到货单表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `t_pu_receipt_item` (
  `receipt_item_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `dept_id` bigint(20) DEFAULT NULL COMMENT '归属部门',
  `receipt_id` bigint(20) NOT NULL COMMENT '到货单ID',
  `po_item_id` bigint(20) NOT NULL COMMENT '采购明细ID',
  `material_id` bigint(20) NOT NULL COMMENT '物料ID',
  `qty` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '到货数量',
  `qty_pass` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '合格数量',
  `qty_reject` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '不合格数量',
  `price` decimal(12,4) NOT NULL DEFAULT '0.0000' COMMENT '到货单价',
  `amount` decimal(14,2) NOT NULL DEFAULT '0.00' COMMENT '到货金额',
  `batch_no` varchar(30) DEFAULT NULL COMMENT '面料缸号/批次号',
  `remark` varchar(100) DEFAULT NULL COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `is_del` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`receipt_item_id`),
  UNIQUE KEY `uk_receipt_po_item` (`receipt_id`,`po_item_id`),
  KEY `idx_pu_receipt_item_material` (`material_id`),
  KEY `idx_pu_receipt_item_po_item` (`po_item_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='采购到货明细表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `t_qc_defect` (
  `defect_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `dept_id` bigint(20) DEFAULT NULL COMMENT '归属部门 关联 t_ct_dept；单据默认取创建部门，可改；所有列表与报表按此维度筛选',
  `defect_code` varchar(20) NOT NULL COMMENT '缺陷编码 如 DF001',
  `defect_name` varchar(40) NOT NULL COMMENT '缺陷名称 跳针 / 断线 / 油污 / 色差 / 尺寸超差',
  `defect_level` tinyint(4) NOT NULL DEFAULT '2' COMMENT '默认严重程度 1 轻微 2 严重 3 致命',
  `part_name` varchar(30) DEFAULT NULL COMMENT '常见部位 领口 / 袖口 / 下摆 / 拉链',
  `sort_no` int(11) NOT NULL DEFAULT '0' COMMENT '排序 下拉选择顺序',
  `status` tinyint(4) NOT NULL DEFAULT '1' COMMENT '状态 1 启用 0 停用',
  `remark` varchar(100) DEFAULT NULL COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间 审计字段，全表统一',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间 变更时自动刷新',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人 关联 t_ct_staff.id（跨模块）',
  `is_del` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除 0 正常 1 已删',
  PRIMARY KEY (`defect_id`),
  UNIQUE KEY `uk_defect_code` (`defect_code`),
  KEY `idx_dept_id` (`dept_id`),
  KEY `idx_created_by` (`created_by`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='缺陷字典表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `t_qc_record` (
  `qc_record_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `dept_id` bigint(20) DEFAULT NULL COMMENT '归属部门 关联 t_ct_dept；单据默认取创建部门，可改；所有列表与报表按此维度筛选',
  `qc_no` varchar(30) NOT NULL COMMENT '质检批次号 同一次提交共用一个批次号，如 QC20261119001',
  `seq_no` int(11) NOT NULL DEFAULT '1' COMMENT '行号 批次内顺序号，与批次号组合唯一 UK(qc_no, seq_no)',
  `task_id` bigint(20) NOT NULL COMMENT '被检工序任务ID 质检就挂在这道工序任务上；抽检量/合格量累加回该行 qc 字段',
  `qc_type` tinyint(4) NOT NULL DEFAULT '2' COMMENT '质检类型 1 首件 2 巡检 3 终检 4 出货抽检 5 客户验货',
  `order_id` bigint(20) NOT NULL COMMENT '订单ID 合格率按订单汇总',
  `prod_plan_id` bigint(20) NOT NULL COMMENT '生产计划ID 质检是生产计划的一环，直接挂计划',
  `process_stage` tinyint(4) NOT NULL DEFAULT '5' COMMENT '被检工序 1 裁剪 2 缝制 3 剪线 4 整烫 5 包装/成品；与 task_id 的工序一致，冗余便于按工序统计',
  `style_code` varchar(30) NOT NULL COMMENT '款号（快照）',
  `color` varchar(30) DEFAULT NULL COMMENT '颜色',
  `size` varchar(20) DEFAULT NULL COMMENT '尺码 按码统计缺陷时用',
  `qty_batch` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '受检批量 本道工序当批总数，同一 qc_no 内各行相同',
  `qty_sample` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '抽检数量 首件检为 1；终检可全检',
  `qty_pass` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '合格数量',
  `qty_reject` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '不合格数量 合格 + 不合格 = 抽检数',
  `defect_rate` decimal(5,4) NOT NULL DEFAULT '0.0000' COMMENT '不良率 不合格/抽检，超阈值自动升级',
  `defect_code` varchar(20) DEFAULT NULL COMMENT '缺陷编码 取 t_qc_defect.defect_code；整批合格时留空',
  `defect_name` varchar(40) DEFAULT NULL COMMENT '缺陷名称 跳针 / 断线 / 油污 / 尺寸超差，快照',
  `defect_level` tinyint(4) DEFAULT NULL COMMENT '严重程度 1 轻微 2 严重 3 致命',
  `defect_qty` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '缺陷数量 本行这种缺陷的件数，可多行累加',
  `handle` tinyint(4) NOT NULL DEFAULT '1' COMMENT '处理方式 1 返修 2 让步接收 3 报废',
  `result` tinyint(4) NOT NULL DEFAULT '1' COMMENT '判定结果 1 合格 2 返修 3 报废；同一 qc_no 内取最严',
  `inspector_id` bigint(20) DEFAULT NULL COMMENT '质检员 关联 t_ct_staff，谁检的谁负责',
  `qc_date` date NOT NULL COMMENT '质检日期',
  `recheck_flag` tinyint(4) NOT NULL DEFAULT '0' COMMENT '是否需复检 返修后必须复检时置 1',
  `recheck_result` tinyint(4) NOT NULL DEFAULT '0' COMMENT '复检结果 0 未复检 1 合格 2 不合格',
  `status` tinyint(4) NOT NULL DEFAULT '2' COMMENT '流水状态 1 草稿 2 已提交（累加进工序任务）3 作废',
  `remark` varchar(200) DEFAULT NULL COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间 审计字段，全表统一',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间 变更时自动刷新',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人 关联 t_ct_staff.id（跨模块）',
  `is_del` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除 0 正常 1 已删',
  PRIMARY KEY (`qc_record_id`),
  UNIQUE KEY `uk_qc_seq` (`qc_no`,`seq_no`),
  KEY `idx_dept_id` (`dept_id`),
  KEY `idx_order_id` (`order_id`),
  KEY `idx_prod_plan_id` (`prod_plan_id`),
  KEY `idx_created_by` (`created_by`),
  KEY `idx_task_id` (`task_id`),
  KEY `idx_inspector` (`inspector_id`),
  KEY `idx_defect` (`defect_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='质检流水表（拉平缺陷）';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `t_qc_repair` (
  `qc_repair_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `dept_id` bigint(20) DEFAULT NULL COMMENT '归属部门 关联 t_ct_dept；单据默认取创建部门，可改；所有列表与报表按此维度筛选',
  `repair_no` varchar(30) NOT NULL COMMENT '返修单号 如 RP20261101001',
  `qc_record_id` bigint(20) NOT NULL COMMENT '来源质检单 取该单头信息，不重复存款号颜色',
  `source_seq_no` int(11) DEFAULT NULL COMMENT '来源缺陷行号 对应质检流水哪一行缺陷，便于按缺陷统计返修',
  `order_id` bigint(20) NOT NULL COMMENT '订单ID',
  `prod_plan_id` bigint(20) NOT NULL COMMENT '生产计划ID',
  `style_code` varchar(30) NOT NULL COMMENT '款号（快照）',
  `color` varchar(30) DEFAULT NULL COMMENT '颜色',
  `size` varchar(20) DEFAULT NULL COMMENT '尺码',
  `qty` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '返修数量',
  `reason` varchar(100) NOT NULL COMMENT '返修原因 跳针返修 / 尺寸返修',
  `repair_stage` tinyint(4) NOT NULL DEFAULT '2' COMMENT '返修工序 1 裁剪 2 缝制 3 剪线 4 整烫 5 包装',
  `repair_dept_id` bigint(20) DEFAULT NULL COMMENT '返修部门 返修成本归口到哪个部门',
  `worker_id` bigint(20) DEFAULT NULL COMMENT '返修人 关联 t_ct_staff，返修工资按件算',
  `start_date` date DEFAULT NULL COMMENT '返修开始日',
  `end_date` date DEFAULT NULL COMMENT '返修完成日',
  `recheck_result` tinyint(4) NOT NULL DEFAULT '0' COMMENT '复检结果 0 待复检 1 合格 2 仍不合格',
  `status` tinyint(4) NOT NULL DEFAULT '1' COMMENT '返修状态 1 待返修 2 返修中 3 已完工 4 判报废',
  `remark` varchar(200) DEFAULT NULL COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间 审计字段，全表统一',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间 变更时自动刷新',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人 关联 t_ct_staff.id（跨模块）',
  `is_del` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除 0 正常 1 已删',
  PRIMARY KEY (`qc_repair_id`),
  UNIQUE KEY `uk_repair_no` (`repair_no`),
  KEY `idx_dept_id` (`dept_id`),
  KEY `idx_order_id` (`order_id`),
  KEY `idx_prod_plan_id` (`prod_plan_id`),
  KEY `idx_repair_dept_id` (`repair_dept_id`),
  KEY `idx_created_by` (`created_by`),
  KEY `idx_qc_record` (`qc_record_id`),
  KEY `idx_worker` (`worker_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='返修单表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `t_sf_activity` (
  `activity_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `dept_id` bigint(20) DEFAULT NULL COMMENT '归属部门',
  `activity_no` varchar(30) NOT NULL COMMENT '活动编号',
  `activity_type` tinyint(4) NOT NULL COMMENT '1安全培训 2消防演练 3安全会议',
  `activity_name` varchar(100) NOT NULL COMMENT '活动名称',
  `planned_date` date DEFAULT NULL COMMENT '计划日期',
  `actual_date` date DEFAULT NULL COMMENT '实际日期',
  `organizer_id` bigint(20) DEFAULT NULL COMMENT '组织人',
  `participant_count` int(11) NOT NULL DEFAULT '0' COMMENT '参与人数',
  `result_note` varchar(1000) DEFAULT NULL COMMENT '活动结果',
  `attach_count` int(11) NOT NULL DEFAULT '0' COMMENT '附件数',
  `remark` varchar(200) DEFAULT NULL COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `is_del` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`activity_id`),
  UNIQUE KEY `uk_sf_activity_no` (`activity_no`),
  KEY `idx_sf_activity_type` (`activity_type`),
  KEY `idx_sf_activity_date` (`actual_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='安全培训与消防演练表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `t_sf_hazard` (
  `hazard_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `dept_id` bigint(20) DEFAULT NULL COMMENT '归属部门',
  `inspection_id` bigint(20) DEFAULT NULL COMMENT '关联检查ID',
  `hazard_no` varchar(30) NOT NULL COMMENT '隐患编号',
  `hazard_desc` varchar(1000) NOT NULL COMMENT '隐患描述',
  `risk_level` tinyint(4) NOT NULL DEFAULT '1' COMMENT '风险等级 1低 2中 3高 4重大',
  `responsible_staff_id` bigint(20) DEFAULT NULL COMMENT '整改责任人',
  `due_date` date DEFAULT NULL COMMENT '整改期限',
  `status` tinyint(4) NOT NULL DEFAULT '1' COMMENT '1待整改 2整改中 3待复检 4已关闭 5逾期',
  `rectify_content` varchar(1000) DEFAULT NULL COMMENT '整改内容',
  `recheck_date` date DEFAULT NULL COMMENT '复检日期',
  `rechecker_id` bigint(20) DEFAULT NULL COMMENT '复检人',
  `recheck_result` tinyint(4) DEFAULT NULL COMMENT '复检结果 1通过 2不通过',
  `remark` varchar(200) DEFAULT NULL COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `is_del` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`hazard_id`),
  UNIQUE KEY `uk_sf_hazard_no` (`hazard_no`),
  KEY `idx_sf_hazard_status` (`status`),
  KEY `idx_sf_hazard_due` (`due_date`),
  KEY `idx_sf_hazard_inspection` (`inspection_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='安全隐患整改表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `t_sf_inspection` (
  `inspection_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `dept_id` bigint(20) DEFAULT NULL COMMENT '归属部门',
  `inspection_no` varchar(30) NOT NULL COMMENT '检查单号',
  `inspection_type` tinyint(4) NOT NULL DEFAULT '1' COMMENT '1日常 2专项 3消防 4节假日前',
  `inspection_date` date NOT NULL COMMENT '检查日期',
  `inspector_id` bigint(20) DEFAULT NULL COMMENT '检查人',
  `result` tinyint(4) NOT NULL DEFAULT '1' COMMENT '1正常 2发现隐患',
  `issue_count` int(11) NOT NULL DEFAULT '0' COMMENT '问题数量',
  `attach_count` int(11) NOT NULL DEFAULT '0' COMMENT '附件数',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `is_del` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`inspection_id`),
  UNIQUE KEY `uk_sf_inspection_no` (`inspection_no`),
  KEY `idx_sf_inspection_date` (`inspection_date`),
  KEY `idx_sf_inspection_type` (`inspection_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='安全检查表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `t_sh_delivery` (
  `delivery_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `dept_id` bigint(20) DEFAULT NULL COMMENT '归属部门 关联 t_ct_dept；单据默认取创建部门，可改；所有列表与报表按此维度筛选',
  `delivery_no` varchar(30) NOT NULL COMMENT '发货单号 如 DL20261101001，服务端生成',
  `order_id` bigint(20) NOT NULL COMMENT '订单ID 必须挂订单，便于核对已发/未发',
  `unit_id` bigint(20) DEFAULT NULL COMMENT '客户 默认取订单客户，冗余便于列表直接显示客户名称',
  `qty` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '成品数量 本次发货件数',
  `stock_out_no` varchar(30) DEFAULT NULL COMMENT '出库单号 出库流水单号回写，扣库存凭据；回写成功同时把 status 置 2',
  `status` tinyint(4) NOT NULL DEFAULT '1' COMMENT '单据状态 1 草稿 2 已出库 3 已发出 4 已签收 5 异常 6 作废；先建草稿再出库，不由出库单反向生成',
  `transport_type` tinyint(4) NOT NULL DEFAULT '1' COMMENT '运输方式 1 物流快递 2 自备车直送',
  `logistics_company` varchar(40) DEFAULT NULL COMMENT '承运商 顺丰/德邦/专线；自备车送时留空',
  `tracking_no` varchar(60) DEFAULT NULL COMMENT '物流单号 快递跟踪凭据；自备车送时留空',
  `plate_no` varchar(20) DEFAULT NULL COMMENT '车牌号 自备车或专线提货车牌，如 豫A88888',
  `driver_name` varchar(30) DEFAULT NULL COMMENT '运输师傅 司机姓名，出问题时能直接找到人',
  `driver_phone` varchar(20) DEFAULT NULL COMMENT '司机电话 客户问货到哪时直接拨',
  `delivery_date` datetime DEFAULT NULL COMMENT '发货时间 确认发货时写入',
  `sign_status` tinyint(4) NOT NULL DEFAULT '0' COMMENT '签收结果 0 未签收 1 已签收 2 异常；仅 status≥3 已发出后可维护，只记客户收没收到，不代替单据阶段',
  `sign_date` datetime DEFAULT NULL COMMENT '签收时间 客户签收后回填，决定能否开票',
  `remark` varchar(200) DEFAULT NULL COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间 审计字段，全表统一',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间 变更时自动刷新',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人 关联 t_ct_staff.id（跨模块）',
  `is_del` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除 0 正常 1 已删',
  PRIMARY KEY (`delivery_id`),
  UNIQUE KEY `uk_delivery_no` (`delivery_no`),
  KEY `idx_dept_id` (`dept_id`),
  KEY `idx_order_id` (`order_id`),
  KEY `idx_unit_id` (`unit_id`),
  KEY `idx_created_by` (`created_by`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='成品发货单表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `t_sh_delivery_item` (
  `delivery_item_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `dept_id` bigint(20) NOT NULL COMMENT '归属部门',
  `delivery_id` bigint(20) NOT NULL COMMENT '发货单ID',
  `order_id` bigint(20) NOT NULL COMMENT '订单ID',
  `order_item_id` bigint(20) NOT NULL COMMENT '订单明细ID',
  `style_code` varchar(30) DEFAULT NULL COMMENT '款号快照',
  `color` varchar(30) NOT NULL DEFAULT '' COMMENT '颜色',
  `size` varchar(20) NOT NULL DEFAULT '' COMMENT '尺码',
  `qty` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '本次发货数量',
  `stock_out_no` varchar(30) DEFAULT NULL COMMENT '对应出库流水单号',
  `remark` varchar(100) DEFAULT NULL COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `is_del` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`delivery_item_id`),
  UNIQUE KEY `uk_delivery_item` (`delivery_id`,`order_item_id`,`color`,`size`),
  KEY `idx_delivery_item_order` (`order_id`,`order_item_id`),
  KEY `idx_delivery_item_delivery` (`delivery_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='成品发货明细表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `t_sm_sample` (
  `sample_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `dept_id` bigint(20) DEFAULT NULL COMMENT '归属部门 关联 t_ct_dept；单据默认取创建部门，可改；所有列表与报表按此维度筛选',
  `sample_no` varchar(30) NOT NULL COMMENT '样衣单号 如 SM20261101001',
  `order_id` bigint(20) NOT NULL COMMENT '订单ID 样衣必须挂在订单上，不脱离订单建',
  `order_item_id` bigint(20) DEFAULT NULL COMMENT '订单明细ID 关联 t_od_order_item.order_item_id',
  `style_id` bigint(20) NOT NULL COMMENT '款式ID',
  `sample_type` tinyint(4) NOT NULL DEFAULT '1' COMMENT '样衣类型 1 初样 2 改样 3 产前样 4 船样',
  `round_no` int(11) NOT NULL DEFAULT '1' COMMENT '打样轮次 同类型第几次改，1 起',
  `qty` int(11) NOT NULL DEFAULT '1' COMMENT '样衣数量',
  `maker_id` bigint(20) DEFAULT NULL COMMENT '打样人 关联 t_ct_staff',
  `send_date` date DEFAULT NULL COMMENT '寄出日期',
  `expect_back_date` date DEFAULT NULL COMMENT '预计客户回复日期 超期未回要催单',
  `back_date` date DEFAULT NULL COMMENT '客户回复日期',
  `confirm_result` tinyint(4) NOT NULL DEFAULT '0' COMMENT '确认结果 0 待确认 1 通过 2 不通过',
  `confirm_date` date DEFAULT NULL COMMENT '确认日期',
  `confirm_by` bigint(20) DEFAULT NULL COMMENT '确认人 内部跟单人',
  `fee` decimal(10,2) NOT NULL DEFAULT '0.00' COMMENT '打样费用 可计入成本或单独向客户收',
  `courier_no` varchar(40) DEFAULT NULL COMMENT '快递单号 寄样与退回都用它',
  `status` tinyint(4) NOT NULL DEFAULT '1' COMMENT '样衣状态 1 制作中 2 已寄出 3 客户确认中 4 已通过 5 未通过 6 作废',
  `remark` varchar(200) DEFAULT NULL COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间 审计字段，全表统一',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间 变更时自动刷新',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人 关联 t_ct_staff.id（跨模块）',
  `is_del` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除 0 正常 1 已删',
  PRIMARY KEY (`sample_id`),
  UNIQUE KEY `uk_sample_no` (`sample_no`),
  UNIQUE KEY `uk_sample_order_item` (`order_item_id`),
  KEY `idx_dept_id` (`dept_id`),
  KEY `idx_order_id` (`order_id`),
  KEY `idx_style_id` (`style_id`),
  KEY `idx_maker_id` (`maker_id`),
  KEY `idx_confirm_by` (`confirm_by`),
  KEY `idx_created_by` (`created_by`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='样衣表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `t_sm_sample_log` (
  `sample_log_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `dept_id` bigint(20) DEFAULT NULL COMMENT '归属部门 继承头表 dept_id，冗余落行，便于按部门直接汇总明细',
  `sample_id` bigint(20) NOT NULL COMMENT '样衣ID',
  `log_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发生时间 按时间倒序展示跟单时间轴',
  `action_type` tinyint(4) NOT NULL DEFAULT '1' COMMENT '动作类型 1 寄出 2 客户反馈 3 修改 4 确认 5 其他',
  `content` varchar(300) DEFAULT NULL COMMENT '内容 客户原话摘要，如 袖长需加 2cm',
  `operator_id` bigint(20) DEFAULT NULL COMMENT '操作人 关联 t_ct_staff',
  `attach_url` varchar(200) DEFAULT NULL COMMENT '附件 客户意见截图，可指向 t_sys_attach',
  `remark` varchar(100) DEFAULT NULL COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间 审计字段，全表统一',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间 变更时自动刷新',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人 关联 t_ct_staff.id（跨模块）',
  `is_del` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除 0 正常 1 已删',
  PRIMARY KEY (`sample_log_id`),
  KEY `idx_dept_id` (`dept_id`),
  KEY `idx_sample_id` (`sample_id`),
  KEY `idx_operator_id` (`operator_id`),
  KEY `idx_created_by` (`created_by`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='样衣跟单记录表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `t_sm_sample_process` (
  `sample_process_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `dept_id` bigint(20) DEFAULT NULL COMMENT '归属部门 继承头表 dept_id，冗余落行，便于按部门直接汇总明细',
  `sample_id` bigint(20) NOT NULL COMMENT '样衣ID',
  `order_id` bigint(20) NOT NULL COMMENT '订单ID 冗余落单，报工与月结按订单取价',
  `style_id` bigint(20) NOT NULL COMMENT '款式ID',
  `process_stage` tinyint(4) NOT NULL DEFAULT '2' COMMENT '工序 1 裁剪 2 缝制 3 剪线 4 整烫 5 包装',
  `part_name` varchar(30) NOT NULL DEFAULT '整件' COMMENT '部位 领口/袖口需要差异价时按部位拆行',
  `price` decimal(12,4) NOT NULL DEFAULT '0.0000' COMMENT '单件工价 元/件，报工时快照到流水行',
  `unit` varchar(10) NOT NULL DEFAULT '件' COMMENT '计价单位 件 / 米 / 小时',
  `remark` varchar(100) DEFAULT NULL COMMENT '备注 如 客户指定工艺加价 0.5',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间 审计字段，全表统一',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间 变更时自动刷新',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人 关联 t_ct_staff.id（跨模块）',
  `is_del` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除 0 正常 1 已删',
  PRIMARY KEY (`sample_process_id`),
  UNIQUE KEY `uk_sample_stage_part` (`sample_id`,`process_stage`,`part_name`),
  KEY `idx_dept_id` (`dept_id`),
  KEY `idx_order_id` (`order_id`),
  KEY `idx_style_id` (`style_id`),
  KEY `idx_created_by` (`created_by`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='样衣工序明细表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `t_st_flow` (
  `flow_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `dept_id` bigint(20) DEFAULT NULL COMMENT '归属部门 关联 t_ct_dept；单据默认取创建部门，可改；所有列表与报表按此维度筛选',
  `flow_no` varchar(30) NOT NULL COMMENT '单号 同一次出入库共用，如 IO20261101001；出入库各用各的单号段',
  `seq_no` int(11) NOT NULL DEFAULT '1' COMMENT '行号 同单内顺序号，与单号组合唯一',
  `direction` tinyint(4) NOT NULL DEFAULT '1' COMMENT '方向 1 入库 2 出库',
  `biz_type` tinyint(4) NOT NULL DEFAULT '1' COMMENT '业务类型 入库：1 采购 2 成品 3 退料 4 其他 5 盘盈；出库：1 领料 2 销售 3 委外发料 4 其他 5 盘亏',
  `warehouse_id` bigint(20) NOT NULL COMMENT '仓库ID',
  `item_type` tinyint(4) NOT NULL DEFAULT '1' COMMENT '物品类型 1 材料 2 成品',
  `item_id` bigint(20) NOT NULL COMMENT '物品ID 按 item_type 指向材料或款式主键',
  `item_code` varchar(30) NOT NULL COMMENT '编码（快照）',
  `item_name` varchar(60) NOT NULL COMMENT '名称（快照）',
  `color` varchar(30) NOT NULL DEFAULT '' COMMENT '??',
  `size` varchar(20) NOT NULL DEFAULT '' COMMENT '??',
  `unit` varchar(10) NOT NULL DEFAULT '米' COMMENT '单位',
  `qty` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '数量 方向由 direction 决定，本列只存正数',
  `price` decimal(12,4) NOT NULL DEFAULT '0.0000' COMMENT '单价 入库记成本价，出库记结存均价，快照落行',
  `amount` decimal(14,2) NOT NULL DEFAULT '0.00' COMMENT '金额 公式：数量 × 单价',
  `batch_no` varchar(30) DEFAULT NULL COMMENT '批次号 面料缸号/生产批号，追溯用',
  `source_type` tinyint(4) NOT NULL DEFAULT '6' COMMENT '来源类型 1 采购单 2 生产计划 3 委外单 4 领料单 5 发货单 6 无来源',
  `source_no` varchar(30) DEFAULT NULL COMMENT '来源单号 回写来源单据的单号（如领料单 stock_out_no、采购单 stock_in_no）',
  `task_id` bigint(20) DEFAULT NULL COMMENT '关联工序任务 成品入库时指向包装工序任务 t_pl_task，用于按批次追溯哪个组包的哪一批；材料入库与领料留空',
  `supplier_id` bigint(20) DEFAULT NULL COMMENT '供应商 采购入库时带出',
  `flow_date` date NOT NULL COMMENT '业务日期',
  `operator_id` bigint(20) DEFAULT NULL COMMENT '经办人 关联 t_ct_staff',
  `status` tinyint(4) NOT NULL DEFAULT '1' COMMENT '记账状态 0 待确认 1 已记账 2 作废；作废与待确认行不计入库存',
  `remark` varchar(200) DEFAULT NULL COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间 审计字段，全表统一',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间 变更时自动刷新',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人 关联 t_ct_staff.id（跨模块）',
  `is_del` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除 0 正常 1 已删',
  PRIMARY KEY (`flow_id`),
  UNIQUE KEY `uk_flow_seq` (`flow_no`,`seq_no`),
  KEY `idx_dept_id` (`dept_id`),
  KEY `idx_task_id` (`task_id`),
  KEY `idx_supplier_id` (`supplier_id`),
  KEY `idx_operator_id` (`operator_id`),
  KEY `idx_created_by` (`created_by`),
  KEY `idx_item` (`item_type`,`item_id`),
  KEY `idx_source` (`source_type`,`source_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='出入库流水表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `t_st_stock` (
  `stock_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `dept_id` bigint(20) DEFAULT NULL COMMENT '归属部门 关联 t_ct_dept；单据默认取创建部门，可改；所有列表与报表按此维度筛选',
  `warehouse_id` bigint(20) NOT NULL COMMENT '仓库ID',
  `item_type` tinyint(4) NOT NULL DEFAULT '1' COMMENT '物品类型 1 材料 2 成品（款式）',
  `item_id` bigint(20) NOT NULL COMMENT '物品ID 按 item_type 指向材料或款式主键',
  `item_code` varchar(30) NOT NULL COMMENT '编码（快照） mat_code 或 style_code',
  `item_name` varchar(60) NOT NULL COMMENT '名称（快照）',
  `spec` varchar(60) DEFAULT NULL COMMENT '规格 面料成分或成品款型',
  `color` varchar(30) NOT NULL COMMENT '颜色 无颜色需求时存空串，保证唯一键可落',
  `size` varchar(20) NOT NULL COMMENT '尺码 材料存空串，成品按码',
  `unit` varchar(10) NOT NULL DEFAULT '米' COMMENT '单位',
  `qty_on_hand` decimal(14,2) NOT NULL DEFAULT '0.00' COMMENT '现存数量 入库 + 出库 - 的实时结果，由流水回写',
  `locked_qty` decimal(14,2) NOT NULL DEFAULT '0.00' COMMENT '占用数量 已开单未发出的锁定量，可用量 = 现存 - 占用',
  `avg_price` decimal(12,4) NOT NULL DEFAULT '0.0000' COMMENT '结存均价 移动加权得出，用于库存金额与出库成本',
  `safety_qty` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '安全库存 低于此值触发缺料预警',
  `last_in_date` date DEFAULT NULL COMMENT '最后入库日 呆滞料判断用',
  `last_out_date` date DEFAULT NULL COMMENT '最后出库日',
  `status` tinyint(4) NOT NULL DEFAULT '1' COMMENT '状态 1 正常 0 冻结',
  `remark` varchar(200) DEFAULT NULL COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间 审计字段，全表统一',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间 变更时自动刷新',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人 关联 t_ct_staff.id（跨模块）',
  `is_del` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除 0 正常 1 已删',
  PRIMARY KEY (`stock_id`),
  UNIQUE KEY `uk_stock_item` (`warehouse_id`,`item_type`,`item_id`,`color`,`size`),
  KEY `idx_dept_id` (`dept_id`),
  KEY `idx_warehouse_id` (`warehouse_id`),
  KEY `idx_created_by` (`created_by`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='现有库存总记录表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `t_st_warehouse` (
  `warehouse_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `dept_id` bigint(20) DEFAULT NULL COMMENT '归属部门 关联 t_ct_dept；单据默认取创建部门，可改；所有列表与报表按此维度筛选',
  `wh_code` varchar(20) NOT NULL COMMENT '仓库编码 如 WH01',
  `wh_name` varchar(40) NOT NULL COMMENT '仓库名称 面料库 / 成品库',
  `wh_type` tinyint(4) NOT NULL DEFAULT '1' COMMENT '仓库类型 1 原料 2 辅料 3 成品 4 半成品 5 不良品',
  `is_virtual` tinyint(4) NOT NULL DEFAULT '0' COMMENT '是否虚拟仓',
  `is_default` tinyint(4) NOT NULL DEFAULT '0' COMMENT '是否默认虚拟仓',
  `location` varchar(80) DEFAULT NULL COMMENT '库位地址 厂区位置，便于找货',
  `manager_id` bigint(20) DEFAULT NULL COMMENT '仓管员 关联 t_ct_staff',
  `status` tinyint(4) NOT NULL DEFAULT '1' COMMENT '状态 1 启用 0 停用',
  `remark` varchar(200) DEFAULT NULL COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间 审计字段，全表统一',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间 变更时自动刷新',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人 关联 t_ct_staff.id（跨模块）',
  `is_del` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除 0 正常 1 已删',
  PRIMARY KEY (`warehouse_id`),
  UNIQUE KEY `uk_wh_code` (`wh_code`),
  KEY `idx_dept_id` (`dept_id`),
  KEY `idx_manager_id` (`manager_id`),
  KEY `idx_created_by` (`created_by`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='仓库表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `t_sys_attach` (
  `attach_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `dept_id` bigint(20) DEFAULT NULL COMMENT '归属部门 继承业务单据的部门，冗余落行，便于按部门直接查附件',
  `biz_type` varchar(30) NOT NULL COMMENT '业务类型 unit/supplier/style/material/contract，后续模块按需扩',
  `biz_id` bigint(20) NOT NULL COMMENT '业务主键 按 biz_type 指向对应表主键（多态引用）',
  `category` varchar(20) DEFAULT NULL COMMENT '附件分类 营业执照/开户许可/质检报告/款式图/工艺单/合同，取 t_sys_common(attach_type)',
  `file_name` varchar(150) NOT NULL COMMENT '原始文件名 下载时还原给用户，含中文',
  `file_ext` varchar(10) DEFAULT NULL COMMENT '扩展名 pdf/jpg/png/xlsx，用于图标与预览',
  `file_size` bigint(20) DEFAULT '0' COMMENT '文件大小 字节；上传前按此限流并提示',
  `mime_type` varchar(80) DEFAULT NULL COMMENT 'MIME 类型 image/jpeg、application/pdf',
  `file_url` varchar(300) NOT NULL COMMENT '存储路径 相对路径或对象存储 key；不存绝对域名，换存储不改库',
  `file_hash` char(64) DEFAULT NULL COMMENT '文件指纹 SHA-256，同文件去重与完整性校验',
  `version_no` int(11) NOT NULL DEFAULT '1' COMMENT '版本号 同业务同分类可留历史版本（如合同修订）',
  `is_public` tinyint(4) NOT NULL DEFAULT '0' COMMENT '是否对外可见 0 仅内部 1 客户可见（随对账单/送货单发出）',
  `uploader_id` bigint(20) DEFAULT NULL COMMENT '上传人 关联 t_ct_staff',
  `upload_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '上传时间',
  `sort_no` int(11) NOT NULL DEFAULT '0' COMMENT '排序 同业务多附件的展示顺序',
  `status` tinyint(4) NOT NULL DEFAULT '1' COMMENT '状态 1 有效 0 已删',
  `remark` varchar(200) DEFAULT NULL COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间 审计字段，全表统一',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间 变更时自动刷新',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人 关联 t_ct_staff.id（跨模块）',
  `is_del` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除 0 正常 1 已删',
  PRIMARY KEY (`attach_id`),
  KEY `idx_dept_id` (`dept_id`),
  KEY `idx_uploader_id` (`uploader_id`),
  KEY `idx_created_by` (`created_by`),
  KEY `idx_biz` (`biz_type`,`biz_id`),
  KEY `idx_hash` (`file_hash`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='附件表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `t_sys_bank` (
  `bank_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `owner_type` tinyint(4) NOT NULL DEFAULT '1' COMMENT '所属类型 1 单位 2 供应商 3 本厂主体 4 员工',
  `owner_id` bigint(20) NOT NULL COMMENT '所属对象ID 按 owner_type 指向对应表主键',
  `account_type` tinyint(4) NOT NULL DEFAULT '1' COMMENT '账户类型 1 银行账户 2 现金账户 3 微信/支付宝',
  `bank_name` varchar(60) NOT NULL COMMENT '开户银行 如 中国建设银行',
  `branch_name` varchar(80) DEFAULT NULL COMMENT '开户支行 转账必填项',
  `account_name` varchar(80) NOT NULL COMMENT '账户名称 通常与单位/供应商名称一致',
  `account_no` varchar(40) NOT NULL COMMENT '银行账号 按 owner 维度唯一；存文本防丢前导零',
  `currency` char(3) NOT NULL DEFAULT 'CNY' COMMENT '币种',
  `is_default` tinyint(4) NOT NULL DEFAULT '0' COMMENT '是否默认 1 默认收款/付款账户，每个 owner 只一条',
  `status` tinyint(4) NOT NULL DEFAULT '1' COMMENT '状态 1 启用 0 停用',
  `eff_date` date DEFAULT NULL COMMENT '启用日期',
  `remark` varchar(200) DEFAULT NULL COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间 审计字段，全表统一',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间 变更时自动刷新',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人 关联 t_ct_staff.id（跨模块）',
  `is_del` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除 0 正常 1 已删',
  PRIMARY KEY (`bank_id`),
  KEY `idx_created_by` (`created_by`),
  KEY `idx_owner_account` (`owner_type`,`owner_id`,`account_no`,`is_del`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='银行账户表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `t_sys_code_rule` (
  `rule_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `rule_code` varchar(40) NOT NULL COMMENT '规则编码，如 CODE_STAFF',
  `rule_name` varchar(80) NOT NULL COMMENT '规则名称',
  `biz_type` varchar(40) NOT NULL COMMENT '业务类型，如 STAFF/DEPT/ORDER',
  `target_table` varchar(64) NOT NULL COMMENT '目标业务表，仅系统白名单维护',
  `target_column` varchar(64) NOT NULL COMMENT '目标编码字段',
  `prefix` varchar(20) NOT NULL DEFAULT '' COMMENT '编码前缀',
  `date_format` varchar(30) DEFAULT NULL COMMENT 'Java日期格式，如 yyyyMMdd；空表示不含日期',
  `separator` varchar(5) NOT NULL DEFAULT '' COMMENT '前缀、日期、流水之间的分隔符',
  `sequence_length` int(11) NOT NULL DEFAULT '4' COMMENT '流水号左补零长度；0表示不补零',
  `sequence_start` bigint(20) NOT NULL DEFAULT '1' COMMENT '首次生成的序号',
  `sequence_step` int(11) NOT NULL DEFAULT '1' COMMENT '每次生成递增步长',
  `reset_cycle` varchar(10) NOT NULL DEFAULT 'NONE' COMMENT '重置周期 NONE/YEAR/MONTH/DAY',
  `allow_manual` tinyint(4) NOT NULL DEFAULT '1' COMMENT '是否允许手工编码 1允许 0禁止',
  `enabled` tinyint(4) NOT NULL DEFAULT '1' COMMENT '是否启用 1启用 0停用',
  `remark` varchar(200) DEFAULT NULL COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人，关联 t_ct_staff.id',
  `is_del` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除 0正常 1已删',
  PRIMARY KEY (`rule_id`),
  UNIQUE KEY `uk_code_rule_code` (`rule_code`),
  UNIQUE KEY `uk_code_rule_biz_type` (`biz_type`),
  KEY `idx_code_rule_target` (`target_table`,`target_column`),
  KEY `idx_code_rule_created_by` (`created_by`),
  KEY `idx_code_rule_enabled` (`enabled`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='通用编码规则表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `t_sys_code_sequence` (
  `sequence_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `rule_id` bigint(20) NOT NULL COMMENT '编码规则ID，关联 t_sys_code_rule.rule_id',
  `period_key` varchar(20) NOT NULL DEFAULT 'NONE' COMMENT '周期标识 NONE/2026/202611/20261120',
  `current_value` bigint(20) NOT NULL DEFAULT '0' COMMENT '当前已使用序号；下一次=当前值+步长',
  `version` int(11) NOT NULL DEFAULT '0' COMMENT '并发更新辅助版本号',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人，关联 t_ct_staff.id',
  `is_del` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除 0正常 1已删',
  PRIMARY KEY (`sequence_id`),
  UNIQUE KEY `uk_code_sequence_rule_period` (`rule_id`,`period_key`),
  KEY `idx_code_sequence_created_by` (`created_by`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='编码流水序列表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `t_sys_common` (
  `dict_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `dict_type` varchar(30) NOT NULL COMMENT '字典类型 color/size/unit/season/grade/process_type',
  `dict_code` varchar(30) NOT NULL COMMENT '字典编码 程序取值用，如 RED、XL、M',
  `dict_name` varchar(50) NOT NULL COMMENT '显示名称 界面与打印显示的中文',
  `parent_id` bigint(20) DEFAULT NULL COMMENT '上级 支持两级（如 尺码组 → 尺码）',
  `ext_value` varchar(100) DEFAULT NULL COMMENT '扩展值 换算系数/排序权重/色值 #RRGGBB',
  `sort_no` int(11) NOT NULL DEFAULT '0' COMMENT '排序 下拉框与列表顺序',
  `is_system` tinyint(4) NOT NULL DEFAULT '0' COMMENT '系统内置 1 内置不可删 0 自定义',
  `status` tinyint(4) NOT NULL DEFAULT '1' COMMENT '状态 1 启用 0 停用',
  `remark` varchar(100) DEFAULT NULL COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间 审计字段，全表统一',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间 变更时自动刷新',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人 关联 t_ct_staff.id（跨模块）',
  `is_del` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除 0 正常 1 已删',
  PRIMARY KEY (`dict_id`),
  UNIQUE KEY `uk_dict` (`dict_type`,`dict_code`),
  KEY `idx_parent_id` (`parent_id`),
  KEY `idx_created_by` (`created_by`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='公共信息表（字典）';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `t_sys_login_log` (
  `login_log_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `staff_id` bigint(20) DEFAULT NULL COMMENT '人员ID',
  `trace_id` varchar(40) DEFAULT NULL COMMENT '请求追踪ID',
  `staff_code` varchar(20) DEFAULT NULL COMMENT '员工工号快照',
  `login_name` varchar(50) DEFAULT NULL COMMENT '登录名',
  `login_status` tinyint(4) NOT NULL COMMENT '1成功 0失败',
  `ip_address` varchar(64) DEFAULT NULL COMMENT 'IP',
  `client_type` varchar(20) DEFAULT NULL COMMENT '客户端类型 PC_WEB/APP/WECHAT_MINI/API_CLIENT',
  `user_agent` varchar(500) DEFAULT NULL COMMENT '客户端',
  `message` varchar(200) DEFAULT NULL COMMENT '结果说明',
  `failure_code` varchar(30) DEFAULT NULL COMMENT '认证失败错误码',
  `cost_ms` int(11) DEFAULT NULL COMMENT '登录处理耗时毫秒',
  `token_expire_at` datetime DEFAULT NULL COMMENT '本次签发Token到期时间',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '登录时间',
  PRIMARY KEY (`login_log_id`),
  KEY `idx_login_staff_time` (`staff_id`,`created_at`),
  KEY `idx_login_status` (`login_status`),
  KEY `idx_login_trace_id` (`trace_id`),
  KEY `idx_login_created_at` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='登录日志表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `t_sys_material` (
  `material_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `dept_id` bigint(20) DEFAULT NULL COMMENT '归属部门 关联 t_ct_dept；按部门筛选客户/供应商/款式/材料，也是成本归口',
  `mat_code` varchar(30) NOT NULL COMMENT '材料编码 F/T/P 前缀区分面料辅料包装',
  `mat_name` varchar(60) NOT NULL COMMENT '材料名称',
  `category` tinyint(4) NOT NULL DEFAULT '1' COMMENT '材料类别 1 面料 2 辅料 3 包装 4 其他',
  `mat_type` varchar(20) DEFAULT NULL COMMENT '细分类 主面料/里布/拉链/纽扣/吊牌',
  `spec` varchar(60) DEFAULT NULL COMMENT '规格 型号或成分，如 32S 精梳棉',
  `color` varchar(30) DEFAULT NULL COMMENT '颜色/色号 取 t_sys_common(color)',
  `gram_weight` decimal(8,2) DEFAULT NULL COMMENT '克重 g/m²，面料专用',
  `width` decimal(8,2) DEFAULT NULL COMMENT '幅宽 cm，面料专用',
  `unit` varchar(10) NOT NULL DEFAULT '米' COMMENT '计量单位 取 t_sys_common(unit)',
  `safety_qty` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '安全库存 低于此值触发缺料预警',
  `std_price` decimal(12,4) NOT NULL DEFAULT '0.0000' COMMENT '标准单价 不含税，核价用',
  `tax_rate` decimal(5,4) NOT NULL DEFAULT '0.1300' COMMENT '税率 进项税率',
  `supplier_id` bigint(20) DEFAULT NULL COMMENT '默认供应商 请购时默认带出',
  `status` tinyint(4) NOT NULL DEFAULT '1' COMMENT '状态 1 启用 0 停用',
  `remark` varchar(200) DEFAULT NULL COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间 审计字段，全表统一',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间 变更时自动刷新',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人 关联 t_ct_staff.id（跨模块）',
  `is_del` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除 0 正常 1 已删',
  PRIMARY KEY (`material_id`),
  UNIQUE KEY `uk_mat_code` (`mat_code`),
  KEY `idx_dept_id` (`dept_id`),
  KEY `idx_supplier_id` (`supplier_id`),
  KEY `idx_created_by` (`created_by`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='材料表（物料主档）';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `t_sys_operation_log` (
  `operation_log_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `dept_id` bigint(20) DEFAULT NULL COMMENT '归属部门',
  `staff_id` bigint(20) DEFAULT NULL COMMENT '操作人',
  `module_code` varchar(40) DEFAULT NULL COMMENT '模块编码',
  `action_code` varchar(40) DEFAULT NULL COMMENT '动作编码',
  `target_type` varchar(40) DEFAULT NULL COMMENT '业务类型',
  `target_id` bigint(20) DEFAULT NULL COMMENT '业务ID',
  `request_method` varchar(10) DEFAULT NULL COMMENT '请求方式',
  `request_uri` varchar(500) DEFAULT NULL COMMENT '请求地址',
  `request_params` text COMMENT '请求参数',
  `response_code` varchar(20) DEFAULT NULL COMMENT '响应码',
  `ip_address` varchar(64) DEFAULT NULL COMMENT 'IP',
  `user_agent` varchar(500) DEFAULT NULL COMMENT '客户端',
  `elapsed_ms` bigint(20) DEFAULT NULL COMMENT '耗时毫秒',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
  PRIMARY KEY (`operation_log_id`),
  KEY `idx_oplog_staff_time` (`staff_id`,`created_at`),
  KEY `idx_oplog_target` (`target_type`,`target_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='操作日志表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `t_sys_process` (
  `process_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `process_code` varchar(20) NOT NULL COMMENT '工序编码 CUT/SEW/OVERLOCK/IRON/PACK/QC',
  `process_name` varchar(40) NOT NULL COMMENT '工序名称',
  `process_type` tinyint(4) NOT NULL DEFAULT '2' COMMENT '工序类别 1 裁剪 2 车缝 3 锁边 4 整烫 5 包装 6 检验',
  `process_stage` tinyint(4) NOT NULL DEFAULT '2' COMMENT '工序阶段 1裁剪 2缝制 3剪线 4整烫 5包装 6质检',
  `process_desc` varchar(500) DEFAULT NULL COMMENT '工序说明',
  `dept_id` bigint(20) DEFAULT NULL COMMENT '默认执行部门 关联 t_ct_dept',
  `std_minute` decimal(8,2) DEFAULT '0.00' COMMENT '标准工时 分钟/件，用于产能测算',
  `base_price` decimal(8,4) DEFAULT '0.0000' COMMENT '基础单价 元/件，款式可覆盖此值',
  `difficulty_rate` decimal(5,2) NOT NULL DEFAULT '1.00' COMMENT '默认难度系数，款式工序选用时回填',
  `need_equipment` varchar(30) DEFAULT NULL COMMENT '需要设备 平车/拷边机/整烫台',
  `is_key` tinyint(4) NOT NULL DEFAULT '0' COMMENT '是否关键工序 1 关键工序需首件确认',
  `sort_no` int(11) NOT NULL DEFAULT '0' COMMENT '默认顺序 款式未定顺序时按此排序',
  `status` tinyint(4) NOT NULL DEFAULT '1' COMMENT '状态 1 启用 0 停用',
  `remark` varchar(100) DEFAULT NULL COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间 审计字段，全表统一',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间 变更时自动刷新',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人 关联 t_ct_staff.id（跨模块）',
  `is_del` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除 0 正常 1 已删',
  PRIMARY KEY (`process_id`),
  UNIQUE KEY `uk_process_code` (`process_code`),
  KEY `idx_dept_id` (`dept_id`),
  KEY `idx_created_by` (`created_by`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='工序表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `t_sys_style` (
  `style_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `dept_id` bigint(20) DEFAULT NULL COMMENT '归属部门 关联 t_ct_dept；按部门筛选客户/供应商/款式/材料，也是成本归口',
  `style_code` varchar(30) NOT NULL COMMENT '款号 本厂款号，全表唯一',
  `style_name` varchar(60) NOT NULL COMMENT '款式名称 秋冬夹克 / 工装裤',
  `cust_style_code` varchar(40) DEFAULT NULL COMMENT '客户款号 客户自己的编号，对单用',
  `category` varchar(20) DEFAULT NULL COMMENT '品类 取 t_sys_common(category)',
  `season` varchar(10) DEFAULT NULL COMMENT '季节 取 t_sys_common(season)',
  `year` varchar(6) DEFAULT NULL COMMENT '年份 2026，或 26AW',
  `gender` tinyint(4) DEFAULT NULL COMMENT '适用人群 1 男 2 女 3 中性 4 童',
  `tech_desc` text COMMENT '工艺说明，由款式工序说明按类别自动汇总',
  `quote_price` decimal(10,2) DEFAULT '0.00' COMMENT '标准报价 不含税，核价时作参考',
  `img_url` varchar(200) DEFAULT NULL COMMENT '款式图 对象存储相对路径',
  `status` tinyint(4) NOT NULL DEFAULT '1' COMMENT '状态 1 在售 0 停产 2 开发中',
  `remark` varchar(200) DEFAULT NULL COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间 审计字段，全表统一',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间 变更时自动刷新',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人 关联 t_ct_staff.id（跨模块）',
  `is_del` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除 0 正常 1 已删',
  `material_loss_rate` decimal(5,2) NOT NULL DEFAULT '0.05' COMMENT '款式级物料损耗率（小数，0.05=5%），成本核算统一使用，替代BOM行损耗率',
  `labor_loss_rate` decimal(5,2) NOT NULL DEFAULT '0.00' COMMENT '款式级用工损耗率（小数，0.05=5%），用工成本=件价×难度×(1+损耗率)',
  PRIMARY KEY (`style_id`),
  UNIQUE KEY `uk_style_code` (`style_code`),
  KEY `idx_dept_id` (`dept_id`),
  KEY `idx_created_by` (`created_by`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='款式表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `t_sys_style_material` (
  `style_material_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `style_id` bigint(20) NOT NULL COMMENT '款式ID',
  `material_id` bigint(20) NOT NULL COMMENT '材料ID',
  `part` varchar(20) NOT NULL DEFAULT '整件' COMMENT '使用部位 前片/后片/领/袖/口袋/整件',
  `unit` varchar(10) NOT NULL DEFAULT '米' COMMENT '单位 与材料表一致，冗余便于打印',
  `unit_consume` decimal(10,4) NOT NULL DEFAULT '0.0000' COMMENT '单耗 每件用量',
  `loss_rate` decimal(5,2) NOT NULL DEFAULT '0.05' COMMENT '损耗率 面料 3%~5%，辅料可 0',
  `is_main` tinyint(4) NOT NULL DEFAULT '0' COMMENT '是否主料 1 主料（成本占比最高）',
  `process_stage` tinyint(4) NOT NULL DEFAULT '2' COMMENT '物料使用工序 1裁剪 2缝制 3剪线 4整烫 5包装 6质检',
  `seq_no` int(11) NOT NULL DEFAULT '0' COMMENT '排序 核价单与领料单显示顺序',
  `remark` varchar(100) DEFAULT NULL COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间 审计字段，全表统一',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间 变更时自动刷新',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人 关联 t_ct_staff.id（跨模块）',
  `is_del` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除 0 正常 1 已删',
  PRIMARY KEY (`style_material_id`),
  UNIQUE KEY `uk_style_mat_part` (`style_id`,`material_id`,`part`),
  KEY `idx_material_id` (`material_id`),
  KEY `idx_created_by` (`created_by`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='款式用料表（BOM）';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `t_sys_style_process` (
  `style_process_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `style_id` bigint(20) NOT NULL COMMENT '款式ID',
  `process_id` bigint(20) NOT NULL COMMENT '工序ID',
  `process_name` varchar(40) DEFAULT NULL COMMENT '工序名（冗余） 打印工艺卡用，避免多表连接',
  `process_stage` tinyint(4) NOT NULL DEFAULT '2' COMMENT '工序阶段快照',
  `process_desc` varchar(500) DEFAULT NULL COMMENT '本款工序说明',
  `seq_no` int(11) NOT NULL DEFAULT '1' COMMENT '工序顺序 决定流转与报工顺序',
  `std_minute` decimal(8,2) DEFAULT '0.00' COMMENT '标准工时 该款该序的分钟/件',
  `piece_price` decimal(8,4) NOT NULL DEFAULT '0.0000' COMMENT '计件单价 报工时快照到 mfg_report',
  `difficulty_rate` decimal(5,2) NOT NULL DEFAULT '1.00' COMMENT '难度系数 难款上浮，解决难款没人接',
  `is_outsource` tinyint(4) NOT NULL DEFAULT '0' COMMENT '是否可外协 1 可外发',
  `eff_date` date NOT NULL COMMENT '生效日期 调价新增一行，按生效日取最新',
  `status` tinyint(4) NOT NULL DEFAULT '1' COMMENT '状态 1 生效 0 停用',
  `remark` varchar(100) DEFAULT NULL COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间 审计字段，全表统一',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间 变更时自动刷新',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人 关联 t_ct_staff.id（跨模块）',
  `is_del` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除 0 正常 1 已删',
  PRIMARY KEY (`style_process_id`),
  UNIQUE KEY `uk_style_proc_eff` (`style_id`,`process_id`,`eff_date`),
  KEY `idx_process_id` (`process_id`),
  KEY `idx_created_by` (`created_by`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='款式工序表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `t_sys_supplier` (
  `supplier_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `dept_id` bigint(20) DEFAULT NULL COMMENT '归属部门 关联 t_ct_dept；按部门筛选客户/供应商/款式/材料，也是成本归口',
  `sup_code` varchar(20) NOT NULL COMMENT '供应商编码 如 S0001',
  `sup_name` varchar(80) NOT NULL COMMENT '供应商名称',
  `short_name` varchar(40) DEFAULT NULL COMMENT '简称',
  `category` tinyint(4) NOT NULL DEFAULT '1' COMMENT '供应商类别 1 面料 2 辅料 3 外协加工 4 包装',
  `grade` varchar(10) DEFAULT NULL COMMENT '等级 A/B/C，来自 t_sys_common',
  `contact` varchar(30) DEFAULT NULL COMMENT '联系人',
  `phone` varchar(20) DEFAULT NULL COMMENT '联系电话',
  `address` varchar(200) DEFAULT NULL COMMENT '送货/开票地址',
  `tax_no` varchar(30) DEFAULT NULL COMMENT '税号 进项发票用',
  `settle_type` tinyint(4) NOT NULL DEFAULT '2' COMMENT '结算方式 1 现款 2 月结',
  `credit_days` int(11) NOT NULL DEFAULT '30' COMMENT '账期天数',
  `pay_method` tinyint(4) DEFAULT NULL COMMENT '默认付款方式 1 转账 2 承兑 3 现金',
  `score` decimal(5,2) DEFAULT '0.00' COMMENT '评分 0~100，由不良率与准交率算',
  `start_date` date DEFAULT NULL COMMENT '合作起始日',
  `status` tinyint(4) NOT NULL DEFAULT '1' COMMENT '状态 1 合作 0 停用 2 淘汰',
  `remark` varchar(200) DEFAULT NULL COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间 审计字段，全表统一',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间 变更时自动刷新',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人 关联 t_ct_staff.id（跨模块）',
  `is_del` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除 0 正常 1 已删',
  PRIMARY KEY (`supplier_id`),
  UNIQUE KEY `uk_sup_code` (`sup_code`),
  KEY `idx_dept_id` (`dept_id`),
  KEY `idx_created_by` (`created_by`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='供应商表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `t_sys_unit` (
  `unit_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `dept_id` bigint(20) DEFAULT NULL COMMENT '归属部门 关联 t_ct_dept；按部门筛选客户/供应商/款式/材料，也是成本归口',
  `unit_code` varchar(20) NOT NULL COMMENT '单位编码 如 U0001，导入与对账用',
  `unit_name` varchar(80) NOT NULL COMMENT '单位名称 工商全称，合同与发票用',
  `short_name` varchar(40) DEFAULT NULL COMMENT '简称 列表、送货单抬头',
  `unit_type` tinyint(4) NOT NULL DEFAULT '1' COMMENT '单位类型 1 客户 2 加工厂 3 其他往来',
  `grade` varchar(10) DEFAULT NULL COMMENT '等级 A/B/C，取值来自 t_sys_common(grade)',
  `contact` varchar(30) DEFAULT NULL COMMENT '联系人',
  `phone` varchar(20) DEFAULT NULL COMMENT '联系电话',
  `tax_no` varchar(30) DEFAULT NULL COMMENT '税号 开票与三单匹配用',
  `invoice_title` varchar(80) DEFAULT NULL COMMENT '发票抬头 开票用，可与单位名称不同',
  `settle_type` tinyint(4) NOT NULL DEFAULT '2' COMMENT '结算方式 1 现款 2 月结 3 预付+尾款',
  `credit_days` int(11) NOT NULL DEFAULT '30' COMMENT '账期天数 应收到期日 = 发货日 + 账期',
  `delivery_addr` varchar(150) DEFAULT NULL COMMENT '送货地址 送货单默认地址',
  `salesman_id` bigint(20) DEFAULT NULL COMMENT '归属业务员 关联 t_ct_staff，用于提成',
  `status` tinyint(4) NOT NULL DEFAULT '1' COMMENT '状态 1 合作 0 停用 2 黑名单',
  `remark` varchar(200) DEFAULT NULL COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间 审计字段，全表统一',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间 变更时自动刷新',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人 关联 t_ct_staff.id（跨模块）',
  `is_del` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除 0 正常 1 已删',
  PRIMARY KEY (`unit_id`),
  UNIQUE KEY `uk_unit_code` (`unit_code`),
  KEY `idx_dept_id` (`dept_id`),
  KEY `idx_salesman_id` (`salesman_id`),
  KEY `idx_created_by` (`created_by`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='单位表（往来单位）';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `t_wg_approval` (
  `approval_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `dept_id` bigint(20) DEFAULT NULL COMMENT '归属部门',
  `bill_id` bigint(20) NOT NULL COMMENT '工资单ID',
  `step_code` varchar(30) NOT NULL COMMENT '步骤：LEADER_CONFIRM/LABOR_REVIEW/FINANCE_REVIEW/BOSS_APPROVE/PAY',
  `approver_id` bigint(20) DEFAULT NULL COMMENT '审批人',
  `action_code` varchar(20) NOT NULL COMMENT 'APPROVE/REJECT/RETURN/SUBMIT/PAY',
  `opinion` varchar(500) DEFAULT NULL COMMENT '审批意见',
  `acted_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`approval_id`),
  KEY `idx_wg_approval_bill` (`bill_id`,`acted_at`),
  KEY `idx_wg_approval_step` (`step_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='工资审批历史表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `t_wg_bill` (
  `bill_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `dept_id` bigint(20) DEFAULT NULL COMMENT '归属部门 关联 t_ct_dept；单据默认取创建部门，可改；所有列表与报表按此维度筛选',
  `bill_no` varchar(30) NOT NULL COMMENT '工资单号 如 WG202611001',
  `period` char(7) NOT NULL COMMENT '工资月份 YYYY-MM，一个月一人一张',
  `staff_id` bigint(20) NOT NULL COMMENT '员工',
  `staff_category` tinyint(4) NOT NULL DEFAULT '1' COMMENT '人员类别 1 计件工人（裁剪/缝制/剪线/整烫/包装）2 管理人员（主管/跟单/质检/财务/仓管）3 后勤/其他；工资统计按这一列分组',
  `wage_type` tinyint(4) NOT NULL DEFAULT '1' COMMENT '计薪方式 1 计件 2 月薪（固定）3 计件 + 底薪；工人多为 1，管理人员多为 2，组长可 3',
  `qty_total` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '计件总数量 当月报工流水 qty - qty_reject 汇总，管理人员为 0',
  `amount_piece` decimal(14,2) NOT NULL DEFAULT '0.00' COMMENT '计件工资 Σ 已审批报工金额，只读；工人工资的主要构成',
  `amount_time` decimal(14,2) NOT NULL DEFAULT '0.00' COMMENT '底薪/月薪 管理人员按出勤 × 日薪或整月固定额填这里',
  `attend_days` decimal(5,1) NOT NULL DEFAULT '0.0' COMMENT '出勤天数 月薪人员按天折算用；计件人员可空',
  `bonus` decimal(14,2) NOT NULL DEFAULT '0.00' COMMENT '奖励 质量奖/超产奖，填写须备注原因',
  `deduct` decimal(14,2) NOT NULL DEFAULT '0.00' COMMENT '扣款 返修损失/罚款/借支，备注返修单号',
  `amount_payable` decimal(14,2) NOT NULL DEFAULT '0.00' COMMENT '应发金额 公式：计件 + 底薪 + 奖励 - 扣款',
  `paid_amount` decimal(14,2) NOT NULL DEFAULT '0.00' COMMENT '实发金额 发放后回写',
  `pay_date` date DEFAULT NULL COMMENT '发放日期',
  `leader_confirmed_by` bigint(20) DEFAULT NULL COMMENT '组长确认人',
  `leader_confirmed_at` datetime DEFAULT NULL COMMENT '组长确认时间',
  `labor_reviewed_by` bigint(20) DEFAULT NULL COMMENT '劳资最终审核人',
  `labor_reviewed_at` datetime DEFAULT NULL COMMENT '劳资最终审核时间',
  `submitted_to_finance_by` bigint(20) DEFAULT NULL COMMENT '劳资向财务提交工资申请的人',
  `submitted_to_finance_at` datetime DEFAULT NULL COMMENT '提交财务时间',
  `finance_reviewed_by` bigint(20) DEFAULT NULL COMMENT '财务核对人',
  `finance_reviewed_at` datetime DEFAULT NULL COMMENT '财务核对时间',
  `approved_by` bigint(20) DEFAULT NULL COMMENT '老板/授权人批准人',
  `approved_at` datetime DEFAULT NULL COMMENT '批准时间',
  `pay_method` tinyint(4) DEFAULT NULL COMMENT '发放方式 1银行代发 2现金发放',
  `payment_batch_id` bigint(20) DEFAULT NULL COMMENT '工资发放批次ID',
  `paid_by` bigint(20) DEFAULT NULL COMMENT '实际发放出纳',
  `paid_at` datetime DEFAULT NULL COMMENT '实际发放时间',
  `status` tinyint(4) NOT NULL DEFAULT '1' COMMENT '状态 1草稿 2待组长确认 3待劳资审核 4待财务核对 5待老板批准 6待发放 7已发放 8驳回 9作废',
  `remark` varchar(200) DEFAULT NULL COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间 审计字段，全表统一',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间 变更时自动刷新',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人 关联 t_ct_staff.id（跨模块）',
  `is_del` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除 0 正常 1 已删',
  PRIMARY KEY (`bill_id`),
  UNIQUE KEY `uk_bill_no` (`bill_no`),
  UNIQUE KEY `uk_period_staff` (`period`,`staff_id`),
  KEY `idx_dept_id` (`dept_id`),
  KEY `idx_created_by` (`created_by`),
  KEY `idx_wage_status` (`status`),
  KEY `idx_wage_period` (`period`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='工资单表（工人/管理人员）';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `t_wg_payment_batch` (
  `payment_batch_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `dept_id` bigint(20) DEFAULT NULL COMMENT '归属部门',
  `batch_no` varchar(30) NOT NULL COMMENT '工资发放申请批次号',
  `period` char(7) NOT NULL COMMENT '工资月份 YYYY-MM',
  `total_amount` decimal(14,2) NOT NULL DEFAULT '0.00' COMMENT '应发合计',
  `staff_count` int(11) NOT NULL DEFAULT '0' COMMENT '人数',
  `status` tinyint(4) NOT NULL DEFAULT '1' COMMENT '状态 1待财务 2已核对 3已批准 4发放中 5已发放 6作废',
  `payment_method` tinyint(4) DEFAULT NULL COMMENT '1银行代发 2现金发放',
  `labor_submitted_by` bigint(20) DEFAULT NULL COMMENT '劳资提交人',
  `labor_submitted_at` datetime DEFAULT NULL COMMENT '劳资提交时间',
  `finance_confirmed_by` bigint(20) DEFAULT NULL COMMENT '财务核对人',
  `finance_confirmed_at` datetime DEFAULT NULL COMMENT '财务核对时间',
  `approved_by` bigint(20) DEFAULT NULL COMMENT '老板批准人',
  `approved_at` datetime DEFAULT NULL COMMENT '批准时间',
  `paid_by` bigint(20) DEFAULT NULL COMMENT '出纳发放人',
  `paid_at` datetime DEFAULT NULL COMMENT '发放时间',
  `remark` varchar(200) DEFAULT NULL COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `is_del` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`payment_batch_id`),
  UNIQUE KEY `uk_wg_batch_no` (`batch_no`),
  KEY `idx_wg_batch_period` (`period`,`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='工资发放申请批次表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `t_wg_payment_item` (
  `payment_item_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `dept_id` bigint(20) DEFAULT NULL COMMENT '归属部门',
  `payment_batch_id` bigint(20) NOT NULL COMMENT '工资批次ID',
  `bill_id` bigint(20) NOT NULL COMMENT '工资单ID',
  `staff_id` bigint(20) NOT NULL COMMENT '员工ID',
  `amount` decimal(14,2) NOT NULL DEFAULT '0.00' COMMENT '实发金额',
  `payment_method` tinyint(4) NOT NULL COMMENT '1银行代发 2现金',
  `fin_flow_id` bigint(20) DEFAULT NULL COMMENT '资金流水ID',
  `status` tinyint(4) NOT NULL DEFAULT '1' COMMENT '状态 1待发放 2已发放 3失败',
  `paid_at` datetime DEFAULT NULL COMMENT '发放时间',
  `remark` varchar(100) DEFAULT NULL COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint(20) DEFAULT NULL COMMENT '创建人',
  `is_del` tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`payment_item_id`),
  UNIQUE KEY `uk_wg_payment_bill` (`payment_batch_id`,`bill_id`),
  KEY `idx_wg_payment_staff` (`staff_id`),
  KEY `idx_wg_payment_flow` (`fin_flow_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='工资发放明细表';
/*!40101 SET character_set_client = @saved_cs_client */;

SET FOREIGN_KEY_CHECKS = 1;
