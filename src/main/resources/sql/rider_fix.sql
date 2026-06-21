-- ============================================================
-- 骑手端数据库 - 完整建表脚本
-- 解决现有 rider 表结构与 Java 代码不匹配的问题
-- ============================================================

-- ============================================================
-- 1. 重建骑手信息表（兼容 Rider.java 实体）
-- ============================================================

-- 先删除旧表（如果有依赖会报错）
DROP TABLE IF EXISTS `rider_income`;
DROP TABLE IF EXISTS `rider_fee_config`;
DROP TABLE IF EXISTS `rider`;

CREATE TABLE `rider` (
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

-- ============================================================
-- 2. 配送单表
-- ============================================================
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

-- ============================================================
-- 3. 订单表补充字段（如果不存在的话）
-- ============================================================
ALTER TABLE `order`
  ADD COLUMN `commission`      DECIMAL(10,2) DEFAULT 0.00  COMMENT '佣金' AFTER `status`,
  ADD COLUMN `delivery_time`   VARCHAR(50)   DEFAULT NULL  COMMENT '配送时间' AFTER `commission`,
  ADD COLUMN `delivery_status` TINYINT       DEFAULT 0     COMMENT '配送状态: 0=未配送,1=配送中,2=已送达',
  ADD COLUMN `rider_name`      VARCHAR(50)   DEFAULT NULL  COMMENT '骑手名称',
  ADD COLUMN `rating`          TINYINT       DEFAULT NULL  COMMENT '用户评分(1-5星)',
  ADD COLUMN `review`          VARCHAR(500)  DEFAULT NULL  COMMENT '用户评价内容',
  ADD COLUMN `review_time`     DATETIME      DEFAULT NULL  COMMENT '评价时间';

-- ============================================================
-- 4. 默认骑手账号（密码: 123456）
-- ============================================================
INSERT IGNORE INTO `rider` (`username`, `password`, `name`, `phone`, `plate_no`, `status`, `online`) VALUES
('rider01', 'e10adc3949ba59abbe56e057f20f883e', '张三', '13800138001', '京A·88888', 1, 0),
('rider02', 'e10adc3949ba59abbe56e057f20f883e', '李四', '13800138002', '京A·88886', 1, 0);