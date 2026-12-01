-- ============================================================
-- 业务闭环：采购入库、质检返修、成品发货编码及基础仓库
-- 可重复执行
-- ============================================================
SET NAMES utf8mb4;

INSERT INTO ct_gm.t_sys_code_rule
(rule_code,rule_name,biz_type,target_table,target_column,prefix,date_format,`separator`,sequence_length,sequence_start,sequence_step,reset_cycle,allow_manual,enabled,remark,created_at,updated_at,is_del)
VALUES
('CODE_PU_RECEIPT','采购到货单号','PU_RECEIPT','t_pu_receipt','receipt_no','PR','yyyyMMdd','',4,1,1,'DAY',0,1,'采购到货验收入库',NOW(),NOW(),0),
('CODE_QC_RECORD','质检批次号','QC_RECORD','t_qc_record','qc_no','QC','yyyyMMdd','',4,1,1,'DAY',0,1,'生产质检流水',NOW(),NOW(),0),
('CODE_QC_REPAIR','返修单号','QC_REPAIR','t_qc_repair','repair_no','RP','yyyyMMdd','',4,1,1,'DAY',0,1,'质检不合格返修',NOW(),NOW(),0),
('CODE_DELIVERY','成品发货单号','DELIVERY','t_sh_delivery','delivery_no','DL','yyyyMMdd','',4,1,1,'DAY',0,1,'成品发货出库',NOW(),NOW(),0)
ON DUPLICATE KEY UPDATE
rule_name=VALUES(rule_name),target_table=VALUES(target_table),target_column=VALUES(target_column),
prefix=VALUES(prefix),date_format=VALUES(date_format),sequence_length=VALUES(sequence_length),
reset_cycle=VALUES(reset_cycle),allow_manual=0,enabled=1,is_del=0,updated_at=NOW();

INSERT INTO ct_gm.t_st_warehouse
(dept_id,wh_code,wh_name,wh_type,location,manager_id,status,remark,created_at,updated_at,is_del)
VALUES
(1,'WH001','原料库',1,'厂区一楼东侧',7,1,'面料与主辅料默认入库仓',NOW(),NOW(),0),
(1,'WH002','成品库',3,'厂区一楼西侧',7,1,'质检合格成品默认入库仓',NOW(),NOW(),0)
ON DUPLICATE KEY UPDATE
wh_name=VALUES(wh_name),wh_type=VALUES(wh_type),status=1,is_del=0,updated_at=NOW();

SELECT rule_code,biz_type,prefix FROM ct_gm.t_sys_code_rule WHERE biz_type IN ('PU_RECEIPT','QC_RECORD','QC_REPAIR','DELIVERY');
SELECT warehouse_id,wh_code,wh_name,wh_type,status FROM ct_gm.t_st_warehouse WHERE is_del=0 ORDER BY warehouse_id;
