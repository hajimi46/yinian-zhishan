-- ============================================================
-- 一念之善 PC 管理端 - 数据库建表脚本
-- MySQL 8.0 / utf8mb4 / Asia/Shanghai
-- 通用字段: id, created_at, updated_at, deleted_at (soft delete)
-- ============================================================

CREATE DATABASE IF NOT EXISTS `yinian_zhishan`
  DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE `yinian_zhishan`;

SET FOREIGN_KEY_CHECKS = 0;

-- ---------- 系统域 ----------

-- 管理员账号
CREATE TABLE IF NOT EXISTS `sys_admin` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `username` VARCHAR(64) NOT NULL COMMENT '登录用户名(唯一)',
  `real_name` VARCHAR(64) DEFAULT NULL COMMENT '真实姓名',
  `phone` VARCHAR(20) DEFAULT NULL COMMENT '手机号',
  `password_hash` VARCHAR(100) NOT NULL COMMENT 'BCrypt 密码哈希',
  `status` VARCHAR(16) NOT NULL DEFAULT 'enabled' COMMENT 'enabled/disabled',
  `last_login_at` DATETIME DEFAULT NULL,
  `login_fail_count` INT NOT NULL DEFAULT 0 COMMENT '连续登录失败次数',
  `locked_until` DATETIME DEFAULT NULL COMMENT '锁定截止时间',
  `remark` VARCHAR(255) DEFAULT NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted_at` DATETIME DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='管理员账号';

-- 角色
CREATE TABLE IF NOT EXISTS `sys_role` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `code` VARCHAR(64) NOT NULL COMMENT '角色编码(唯一)',
  `name` VARCHAR(64) NOT NULL COMMENT '角色名称',
  `remark` VARCHAR(255) DEFAULT NULL,
  `status` VARCHAR(16) NOT NULL DEFAULT 'enabled',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted_at` DATETIME DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_code` (`code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色';

