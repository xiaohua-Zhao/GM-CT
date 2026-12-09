# GM-CT 微信小程序

## 打开项目

微信开发者工具选择“导入项目”，目录选择：

`D:\DevelopSoftware\code\coding\code\GM-CT\miniapp`

当前 AppID：

`wxe6dbd5d959dfcf1f`

## 本地开发

- 本地后端地址配置在 `config/index.js`。
- 当前开发地址为 `http://127.0.0.1:8080/api`。
- `project.private.config.json` 已关闭合法域名校验，仅用于本地开发。
- 可以先使用员工账号密码登录，验证订单列表和订单详情真实接口。
- 微信登录按钮已预留，后端 `/api/auth/wechat-login` 完成并配置 AppSecret 后启用。

## 正式发布前必须处理

1. 将 `config/index.js` 的 API 地址改为公网 HTTPS 域名。
2. 在微信公众平台配置 request、uploadFile、downloadFile 合法域名。
3. 将 AppSecret 配置为后端环境变量 `WECHAT_APP_SECRET`，不得提交 Git。
4. 完成微信登录和员工绑定接口。
5. 使用真机测试后上传体验版并提交审核。

## 目录

- `pages/login`：微信登录和账号密码过渡登录
- `pages/home`：工作台
- `pages/orders`：订单列表
- `pages/order-detail`：订单详情
- `utils/request.js`：统一请求与 JWT 封装
- `utils/auth.js`：登录状态存储