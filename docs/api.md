# API 文档

## 基础信息

- 开发地址：`http://localhost:8080`
- API 前缀：`/api`
- 数据格式：`application/json; charset=UTF-8`
- 日期格式：`yyyy-MM-dd`
- 在线文档：设置 `API_DOCS_ENABLED=true` 后访问 `/doc.html` 或 `/swagger-ui.html`

## 认证与 CSRF

登录成功后，JWT 仅写入 `HttpOnly` 的 `auth_token` Cookie。前端不能读取该 Cookie，但请求必须启用凭证携带。除登录、注册、验证码和 CSRF 初始化外，接口均需认证。

所有 POST、PUT、DELETE 请求均需先调用 `GET /api/auth/csrf`，浏览器会获得 `XSRF-TOKEN` Cookie；提交请求时将其值放入 `X-XSRF-TOKEN` 请求头。管理员重置的临时密码首次登录后必须先调用 `PUT /api/auth/password`，否则其他业务接口返回 403。

## 统一响应

```json
{
  "code": 200,
  "message": "success",
  "data": {}
}
```

分页数据：

```json
{
  "code": 200,
  "message": "success",
  "data": {
    "total": 1,
    "pageNo": 1,
    "pageSize": 10,
    "records": []
  }
}
```

## 状态码与错误码

| HTTP / code | 含义 | 常见处理 |
| --- | --- | --- |
| 200 | 成功 | 读取 `data` |
| 400 | 参数、验证码或业务规则错误 | 展示 `message` 并修正输入 |
| 401 | 未登录、Cookie 过期或 Token 无效 | 重新登录 |
| 403 | 权限不足、CSRF 失败或必须修改临时密码 | 保留会话并按提示处理 |
| 409 | 唯一约束或数据冲突 | 刷新后检查重复数据 |
| 423 | 账户锁定 | 等待锁定期结束或联系管理员 |
| 429 | 登录、注册或验证码请求过于频繁 | 稍后重试 |
| 500 | 未处理的服务器异常 | 查看后端日志，不向前端暴露堆栈 |

## 权限代码

| 权限 | 说明 |
| --- | --- |
| `BOOK_QUERY` / `BOOK_MANAGE` | 馆藏查询 / 馆藏维护 |
| `READER_MANAGE` | 读者及读者类型维护 |
| `BORROW_QUERY` / `BORROW_MANAGE` | 个人借阅查询 / 借还书管理 |
| `FINE_MANAGE` | 罚款收缴 |
| `USER_MANAGE` / `ROLE_MANAGE` | 用户 / 角色权限管理 |
| `CONFIG_MANAGE` / `AUDIT_VIEW` | 系统参数 / 审计日志 |
| `PROFILE_VIEW` | 读者个人信息与罚款查询 |

读者查询借阅、逾期和罚款时，后端会强制使用当前账号关联的借书证号，客户端传入其他借书证号不会扩大数据范围。

## 接口清单

### 认证

| 方法 | 路径 | 权限 | 参数或请求体 | 返回 |
| --- | --- | --- | --- | --- |
| GET | `/api/auth/captcha` | 公开 | 无 | 验证码 key 与 Base64 图片 |
| GET | `/api/auth/csrf` | 公开 | 无 | CSRF 请求头名称并写入 Cookie |
| GET | `/api/auth/me` | 已登录 | 无 | 当前用户、角色、权限、强制改密状态 |
| POST | `/api/auth/register` | 公开 | 用户名、12–64 位密码、读者资料、验证码 | 空 |
| POST | `/api/auth/login` | 公开 | 用户名、密码、验证码 key/code | 会话信息并写入 Cookie |
| POST | `/api/auth/logout` | 已登录 | 无 | 注销 Token 并清除 Cookie |
| PUT | `/api/auth/password` | 已登录 | `oldPassword`、`newPassword` | 空 |

### 图书

| 方法 | 路径 | 权限 | 参数或请求体 |
| --- | --- | --- | --- |
| GET | `/api/books` | `BOOK_QUERY` 或 `BOOK_MANAGE` | pageNo、pageSize、title、author、categoryId、publisherId、status |
| GET | `/api/books/{isbn}` | `BOOK_QUERY` 或 `BOOK_MANAGE` | ISBN 路径参数 |
| POST | `/api/books` | `BOOK_MANAGE` | 图书、库存、出版社、类别和位置信息 |
| PUT | `/api/books/{isbn}` | `BOOK_MANAGE` | 可修改图书信息 |
| DELETE | `/api/books/{isbn}` | `BOOK_MANAGE` | 逻辑剔旧，存在未还记录时拒绝 |
| POST | `/api/books/{isbn}/purchase` | `BOOK_MANAGE` | `count` |
| POST | `/api/books/{isbn}/dispose` | `BOOK_MANAGE` | `count`、原因 |
| POST | `/api/books/{isbn}/dispose-lost` | `BOOK_MANAGE` | `count`、原因 |

### 借阅

