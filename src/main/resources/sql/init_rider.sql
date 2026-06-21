-- ============================================================
-- 骑手端数据库初始化脚本
-- 适用 MySQL 5.6+
-- ============================================================

-- 1. 骑手信息表
CREATE TABLE IF NOT EXISTS `rider` (
  `id`               INT           NOT NULL AUTO_INCREMENT PRIMARY KEY,
  `username`         VARCHAR(50)   NOT NULL UNIQUE COMMENT '骑手登录账号',
  `password`         VARCHAR(255)  NOT NULL COMMENT '登录密码（MD5加密）',
  `name`             VARCHAR(50)   NOT NULL COMMENT '骑手真实姓名',
  `phone`            VARCHAR(20)   NOT NULL COMMENT '手机号',
  `id_card`          VARCHAR(18)   DEFAULT NULL COMMENT '身份证号',
  `plate_no`         VARCHAR(20)   DEFAULT NULL COMMENT '车牌号/车辆标识',
  `status`           TINYINT       DEFAULT 1 COMMENT '状态: 1=在职, 0=禁用',
  `online`           TINYINT       DEFAULT 0 COMMENT '在线状态: 1=在线, 0=离线',
  `total_deliveries` INT           DEFAULT 0 COMMENT '累计配送单量',
  `total_income`     DECIMAL(10,2) DEFAULT 0.00 COMMENT '累计配送收入',
  `rating`           DECIMAL(2,1)  DEFAULT 5.0 COMMENT '评分 0.0~5.0',
  `create_time`      DATETIME      DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `login_time`       DATETIME      DEFAULT NULL COMMENT '最后登录时间'
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COMMENT='骑手信息表';

-- 2. 配送单表
CREATE TABLE IF NOT EXISTS `delivery` (
  `id`             INT           NOT NULL AUTO_INCREMENT PRIMARY KEY,
  `order_id`       VARCHAR(50)   NOT NULL COMMENT '关联订单ID',
  `rider_id`       INT           DEFAULT NULL COMMENT '骑手ID',
  `status`         TINYINT       DEFAULT 0 COMMENT '配送状态: 0=待接单, 1=配送中, 2=已送达',
  `assign_time`    DATETIME      DEFAULT NULL COMMENT '分配时间',
  `pickup_time`    DATETIME      DEFAULT NULL COMMENT '取餐时间',
  `delivery_time`  DATETIME      DEFAULT NULL COMMENT '送达时间',
  `remark`         VARCHAR(255)  DEFAULT NULL COMMENT '备注',
  `rider_income`   DECIMAL(10,2) DEFAULT 0.00 COMMENT '本次配送收入',
  `create_time`    DATETIME      DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  UNIQUE KEY `uk_order_id` (`order_id`),
  KEY `idx_rider_id` (`rider_id`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COMMENT='配送单表';

-- 3. 订单表增加佣金字段（如果不存在）
-- 注意：MySQL 5.6 不支持 IF NOT EXISTS 加列，用存储过程方式
DROP PROCEDURE IF EXISTS `add_column_if_not_exists`;
DELIMITER $$
CREATE PROCEDURE `add_column_if_not_exists`()
BEGIN
    DECLARE col_count INT;
    
    -- 检查 commission 字段
    SELECT COUNT(*) INTO col_count 
    FROM information_schema.COLUMNS 
    WHERE TABLE_SCHEMA = DATABASE() 
      AND TABLE_NAME = 'order' 
      AND COLUMN_NAME = 'commission';
    
    IF col_count = 0 THEN
        SET @sql = 'ALTER TABLE `order` ADD COLUMN `commission` DECIMAL(10,2) DEFAULT 0.00 COMMENT ''佣金''';
        PREPARE stmt FROM @sql;
        EXECUTE stmt;
        DEALLOCATE PREPARE stmt;
    END IF;
    
    -- 检查 delivery_time 字段
    SELECT COUNT(*) INTO col_count 
    FROM information_schema.COLUMNS 
    WHERE TABLE_SCHEMA = DATABASE() 
      AND TABLE_NAME = 'order' 
      AND COLUMN_NAME = 'delivery_time';
    
    IF col_count = 0 THEN
        SET @sql = 'ALTER TABLE `order` ADD COLUMN `delivery_time` VARCHAR(50) DEFAULT NULL COMMENT ''配送时间''';
        PREPARE stmt FROM @sql;
        EXECUTE stmt;
        DEALLOCATE PREPARE stmt;
    END IF;

    -- 检查 delivery_status 字段
    SELECT COUNT(*) INTO col_count 
    FROM information_schema.COLUMNS 
    WHERE TABLE_SCHEMA = DATABASE() 
      AND TABLE_NAME = 'order' 
      AND COLUMN_NAME = 'delivery_status';
    
    IF col_count = 0 THEN
        SET @sql = 'ALTER TABLE `order` ADD COLUMN `delivery_status` TINYINT DEFAULT 0 COMMENT ''配送状态: 0=未配送, 1=配送中, 2=已送达''';
        PREPARE stmt FROM @sql;
        EXECUTE stmt;
        DEALLOCATE PREPARE stmt;
    END IF;

    -- 检查 rider_name 字段（用于管理员查看）
    SELECT COUNT(*) INTO col_count 
    FROM information_schema.COLUMNS 
    WHERE TABLE_SCHEMA = DATABASE() 
      AND TABLE_NAME = 'order' 
      AND COLUMN_NAME = 'rider_name';
    
    IF col_count = 0 THEN
        SET @sql = 'ALTER TABLE `order` ADD COLUMN `rider_name` VARCHAR(50) DEFAULT NULL COMMENT ''骑手名称''';
        PREPARE stmt FROM @sql;
        EXECUTE stmt;
        DEALLOCATE PREPARE stmt;
    END IF;

    -- 检查 rating 字段（用户评分）
    SELECT COUNT(*) INTO col_count 
    FROM information_schema.COLUMNS 
    WHERE TABLE_SCHEMA = DATABASE() 
      AND TABLE_NAME = 'order' 
      AND COLUMN_NAME = 'rating';
    
    IF col_count = 0 THEN
        SET @sql = 'ALTER TABLE `order` ADD COLUMN `rating` TINYINT DEFAULT NULL COMMENT ''用户评分(1-5星)''';
        PREPARE stmt FROM @sql;
        EXECUTE stmt;
        DEALLOCATE PREPARE stmt;
    END IF;

    -- 检查 review 字段（用户评价内容）
    SELECT COUNT(*) INTO col_count 
    FROM information_schema.COLUMNS 
    WHERE TABLE_SCHEMA = DATABASE() 
      AND TABLE_NAME = 'order' 
      AND COLUMN_NAME = 'review';
    
    IF col_count = 0 THEN
        SET @sql = 'ALTER TABLE `order` ADD COLUMN `review` VARCHAR(500) DEFAULT NULL COMMENT ''用户评价内容''';
        PREPARE stmt FROM @sql;
        EXECUTE stmt;
        DEALLOCATE PREPARE stmt;
    END IF;

    -- 检查 review_time 字段（评价时间）
    SELECT COUNT(*) INTO col_count 
    FROM information_schema.COLUMNS 
    WHERE TABLE_SCHEMA = DATABASE() 
      AND TABLE_NAME = 'order' 
      AND COLUMN_NAME = 'review_time';
    
    IF col_count = 0 THEN
        SET @sql = 'ALTER TABLE `order` ADD COLUMN `review_time` DATETIME DEFAULT NULL COMMENT ''评价时间''';
        PREPARE stmt FROM @sql;
        EXECUTE stmt;
        DEALLOCATE PREPARE stmt;
    END IF;
END$$
DELIMITER ;

CALL add_column_if_not_exists();
DROP PROCEDURE IF EXISTS `add_column_if_not_exists`;

-- 4. 插入默认骑手账号（密码：123456，MD5加密后）
-- 注意：如果已有数据则跳过
INSERT IGNORE INTO `rider` (`username`, `password`, `name`, `phone`, `plate_no`, `status`, `online`) VALUES
('rider01', 'e10adc3949ba59abbe56e057f20f883e', '张三', '13800138001', '京A·88888', 1, 0),
('rider02', 'e10adc3949ba59abbe56e057f20f883e', '李四', '13800138002', '京A·88886', 1, 0);