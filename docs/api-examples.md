# API 请求参数和返回示例

除验证码、注册、登录和 CSRF 初始化外，所有接口都需要认证。JWT 仅通过 HttpOnly Cookie 传递；POST/PUT/DELETE 请求同时需要 `X-XSRF-TOKEN`。

```text
Content-Type: application/json
```

## 认证

### POST /api/auth/login

请求：

```json
{
  "username": "zkd2",
  "password": "Library@1234",
  "captchaKey": "从 GET /api/auth/captcha 获取",
  "captchaCode": "验证码图片中的4位字符"
}
```

返回：

```json
{
  "code": 200,
  "message": "success",
  "data": {
    "userId": 2,
    "username": "zkd2",
    "roleName": "图书管理员",
    "linkedReaderCardNo": null,
    "expiresInSeconds": 1800,
    "mustChangePassword": false
  }
}
```

### POST /api/auth/logout

无请求体；后端注销 Cookie Token 并清除会话。

### PUT /api/auth/password

```json
{
  "oldPassword": "Reader@123456",
  "newPassword": "NewReader@123456"
}
```

## 图书管理

### GET /api/books

查询参数：

| 参数 | 说明 |
| --- | --- |
| pageNo | 页码，默认 1 |
| pageSize | 每页条数，默认 10 |
| isbn | ISBN 精确查询 |
| title | 书名模糊查询 |
| categoryId | 类别编号 |
| publisherId | 出版社编号 |

返回：

```json
{
  "code": 200,
  "message": "success",
  "data": {
    "total": 1,
    "pageNo": 1,
    "pageSize": 10,
    "records": [
      {
        "isbn": "9787302423287",
        "title": "数据库系统概论",
        "author": "王珊",
        "publisherIds": [1, 2],
        "publisherNames": ["清华大学出版社", "高等教育出版社"],
        "categoryIds": [1, 4],
        "categoryNames": ["计算机科学", "数据库"],
        "price": 59.00,
        "publishDate": "2019-08-01",
        "collectionCount": 8,
        "availableCount": 8,
        "locationId": 1,
        "bookStatus": "正常"
      }
    ]
  }
}
```

### POST /api/books

```json
{
  "isbn": "9787110000001",
  "title": "Java 后端开发实战",
  "author": "张凯迪",
  "publisherIds": [1, 2],
  "categoryIds": [1, 4],
  "price": 88.00,
  "publishDate": "2026-05-31",
  "collectionCount": 5,
  "availableCount": 5,
  "locationId": 1
}
```

### PUT /api/books/{isbn}

请求体同新增图书，但不包含 `isbn`。

### DELETE /api/books/{isbn}

无请求体。删除前会检查所有副本已归还。

### POST /api/books/{isbn}/purchase

```json
{
  "count": 3
}
```

### POST /api/books/{isbn}/dispose

```json
{
  "count": 1,
  "reason": "旧版教材更新"
}
```

## 出版社、类别、位置、读者类型

### POST /api/publishers

```json
{
  "publisherName": "高等教育出版社",
  "orderNo": "PUB-HEP-001",
  "phone": "010-58581118",
  "postalCode": "100029",
  "address": "北京市朝阳区"
}
```

### GET /api/publishers/book/{isbn}/contact

按图书 ISBN 查询出版社联系方式。

### POST /api/categories

```json
{
  "categoryName": "人工智能",
  "defaultBorrowDays": 30
}
```

### POST /api/locations

```json
{
  "areaName": "四楼新书区",
  "shelfNo": "D01",
  "layerDesc": "第 2 层"
}
```

### POST /api/reader-types

```json
{
  "typeName": "研究生",
  "maxBorrowCount": 8,
  "borrowDays": 45,
  "validYears": 3
}
```

## 读者管理

### GET /api/readers

查询参数：`pageNo`、`pageSize`、`keyword`、`department`、`status`。

### POST /api/readers

```json
{
  "readerCardNo": "R20260005",
  "readerName": "陈同学",
  "gender": "女",
  "department": "计算机学院",
  "phone": "13800000005",
  "idCardNo": "110101200303030055",
  "readerTypeId": 1,
  "issueDate": "2026-05-31",
  "expireDate": "2030-05-30"
}
```

### PUT /api/readers/{readerId}

```json
{
  "readerName": "陈同学",
  "gender": "女",
  "department": "软件学院",
  "phone": "13800000006",
  "idCardNo": "110101200303030055",
  "readerTypeId": 1,
  "issueDate": "2026-05-31",
  "expireDate": "2030-05-30",
  "readerStatus": "正常"
}
```

### 状态操作

- `POST /api/readers/{readerId}/loss`：挂失。
- `POST /api/readers/{readerId}/unlock`：解挂。
- `POST /api/readers/{readerId}/cancel`：注销，注销前校验无未还图书和无未缴罚款。
- `PUT /api/readers/me/phone`：读者修改自己的电话。

```json
{
  "phone": "13900000001"
}
```

## 借阅管理

### POST /api/borrows

```json
{
  "readerCardNo": "R20260001",
  "isbn": "9787302423287"
}
```

返回：

```json
{
  "code": 200,
  "message": "success",
  "data": {
    "borrowId": 1
  }
}
```

借书时校验读者状态、证件有效期、超期未还、未缴罚款、借阅上限、可借库存和同 ISBN 未还记录。

### POST /api/borrows/{borrowId}/return

```json
{
  "returnDate": "2026-06-30"
}
```

`returnDate` 可不传，默认当天。逾期会自动生成罚款。

### POST /api/borrows/{borrowId}/renew

无请求体。仅允许未归还、未超期、续借次数为 0 的借阅记录续借。

### GET /api/borrows

查询参数：`pageNo`、`pageSize`、`readerCardNo`、`isbn`、`status`、`startDate`、`endDate`。

## 罚款管理

### GET /api/fines/unpaid

管理员和图书管理员可传 `readerCardNo`，读者角色只能看到自己的未缴罚款。

### POST /api/fines/{fineId}/pay

```json
{
  "paidAmount": 3.50,
  "paymentMethod": "校园卡"
}
```

## 统计查询

所有统计接口按统计值降序返回，带时间范围的接口使用 `startDate`、`endDate`，格式 `yyyy-MM-dd`。

- `GET /api/statistics/inventory`：图书库存。
- `GET /api/statistics/borrows`：借阅明细。
- `GET /api/statistics/overdue`：超期未还。
- `GET /api/statistics/category?startDate=2026-01-01&endDate=2026-12-31`
- `GET /api/statistics/reader?startDate=2026-01-01&endDate=2026-12-31`
- `GET /api/statistics/department?startDate=2026-01-01&endDate=2026-12-31`

## 操作日志

### GET /api/logs

查询参数：`pageNo`、`pageSize`、`operationType`、`operatorUserId`、`startTime`、`endTime`。

时间格式：`yyyy-MM-dd HH:mm:ss`。

## 系统参数

### GET /api/configs

查询系统参数。

### PUT /api/configs/{configKey}

```json
{
  "configName": "日罚款标准",
  "configKey": "daily_fine_rate",
  "configValue": "0.10",
  "configDesc": "逾期每天每册罚款金额，单位：元"
}
```

## 角色权限

### POST /api/roles

```json
{
  "roleName": "审计员",
  "permissionList": "[\"AUDIT_VIEW\"]"
}
```

`permissionList` 对应数据库 JSON 字段，建议传合法 JSON 字符串。
