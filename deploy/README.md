# 分支与生产部署约定

## 分支职责

| 分支 | 用途 | Spring Profile | 数据库 |
|---|---|---|---|
| `master` | 生产 | `prod` | 生产库 |
| `dev` | 测试 | `dev` | 本地/测试库 |

生产代码、测试代码和部署脚本保持相同。环境差异只放在被 Git 忽略的本地环境文件或服务器 `/etc/gmct/gmct.env` 中。

## 环境配置

服务器生产环境文件：

```text
/etc/gmct/gmct.env
```

包含：

- Spring Profile
- 数据库地址、端口、库名、账号和密码
- JWT 密钥
- 附件目录
- 访问域名
- 日志开关

修改数据库或域名时，不修改 Git 代码。修改环境文件后执行：

```bash
sudo bash /opt/GM-CT/deploy/gmct-server.sh restart
```

修改域名推荐直接执行：

```bash
sudo bash /opt/GM-CT/deploy/gmct-server.sh domain 新域名
```

该命令会更新 `/etc/gmct/gmct.env` 中的 `SERVER_NAME`，重新渲染 Nginx 配置并重载。

## 启动与停止

生产发布：

```bash
sudo bash publish-production.sh
```

只重启后端并加载新环境配置：

```bash
sudo bash deploy/gmct-server.sh restart
```

停止生产后端：

```bash
sudo bash stop.sh --production
```

生产停止脚本只停止 `gmct-backend`，不会停止 Nginx 和 MySQL。

## 生产发布入口

生产服务器统一执行：

```bash
cd /opt/GM-CT
sudo bash publish-production.sh
```

该脚本会：

1. 检查必须是 master 分支
2. 检查工作区没有未提交修改
3. 从 GitHub 拉取最新 master
4. 调用 start.sh 执行生产构建与发布

`publish-production.sh` 不会修改数据库，不会 reset 工作区。

## 一键部署脚本

服务器没有安装全局 `gmct-server` 命令，统一通过仓库内脚本的绝对路径执行：

| 命令 | 作用 |
|---|---|
| `sudo bash /opt/GM-CT/deploy/gmct-server.sh init` | 首次安装 Git、创建部署用户、拉取 master |
| `sudo bash /opt/GM-CT/deploy/gmct-server.sh deploy` | 拉取最新 master、构建前后端、重启后端、重载 Nginx、健康检查 |
| `sudo bash /opt/GM-CT/deploy/gmct-server.sh restart` | 重启后端并加载最新环境配置 |
| `sudo bash /opt/GM-CT/deploy/gmct-server.sh domain 新域名` | 修改访问域名并重载 Nginx |
| `sudo bash /opt/GM-CT/deploy/gmct-server.sh config` | 查看非敏感配置 |
| `sudo bash /opt/GM-CT/deploy/gmct-server.sh status` | 查看 Git、后端和 Nginx 状态 |

部署脚本固定使用：

```text
https://github.com/xiaohua-Zhao/GM-CT.git
master
/opt/GM-CT
gmct
gmct-backend
```

## Nginx

模板：

```text
deploy/nginx-gmct.conf.template
```

部署时使用 `SERVER_NAME` 自动渲染到：

```text
/etc/nginx/conf.d/gmct.conf
```

前端使用相对 `/api`，域名变化不需要重新修改前端代码。

## 数据库初始化

完整表结构：

```text
GM-CT-sql/00-full-ddl.sql
```

生产初始数据：

```text
deploy/production-seed.local.sql
```

后者包含管理员、角色、页面、权限和基础字典，已被 Git 忽略。

## 分支切换要求

1. 切换分支前先提交或暂存当前分支修改。
2. 不要在 master 工作区直接切换 dev 继续修改未提交文件。
3. `deploy/.env.*.local`、`web/.env.*.local`、日志、附件、target、dist 均不提交。
4. 所有脚本统一 LF 换行，由 `.gitattributes` 固定。
5. 生产服务器只允许 `master`，部署脚本会拒绝其他分支。
