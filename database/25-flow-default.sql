-- 25-flow-default.sql
-- 目的：出入库流水表的颜色/尺码列因 NOT NULL 且无默认值，导致生产计划下发写流水时插入失败（Field 'size' doesn't have a default value）。
-- 处理：给两列补空串默认值，业务代码同时写空串，双保险。
ALTER TABLE t_st_flow MODIFY COLUMN `color` varchar(30) NOT NULL DEFAULT '' COMMENT '颜色';
ALTER TABLE t_st_flow MODIFY COLUMN `size` varchar(20) NOT NULL DEFAULT '' COMMENT '尺码';