-- 菜单/按钮权限(自关联树)
CREATE TABLE IF NOT EXISTS `sys_permission` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `parent_id` BIGINT NOT NULL DEFAULT 0 COMMENT '父节点,0为根',
  `code` VARCHAR(96) NOT NULL COMMENT '权限编码 模块:子模块:动作(唯一)',
  `name` VARCHAR(64) NOT NULL COMMENT '名称',
  `type` VARCHAR(16) NOT NULL DEFAULT 'menu' COMMENT 'menu/button',
  `path` VARCHAR(128) DEFAULT NULL COMMENT '前端路由路径',
  `component` VARCHAR(128) DEFAULT NULL COMMENT '前端组件路径',
  `icon` VARCHAR(64) DEFAULT NULL,
  `sort` INT NOT NULL DEFAULT 0,
  `status` VARCHAR(16) NOT NULL DEFAULT 'enabled',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted_at` DATETIME DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_code` (`code`),
  KEY `idx_parent` (`parent_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='菜单与按钮权限';

-- 角色-权限
CREATE TABLE IF NOT EXISTS `sys_role_permission` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `role_id` BIGINT NOT NULL,
  `permission_id` BIGINT NOT NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_role_perm` (`role_id`, `permission_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色权限关联';

-- 管理员-角色
CREATE TABLE IF NOT EXISTS `sys_admin_role` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `admin_id` BIGINT NOT NULL,
  `role_id` BIGINT NOT NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_admin_role` (`admin_id`, `role_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='管理员角色关联';

-- 操作日志
CREATE TABLE IF NOT EXISTS `sys_operation_log` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `admin_id` BIGINT DEFAULT NULL,
  `module` VARCHAR(64) DEFAULT NULL,
  `action` VARCHAR(64) DEFAULT NULL,
  `target_type` VARCHAR(64) DEFAULT NULL,
  `target_id` VARCHAR(64) DEFAULT NULL,
  `before_json` TEXT,
  `after_json` TEXT,
  `ip` VARCHAR(64) DEFAULT NULL,
  `ua` VARCHAR(512) DEFAULT NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_admin` (`admin_id`),
  KEY `idx_created` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='操作日志';

-- ---------- 用户域 ----------

-- 个人志愿者/注册用户
CREATE TABLE IF NOT EXISTS `volunteer` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `openid` VARCHAR(128) DEFAULT NULL,
  `avatar` VARCHAR(255) DEFAULT NULL,
  `name` VARCHAR(64) NOT NULL,
  `gender` VARCHAR(16) DEFAULT NULL,
  `birth_date` DATE DEFAULT NULL,
  `age` INT DEFAULT NULL,
  `identity` VARCHAR(32) DEFAULT NULL COMMENT '身份',
  `job_type` VARCHAR(32) DEFAULT NULL COMMENT '职业类型',
  `company` VARCHAR(128) DEFAULT NULL,
  `phone` VARCHAR(20) NOT NULL,
  `status` VARCHAR(16) NOT NULL DEFAULT 'enabled',
  `registered_at` DATETIME DEFAULT NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted_at` DATETIME DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_phone` (`phone`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='个人志愿者';

-- 爱心企业
CREATE TABLE IF NOT EXISTS `enterprise` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `logo` VARCHAR(255) DEFAULT NULL,
  `name` VARCHAR(128) NOT NULL,
  `company_type` VARCHAR(64) DEFAULT NULL,
  `contact_name` VARCHAR(64) DEFAULT NULL,
  `contact_phone` VARCHAR(20) DEFAULT NULL,
  `description` TEXT,
  `status` VARCHAR(16) NOT NULL DEFAULT 'enabled',
  `registered_at` DATETIME DEFAULT NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted_at` DATETIME DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_name` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='爱心企业';

-- ---------- 业务域 ----------

-- 用餐老人
CREATE TABLE IF NOT EXISTS `elder` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `name` VARCHAR(64) NOT NULL,
  `gender` VARCHAR(16) DEFAULT NULL,
  `birth_date` DATE DEFAULT NULL,
  `age` INT DEFAULT NULL,
  `phone` VARCHAR(20) DEFAULT NULL,
  `id_card` VARCHAR(32) DEFAULT NULL,
  `community` VARCHAR(128) DEFAULT NULL,
  `address` VARCHAR(255) DEFAULT NULL,
  `meal_card_no` VARCHAR(64) DEFAULT NULL,
  `guardian_name` VARCHAR(64) DEFAULT NULL,
  `guardian_phone` VARCHAR(20) DEFAULT NULL,
  `status` VARCHAR(16) NOT NULL DEFAULT 'enabled' COMMENT 'enabled/discarded',
  `remark` VARCHAR(255) DEFAULT NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted_at` DATETIME DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_phone` (`phone`),
  KEY `idx_name` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用餐老人';

-- 用餐记录
CREATE TABLE IF NOT EXISTS `elder_meal_record` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `elder_id` BIGINT NOT NULL,
  `meal_date` DATE NOT NULL,
  `meal_type` VARCHAR(16) NOT NULL COMMENT 'breakfast/lunch/dinner',
  `amount` DECIMAL(10,2) DEFAULT 0.00,
  `remark` VARCHAR(255) DEFAULT NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted_at` DATETIME DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_elder` (`elder_id`),
  KEY `idx_date` (`meal_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用餐记录';

-- 捐赠记录
CREATE TABLE IF NOT EXISTS `donation` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `donor_type` VARCHAR(16) NOT NULL COMMENT 'personal/enterprise/public',
  `donor_name` VARCHAR(128) NOT NULL,
  `donor_phone` VARCHAR(20) DEFAULT NULL,
  `enterprise_id` BIGINT DEFAULT NULL,
  `volunteer_id` BIGINT DEFAULT NULL,
  `activity_id` BIGINT DEFAULT NULL,
  `item_name` VARCHAR(255) DEFAULT NULL,
  `item_qty` INT DEFAULT NULL,
  `amount` DECIMAL(10,2) NOT NULL DEFAULT 0.00,
  `images` JSON DEFAULT NULL,
  `occurred_at` DATETIME DEFAULT NULL,
  `source` VARCHAR(16) NOT NULL DEFAULT 'admin' COMMENT 'admin/miniapp',
  `audit_status` VARCHAR(16) NOT NULL DEFAULT 'pending' COMMENT 'pending/approved/rejected',
  `audit_by` BIGINT DEFAULT NULL,
  `audit_at` DATETIME DEFAULT NULL,
  `audit_remark` VARCHAR(255) DEFAULT NULL,
  `pay_channel` VARCHAR(32) DEFAULT NULL COMMENT '预留:支付渠道',
  `pay_trade_no` VARCHAR(96) DEFAULT NULL COMMENT '预留:支付流水号',
  `remark` VARCHAR(255) DEFAULT NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted_at` DATETIME DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_donor_phone` (`donor_phone`),
  KEY `idx_audit_status` (`audit_status`),
  KEY `idx_occurred` (`occurred_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='捐赠记录';

-- 志愿活动
CREATE TABLE IF NOT EXISTS `activity` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `title` VARCHAR(255) NOT NULL,
  `cover` VARCHAR(255) DEFAULT NULL,
  `gallery` JSON DEFAULT NULL,
  `content` LONGTEXT COMMENT '活动内容(富文本)',
  `meaning` LONGTEXT COMMENT '活动意义(富文本)',
  `place` VARCHAR(255) DEFAULT NULL,
  `address` VARCHAR(255) DEFAULT NULL,
  `lat` DECIMAL(10,7) DEFAULT NULL,
  `lng` DECIMAL(10,7) DEFAULT NULL,
  `start_at` DATETIME DEFAULT NULL,
  `end_at` DATETIME DEFAULT NULL,
  `deadline` DATETIME DEFAULT NULL,
  `quota` INT NOT NULL DEFAULT 1,
  `status` VARCHAR(16) NOT NULL DEFAULT 'draft' COMMENT 'draft/published/ongoing/finished/cancelled',
  `is_recommend` TINYINT NOT NULL DEFAULT 0,
  `sort` INT NOT NULL DEFAULT 0,
  `cancel_reason` VARCHAR(255) DEFAULT NULL,
  `created_by` BIGINT DEFAULT NULL,
  `published_at` DATETIME DEFAULT NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted_at` DATETIME DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_status` (`status`),
  KEY `idx_deadline` (`deadline`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='志愿活动';

-- 活动报名
CREATE TABLE IF NOT EXISTS `activity_signup` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `activity_id` BIGINT NOT NULL,
  `user_type` VARCHAR(16) NOT NULL COMMENT 'volunteer/enterprise',
  `volunteer_id` BIGINT DEFAULT NULL,
  `enterprise_id` BIGINT DEFAULT NULL,
  `name` VARCHAR(64) DEFAULT NULL,
  `phone` VARCHAR(20) DEFAULT NULL,
  `status` VARCHAR(16) NOT NULL DEFAULT 'joined' COMMENT 'joined/waitlist/cancelled',
  `signup_at` DATETIME DEFAULT NULL,
  `arrive_status` VARCHAR(16) NOT NULL DEFAULT 'unmarked' COMMENT 'unmarked/on_time/late/absent',
  `arrived_at` DATETIME DEFAULT NULL,
  `service_minutes` INT NOT NULL DEFAULT 0,
  `service_remark` VARCHAR(255) DEFAULT NULL,
  `verified_by` BIGINT DEFAULT NULL,
  `verified_at` DATETIME DEFAULT NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted_at` DATETIME DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_act_vol` (`activity_id`, `volunteer_id`),
  UNIQUE KEY `uk_act_ent` (`activity_id`, `enterprise_id`),
  KEY `idx_activity` (`activity_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='活动报名';

-- 资讯
CREATE TABLE IF NOT EXISTS `article` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `title` VARCHAR(255) NOT NULL,
  `cover` VARCHAR(255) DEFAULT NULL,
  `summary` VARCHAR(512) DEFAULT NULL,
  `content` LONGTEXT COMMENT '正文(富文本)',
  `author` VARCHAR(64) DEFAULT NULL,
  `source_type` VARCHAR(16) NOT NULL DEFAULT 'original' COMMENT 'original/wechat_mp',
  `mp_url` VARCHAR(512) DEFAULT NULL,
  `status` VARCHAR(16) NOT NULL DEFAULT 'draft' COMMENT 'draft/published/offline',
  `publish_at` DATETIME DEFAULT NULL,
  `is_top` TINYINT NOT NULL DEFAULT 0,
  `view_count` INT NOT NULL DEFAULT 0,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted_at` DATETIME DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='资讯';

-- 证书(二期预留,本期不实现业务)
CREATE TABLE IF NOT EXISTS `certificate` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `volunteer_id` BIGINT DEFAULT NULL,
  `activity_id` BIGINT DEFAULT NULL,
  `title` VARCHAR(255) DEFAULT NULL,
  `serial_no` VARCHAR(96) DEFAULT NULL,
  `issue_date` DATE DEFAULT NULL,
  `file_url` VARCHAR(255) DEFAULT NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted_at` DATETIME DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='证书(二期预留)';

-- 表彰置顶/隐藏标记(星级不落库,仅存管理员手动干预)
CREATE TABLE IF NOT EXISTS `commendation_flag` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `target_type` VARCHAR(16) NOT NULL COMMENT 'volunteer/enterprise',
  `target_id` BIGINT NOT NULL,
  `flag` VARCHAR(16) NOT NULL COMMENT 'top/hidden',
  `operated_by` BIGINT DEFAULT NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_target_flag` (`target_type`, `target_id`, `flag`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='表彰置顶/隐藏标记';

SET FOREIGN_KEY_CHECKS = 1;

-- ============================================================
-- 完成: 共 16 张表
-- ============================================================