| 方法 | 路径 | 权限 | 参数或请求体 |
| --- | --- | --- | --- |
| GET | `/api/borrows` | `BORROW_QUERY` 或 `BORROW_MANAGE` | pageNo、pageSize、readerCardNo、isbn、status、日期范围 |
| POST | `/api/borrows` | `BORROW_MANAGE` | `readerCardNo`、`isbn` |
| POST | `/api/borrows/{borrowId}/return` | `BORROW_MANAGE` | 可选归还日期 |
| POST | `/api/borrows/{borrowId}/renew` | `BORROW_QUERY` 或 `BORROW_MANAGE` | 无；读者只能续借本人记录 |

### 出版社、类别、位置和读者类型

| 方法 | 路径 | 权限 |
| --- | --- | --- |
| GET / POST | `/api/publishers` | 查询：图书查询权限；新增：`BOOK_MANAGE` |
| PUT / DELETE | `/api/publishers/{id}` | `BOOK_MANAGE` |
| GET | `/api/publishers/book/{isbn}/contact` | 图书查询权限 |
| GET / POST | `/api/categories` | 查询：图书查询权限；新增：`BOOK_MANAGE` |
| PUT / DELETE | `/api/categories/{id}` | `BOOK_MANAGE` |
| GET / POST | `/api/locations` | 查询：图书查询权限；新增：`BOOK_MANAGE` |
| PUT / DELETE | `/api/locations/{id}` | `BOOK_MANAGE` |
| GET / POST | `/api/reader-types` | 查询：相关业务权限；新增：`READER_MANAGE` 或配置权限 |
| PUT / DELETE | `/api/reader-types/{id}` | `READER_MANAGE` 或配置权限 |

### 读者

| 方法 | 路径 | 权限 |
| --- | --- | --- |
| GET / POST | `/api/readers` | `READER_MANAGE` |
| PUT | `/api/readers/{readerId}` | `READER_MANAGE` |
| POST | `/api/readers/{readerId}/loss` | `READER_MANAGE` |
| POST | `/api/readers/{readerId}/unlock` | `READER_MANAGE` |
| POST | `/api/readers/{readerId}/cancel` | `READER_MANAGE` |
| GET | `/api/readers/me` | `PROFILE_VIEW` 或 `READER_MANAGE` |
| PUT | `/api/readers/me/phone` | `PROFILE_VIEW` |

### 罚款

| 方法 | 路径 | 权限 | 参数或请求体 |
| --- | --- | --- | --- |
| GET | `/api/fines` | 罚款、借阅查询或个人资料权限 | pageNo、pageSize、readerCardNo、paymentStatus |
| GET | `/api/fines/unpaid` | 罚款、借阅查询或个人资料权限 | readerCardNo；读者端由后端覆盖为本人 |
| POST | `/api/fines/{fineId}/pay` | `FINE_MANAGE` | `paidAmount`、`paymentMethod` |

### 统计与导出

| 方法 | 路径 | 权限 |
| --- | --- | --- |
| GET | `/api/statistics/inventory` | 图书查询权限 |
| GET | `/api/statistics/borrows` | 借阅查询权限 |
| GET | `/api/statistics/overdue` | 借阅查询权限 |
| GET | `/api/statistics/category` | `BORROW_MANAGE` |
| GET | `/api/statistics/reader` | `BORROW_MANAGE` |
| GET | `/api/statistics/department` | `BORROW_MANAGE` |
| GET | `/api/statistics/category/export` | `BORROW_MANAGE` |
| GET | `/api/statistics/reader/export` | `BORROW_MANAGE` |
| GET | `/api/statistics/department/export` | `BORROW_MANAGE` |

统计接口日期参数统一使用 `startDate`、`endDate`。导出接口返回 `{ "base64": "..." }`。

### 用户、角色、系统参数与日志

| 方法 | 路径 | 权限 | 说明 |
| --- | --- | --- | --- |
| GET / POST | `/api/users` | `USER_MANAGE` | 查询或新增用户 |
| PUT | `/api/users/{id}` | `USER_MANAGE` | 修改用户 |
| POST | `/api/users/{id}/disable` | `USER_MANAGE` | 禁用用户 |
| POST | `/api/users/{id}/reset-password` | `USER_MANAGE` | 返回 16 位临时密码并标记首次改密 |
| GET / POST | `/api/roles` | `ROLE_MANAGE` | 查询或新增角色 |
| PUT / DELETE | `/api/roles/{id}` | `ROLE_MANAGE` | 修改或删除角色 |
| GET | `/api/configs` | `CONFIG_MANAGE` | 查询系统参数 |
| PUT | `/api/configs/{configKey}` | `CONFIG_MANAGE` | 修改系统参数 |
| GET | `/api/logs` | `AUDIT_VIEW` | 分页查询审计日志 |

密码重置成功示例：

```json
{
  "code": 200,
  "message": "success",
  "data": {
    "temporaryPassword": "由后端安全随机生成的16位密码"
  }
}
```

## 调用示例

包含登录、CSRF、图书、读者、借阅、罚款和统计的 JSON 示例见 [api-examples.md](api-examples.md)。实际字段定义以在线 OpenAPI 文档和 DTO 校验为准。