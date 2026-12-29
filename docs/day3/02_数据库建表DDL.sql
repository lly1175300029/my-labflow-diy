-- My LabFlow DIY | 01_schema.sql
-- 只操作自己的数据库：my_labflow_diy
-- 这个脚本用于反复初始化：先删除本库 4 张表，再重新创建。

CREATE DATABASE IF NOT EXISTS my_labflow_diy
  DEFAULT CHARACTER SET utf8mb4
  COLLATE utf8mb4_0900_ai_ci;

CREATE USER IF NOT EXISTS 'labflow_diy'@'%' IDENTIFIED BY 'LabFlow@2026';
GRANT ALL PRIVILEGES ON my_labflow_diy.* TO 'labflow_diy'@'%';
FLUSH PRIVILEGES;

USE my_labflow_diy;
SET NAMES utf8mb4;

SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS reservation;
DROP TABLE IF EXISTS fixed_schedule;
DROP TABLE IF EXISTS lab;
DROP TABLE IF EXISTS `user`;
SET FOREIGN_KEY_CHECKS = 1;

-- 表 1：用户。role=0 学生，role=1 管理员；status=0 禁用，status=1 启用
CREATE TABLE `user` (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '用户ID',
    username    VARCHAR(50)  NOT NULL COMMENT '登录账号',
    password    VARCHAR(100) NOT NULL COMMENT 'BCrypt 加密后的密码，不存明文',
    real_name   VARCHAR(50)  NOT NULL COMMENT '真实姓名',
    role        TINYINT      NOT NULL DEFAULT 0 COMMENT '0学生 1管理员',
    status      TINYINT      NOT NULL DEFAULT 1 COMMENT '0禁用 1启用',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_username (username),
    CONSTRAINT chk_user_role CHECK (role IN (0, 1)),
    CONSTRAINT chk_user_status CHECK (status IN (0, 1))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '用户表';

-- 表 2：机房
CREATE TABLE lab (
    id         BIGINT       NOT NULL AUTO_INCREMENT COMMENT '机房ID',
    lab_name   VARCHAR(100) NOT NULL COMMENT '机房名称',
    capacity   INT          NOT NULL COMMENT '最大容纳人数',
    open_start TIME         NOT NULL COMMENT '每日开放开始时间',
    open_end   TIME         NOT NULL COMMENT '每日开放结束时间',
    status     TINYINT      NOT NULL DEFAULT 1 COMMENT '0禁用 1启用',
    remark     VARCHAR(200) NULL COMMENT '备注',
    PRIMARY KEY (id),
    UNIQUE KEY uk_lab_name (lab_name),
    CONSTRAINT chk_lab_capacity CHECK (capacity > 0),
    CONSTRAINT chk_lab_open_range CHECK (open_start < open_end),
    CONSTRAINT chk_lab_status CHECK (status IN (0, 1))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '机房表';

-- 表 3：固定课程占用。week_day：1=周一 … 7=周日；每周重复
CREATE TABLE fixed_schedule (
    id         BIGINT       NOT NULL AUTO_INCREMENT COMMENT '固定时段ID',
    lab_id     BIGINT       NOT NULL COMMENT '占用哪个机房',
    week_day   TINYINT      NOT NULL COMMENT '1周一 … 7周日',
    start_time TIME         NOT NULL COMMENT '占用开始时间',
    end_time   TIME         NOT NULL COMMENT '占用结束时间',
    remark     VARCHAR(200) NULL COMMENT '课程名称或说明',
    PRIMARY KEY (id),
    KEY idx_fixed_lab_week (lab_id, week_day, start_time, end_time),
    CONSTRAINT fk_fixed_lab FOREIGN KEY (lab_id) REFERENCES lab (id)
        ON DELETE CASCADE ON UPDATE RESTRICT,
    CONSTRAINT chk_fixed_week_day CHECK (week_day BETWEEN 1 AND 7),
    CONSTRAINT chk_fixed_time_range CHECK (start_time < end_time)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '课程固定占用表';

-- 表 4：预约。audit_status：0待审核 1通过 2驳回 3取消
CREATE TABLE reservation (
    id           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '预约ID',
    lab_id       BIGINT       NOT NULL COMMENT '预约哪个机房',
    user_id      BIGINT       NOT NULL COMMENT '谁申请的',
    reserve_date DATE         NOT NULL COMMENT '预约日期',
    start_time   TIME         NOT NULL COMMENT '开始时间',
    end_time     TIME         NOT NULL COMMENT '结束时间',
    people_num   INT          NOT NULL COMMENT '预约人数',
    purpose      VARCHAR(200) NOT NULL COMMENT '预约用途',
    audit_status TINYINT      NOT NULL DEFAULT 0 COMMENT '0待审核 1通过 2驳回 3取消',
    audit_msg    VARCHAR(200) NULL COMMENT '审核意见/驳回原因',
    create_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '提交时间',
    audit_time   DATETIME     NULL COMMENT '审核时间或取消时间',
    PRIMARY KEY (id),
    KEY idx_reservation_lab_date_status (lab_id, reserve_date, audit_status),
    KEY idx_reservation_user_created (user_id, create_time),
    KEY idx_reservation_created (create_time),
    CONSTRAINT fk_reservation_lab FOREIGN KEY (lab_id) REFERENCES lab (id)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_reservation_user FOREIGN KEY (user_id) REFERENCES `user` (id)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT chk_reservation_people CHECK (people_num > 0),
    CONSTRAINT chk_reservation_time_range CHECK (start_time < end_time),
    CONSTRAINT chk_reservation_status CHECK (audit_status IN (0, 1, 2, 3))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '预约表';