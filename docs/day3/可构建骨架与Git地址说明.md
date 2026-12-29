# My LabFlow DIY 可构建骨架与 Git 地址说明

## 1. Git 地址

- 仓库：<https://github.com/lly1175300029/my-labflow-diy>
- 分支：`main`
- 首次提交：`fe9c26c feat(M-01~M-11): My LabFlow DIY initial complete project`
- 说明：项目已完成全部 11 个模块的实现，而不是只有目录的空骨架；后端、两套前端、数据库脚本、Nginx 配置和启停脚本均可交付。

## 2. 目录与技术栈

| 目录 | 内容 | 技术 |
| --- | --- | --- |
| `backend/` | Spring Boot 后端 | Java 21、Spring Boot 3.3.5、MyBatis-Plus 3.5.9、MySQL 驱动、Redis、JJWT、BCrypt、Apache POI |
| `frontend-admin/` | PC 管理后台 | Vue 3、Vite 6、TypeScript、Element Plus、ECharts、Vue Router、Axios |
| `frontend-mobile/` | 学生 H5 | Vue 3、Vite 6、TypeScript、Vant 4、Vue Router、Axios |
| `database/init/` | 建表与种子数据 | MySQL 8.0.44；`01_schema.sql`、`02_seed.sql` |
| `deploy/nginx/` | Nginx 托管与反向代理 | Nginx 1.28.0，统一入口 8089，`/api/` → 8081 |
| `scripts/` | 启停脚本 | PowerShell / CMD |

## 3. 构建命令与记录

### 3.1 后端

```powershell
cd C:\Users\11753\Desktop\my-labflow-diy\backend
mvn test
mvn package
```

已有构建记录：

- 测试报告日志 `backend/junit-test.log`：`Tests run: 7, Failures: 0, Errors: 0, Skipped: 0`，`BUILD SUCCESS`。
- 已生成可执行文件 `backend/target/my-labflow-backend.jar`。

### 3.2 PC 管理后台

```powershell
cd C:\Users\11753\Desktop\my-labflow-diy\frontend-admin
npm install
npm run build
```

`npm run build` 会执行 `vue-tsc --noEmit && vite build`；当前 `frontend-admin/dist` 已生成。

### 3.3 学生 H5

```powershell
cd C:\Users\11753\Desktop\my-labflow-diy\frontend-mobile
npm install
npm run build
```

`npm run build` 同样先类型检查再 Vite 构建；当前 `frontend-mobile/dist` 已生成。

## 4. 启动与健康检查

1. 确认 MySQL 8.0、Redis 7.2 正常运行。
2. 初始化数据库：依次执行 `database/init/01_schema.sql`、`database/init/02_seed.sql`（本地演示环境）。
3. 在项目根目录执行：

```powershell
.\启动系统.cmd
```

4. 浏览器访问：

```text
PC 管理后台：http://127.0.0.1:8089/
学生 H5：    http://127.0.0.1:8089/h5/
健康检查：   http://127.0.0.1:8089/api/health
```

5. 健康检查应能看到 `database=UP`、`cache=UP`。
6. 停止：

```powershell
.\停止系统.cmd
```

## 5. 端口

| 服务 | 端口 |
| --- | ---: |
| Nginx（统一入口） | 8089 |
| Spring Boot | 8081 |
| MySQL | 3306 |
| Redis | 6379 |

## 6. Git 提交前检查

```powershell
cd C:\Users\11753\Desktop\my-labflow-diy
git status
git log --oneline --decorate -3
git push
```

本说明与 `01_详细设计说明书_MyLabFlowDIY.docx` 的 7.2 节、`00_第三天交付说明.md` 配套。
