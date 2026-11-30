-- ============================================================
-- 19. 领料明细增加行级类型 item_type（1主料 2辅料 3补料）
--     原来只有单据级 req_type，行内统一；现在允许一张单里混着填主料和辅料。
-- ============================================================
SET @col_exists := (SELECT COUNT(*) FROM information_schema.COLUMNS
                    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 't_pl_material_req' AND COLUMN_NAME = 'item_type');
SET @ddl := IF(@col_exists = 0,
  'ALTER TABLE `t_pl_material_req` ADD COLUMN `item_type` TINYINT NOT NULL DEFAULT 1 COMMENT ''行类型 1主料2辅料3补料'' AFTER `req_type`',
  'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 历史数据：行类型默认沿用单据类型
UPDATE `t_pl_material_req` SET `item_type` = `req_type` WHERE `item_type` IS NULL OR `item_type` = 1;

SELECT req_no, seq_no, req_type, item_type, part, qty_req, status FROM `t_pl_material_req`
WHERE is_del = 0 ORDER BY material_req_id DESC LIMIT 15;
