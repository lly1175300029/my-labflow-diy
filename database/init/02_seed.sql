-- My LabFlow DIY | 02_seed.sql
-- 2 位管理员：李璐垚(liluyao)、陈雨(chenyu)
-- 2 位学生：student01、student02
-- 3 间机房、2 条固定课、3 条示例预约
-- password 列保存 BCrypt 密文，不存明文。

USE my_labflow_diy;
SET NAMES utf8mb4;

SET FOREIGN_KEY_CHECKS = 0;
TRUNCATE TABLE reservation;
TRUNCATE TABLE fixed_schedule;
TRUNCATE TABLE lab;
TRUNCATE TABLE `user`;
SET FOREIGN_KEY_CHECKS = 1;

INSERT INTO `user` (id, username, password, real_name, role, status) VALUES
(1, 'liluyao', '$2b$10$hFvbzP/CoUXGbCX5loiiuusv0Xh7SU8HgQK1jjtf0bwKPtHDJ.Ie.', '李璐垚', 1, 1),
(2, 'chenyu', '$2b$10$nLwwdDMv0fDpwjglEc5szuOfIgepoRneTFcSwcXGJ9j/4vmyiZhke', '陈雨', 1, 1),
(3, 'student01', '$2b$10$597vv0jRb1rLJdnRWeO/kuRj8Dmz8y.wgvs7zxZTvfP95aJYBsBe.', '林小满', 0, 1),
(4, 'student02', '$2b$10$597vv0jRb1rLJdnRWeO/kuRj8Dmz8y.wgvs7zxZTvfP95aJYBsBe.', '陈星河', 0, 1);

INSERT INTO lab (id, lab_name, capacity, open_start, open_end, status, remark) VALUES
(1, '计科 203', 60, '08:00:00', '22:00:00', 1, '高性能图形工作站，适合程序设计与算法实验'),
(2, '软件工程实验室 301', 48, '08:00:00', '21:00:00', 1, '项目实训与协作开发'),
(3, '人工智能实验室 405', 40, '09:00:00', '21:00:00', 1, '机器学习与计算机视觉实验');

INSERT INTO fixed_schedule (id, lab_id, week_day, start_time, end_time, remark) VALUES
(1, 1, 1, '08:00:00', '10:00:00', '数据结构（固定课程）'),
(2, 2, 2, '10:00:00', '12:00:00', '软件工程导论');

INSERT INTO reservation
(id, lab_id, user_id, reserve_date, start_time, end_time, people_num, purpose, audit_status, audit_msg, create_time, audit_time) VALUES
(1, 1, 3, DATE_ADD(CURDATE(), INTERVAL 1 DAY), '10:00:00', '12:00:00', 4, '算法课程设计——图的最短路径实验', 0, NULL, DATE_SUB(NOW(), INTERVAL 2 HOUR), NULL),
(2, 2, 4, DATE_ADD(CURDATE(), INTERVAL 2 DAY), '14:00:00', '16:00:00', 6, '软件测试实训——接口自动化测试', 1, NULL, DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_SUB(NOW(), INTERVAL 20 HOUR)),
(3, 3, 3, DATE_ADD(CURDATE(), INTERVAL 3 DAY), '18:00:00', '20:00:00', 5, '机器学习实验——图像分类模型调参', 2, '该时段机房将用于课程安排，请改约其他时段', DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY));