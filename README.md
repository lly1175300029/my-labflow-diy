# My LabFlow DIY — 实验室预约管理系统

一个从零构建的实验室预约系统，包含后端 API、管理员 PC 后台、学生 H5 与 Nginx 统一部署。

## 功能概览

- 管理员 PC 端：登录/退出、首页统计与 ECharts、机房管理、固定课程时段、预约审核、Excel 导出、用户管理、个人中心

- 学生 H5：登录、首页机房列表、7 天逐小时空闲日历、提交预约、我的预约、取消待审核、个人中心

- 预约规则：固定课程优先；待审核不占位；审核通过前锁定机房行并重新检查冲突；待审核可取消

## 技术栈

- 后端：Java 21、Spring Boot 3.3.5、MyBatis-Plus 3.5.9、JWT、Apache POI

- 数据库与缓存：MySQL 8.0.44、Redis 7.2.8

- PC 后台：Vue 3、Vite 6、TypeScript、Element Plus、ECharts、Axios

- 学生 H5：Vue 3、Vite 6、TypeScript、Vant 4、Axios

- 部署：Nginx 1.28.0，统一入口 8089

- 测试：JUnit 5 + MockMvc，7 个预约核心集成测试

## 项目目录

- backend/：Spring Boot 源码、测试、可运行 JAR

- frontend-admin/：PC 管理后台源码

- frontend-mobile/：学生 H5 源码

- database/init/：01_schema.sql、02_seed.sql

- deploy/nginx/：Nginx 配置和 www 构建产物

- docs/：操作手册、测试报告、答辩速查

## 本机访问地址

- PC 管理后台：http://127.0.0.1:8089/

- 学生 H5：http://127.0.0.1:8089/h5/

- 健康检查：http://127.0.0.1:8089/api/health

最终 Nginx 只监听 127.0.0.1:8089，仅本机可访问。

## 演示账号

- 管理员：liluyao / 2024211717

- 学生：student01 / Student@123456

- 学生：student02 / Student@123456

以上为课程演示凭据，公网部署前必须修改。

## 服务端口

- MySQL：3306

- Redis：6379

- Spring Boot：8081

- Nginx：8089

## 相关文档

- docs/操作手册.md

- docs/测试报告.md

- docs/答辩速查.md

## 安全说明

当前是本地课程演示环境，使用 HTTP 与演示账号。若需公网部署，必须修改密码与 JWT 密钥、移除登录页预填账号、启用 HTTPS，并限制后台入口。

