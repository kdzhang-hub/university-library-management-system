-- 高校图书借阅管理系统基础与演示种子数据
-- 全部姓名、手机号、身份证号均为虚构测试数据，不对应任何真实个人。
-- 本文件不是幂等脚本：仅在首次执行 schema.sql 后执行一次。

SET NAMES utf8mb4;
USE university_library;

-- 三、初始化数据
INSERT INTO role (role_name, permission_list) VALUES
('系统管理员', JSON_ARRAY('USER_MANAGE','ROLE_MANAGE','CONFIG_MANAGE','AUDIT_VIEW','BOOK_MANAGE','READER_MANAGE','BORROW_MANAGE','FINE_MANAGE')),
('图书管理员', JSON_ARRAY('BOOK_MANAGE','READER_MANAGE','BORROW_MANAGE','FINE_MANAGE','DISPOSAL_MANAGE','AUDIT_CREATE')),
('读者', JSON_ARRAY('BOOK_QUERY','BORROW_QUERY','PROFILE_VIEW'));

INSERT INTO reader_type (type_name, max_borrow_count, borrow_days, valid_years) VALUES
('学生', 5, 30, 4),
('教师', 10, 60, 10),
('校外读者', 3, 20, 1);

INSERT INTO sys_config (config_name, config_key, config_value, config_desc) VALUES
('日罚款标准', 'daily_fine_rate', '0.10', '逾期每天每册罚款金额，单位：元'),
('登录失败上限', 'login_failed_limit', '5', '连续登录失败达到该次数后锁定账户'),
('账户锁定分钟数', 'account_lock_minutes', '30', '账户锁定持续分钟数'),
('会话超时时间', 'session_timeout_minutes', '30', '登录会话空闲超时时间，单位：分钟');

-- 已有配置的 created_at 由 DEFAULT CURRENT_TIMESTAMP 自动填充，无需手动更新。

INSERT INTO publisher (publisher_name, order_no, phone, postal_code, address) VALUES
('清华大学出版社', 'PUB-THU-001', '010-62770175', '100084', '北京市海淀区清华大学学研大厦'),
('人民邮电出版社', 'PUB-PTP-001', '010-81055000', '100164', '北京市丰台区成寿寺路'),
('机械工业出版社', 'PUB-CMP-001', '010-88379000', '100037', '北京市西城区百万庄大街');

INSERT INTO category (category_name, default_borrow_days) VALUES
('计算机科学', 30),
('文学', 30),
('经济管理', 30),
('工程技术', 45);

INSERT INTO location (area_name, shelf_no, layer_desc) VALUES
('一楼计算机区', 'A01', '第 1 层'),
('一楼计算机区', 'A02', '第 2 层'),
('二楼文学区', 'B01', '第 1 层'),
('三楼工程区', 'C01', '第 3 层');

INSERT INTO book (
  isbn, title, author, price,
  publish_date, collection_count, available_count, location_id, book_status
) VALUES
('9787302423287', '数据库系统概论', '王珊', 59.00, '2019-08-01', 8, 8, 1, '正常'),
('9787115428028', 'Python 编程：从入门到实践', '埃里克·马瑟斯', 89.00, '2020-10-01', 6, 6, 2, '正常'),
('9787111641247', '深入理解计算机系统', 'Randal E. Bryant', 139.00, '2021-01-01', 5, 5, 1, '正常'),
('9787020002207', '红楼梦', '曹雪芹', 49.80, '2018-05-01', 10, 10, 3, '正常'),
('9787111558422', '工程项目管理', '成虎', 68.00, '2017-09-01', 4, 4, 4, '正常');

-- 扩展图书测试数据：自动生成 100 本图书，保证列表、分页、查询和统计页面有足够数据演示。
INSERT INTO book (
  isbn, title, author, price,
  publish_date, collection_count, available_count, location_id, book_status
)
SELECT
  CONCAT('9787000', LPAD(seq.n, 6, '0')) AS isbn,
  CONCAT(
    CASE MOD(seq.n, 20)
      WHEN 0 THEN 'Java 后端开发实战'
      WHEN 1 THEN 'Spring Boot 企业级应用'
      WHEN 2 THEN 'MySQL 数据库设计'
      WHEN 3 THEN 'Vue 前端项目实践'
      WHEN 4 THEN '数据结构与算法'
      WHEN 5 THEN '操作系统原理'
      WHEN 6 THEN '计算机网络基础'
      WHEN 7 THEN '软件工程导论'
      WHEN 8 THEN '人工智能概论'
      WHEN 9 THEN '大数据技术基础'
      WHEN 10 THEN '现代文学作品选读'
      WHEN 11 THEN '中国古代文学史'
      WHEN 12 THEN '大学英语阅读'
      WHEN 13 THEN '管理学原理'
      WHEN 14 THEN '市场营销学'
      WHEN 15 THEN '会计学基础'
      WHEN 16 THEN '机械制图基础'
      WHEN 17 THEN '电路分析基础'
      WHEN 18 THEN '工程数学'
      ELSE '高校创新创业教程'
    END,
    ' 第', seq.n, '版'
  ) AS title,
  CASE MOD(seq.n, 12)
    WHEN 0 THEN '张明'
    WHEN 1 THEN '李华'
    WHEN 2 THEN '王磊'
    WHEN 3 THEN '刘洋'
    WHEN 4 THEN '陈晨'
    WHEN 5 THEN '赵敏'
    WHEN 6 THEN '周强'
    WHEN 7 THEN '孙立'
    WHEN 8 THEN '吴静'
    WHEN 9 THEN '郑伟'
    WHEN 10 THEN '高校教材编写组'
    ELSE '课程建设委员会'
  END AS author,
  CAST(35.00 + MOD(seq.n * 7, 120) AS DECIMAL(10,2)) AS price,
  DATE_ADD('2016-01-01', INTERVAL seq.n MONTH) AS publish_date,
  MOD(seq.n, 8) + 3 AS collection_count,
  MOD(seq.n, 8) + 3 AS available_count,
  MOD(seq.n - 1, 4) + 1 AS location_id,
  '正常' AS book_status
FROM (
  SELECT ones.n + tens.n * 10 + 1 AS n
  FROM (
    SELECT 0 AS n UNION ALL SELECT 1 UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4
    UNION ALL SELECT 5 UNION ALL SELECT 6 UNION ALL SELECT 7 UNION ALL SELECT 8 UNION ALL SELECT 9
  ) AS ones
  CROSS JOIN (
    SELECT 0 AS n UNION ALL SELECT 1 UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4
    UNION ALL SELECT 5 UNION ALL SELECT 6 UNION ALL SELECT 7 UNION ALL SELECT 8 UNION ALL SELECT 9
  ) AS tens
) AS seq
WHERE seq.n <= 100;

INSERT INTO book_publisher (isbn, publisher_id) VALUES
('9787302423287', 1),
('9787302423287', 2),
('9787115428028', 2),
('9787111641247', 3),
('9787020002207', 1),
('9787111558422', 3);

INSERT INTO book_publisher (isbn, publisher_id)
SELECT CONCAT('9787000', LPAD(seq.n, 6, '0')) AS isbn,
       MOD(seq.n - 1, 3) + 1 AS publisher_id
FROM (
  SELECT ones.n + tens.n * 10 + 1 AS n
  FROM (
    SELECT 0 AS n UNION ALL SELECT 1 UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4
    UNION ALL SELECT 5 UNION ALL SELECT 6 UNION ALL SELECT 7 UNION ALL SELECT 8 UNION ALL SELECT 9
  ) AS ones
  CROSS JOIN (
    SELECT 0 AS n UNION ALL SELECT 1 UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4
    UNION ALL SELECT 5 UNION ALL SELECT 6 UNION ALL SELECT 7 UNION ALL SELECT 8 UNION ALL SELECT 9
  ) AS tens
) AS seq
WHERE seq.n <= 100;

INSERT INTO book_category (isbn, category_id) VALUES
('9787302423287', 1),
('9787302423287', 4),
('9787115428028', 1),
('9787111641247', 1),
('9787020002207', 2),
('9787111558422', 4);

INSERT INTO book_category (isbn, category_id)
SELECT CONCAT('9787000', LPAD(seq.n, 6, '0')) AS isbn,
       MOD(seq.n - 1, 4) + 1 AS category_id
FROM (
  SELECT ones.n + tens.n * 10 + 1 AS n
  FROM (
    SELECT 0 AS n UNION ALL SELECT 1 UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4
    UNION ALL SELECT 5 UNION ALL SELECT 6 UNION ALL SELECT 7 UNION ALL SELECT 8 UNION ALL SELECT 9
  ) AS ones
  CROSS JOIN (
    SELECT 0 AS n UNION ALL SELECT 1 UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4
    UNION ALL SELECT 5 UNION ALL SELECT 6 UNION ALL SELECT 7 UNION ALL SELECT 8 UNION ALL SELECT 9
  ) AS tens
) AS seq
WHERE seq.n <= 100;

INSERT INTO reader (
  reader_card_no, reader_name, gender, department, phone, id_card_no,
  reader_type_id, issue_date, expire_date, reader_status
) VALUES
('R20260001', '张三', '男', '计算机学院', '13800000001', '110101200101010011', 1, '2026-01-10', '2030-01-09', '正常'),
('R20260002', '李四', '女', '软件学院', '13800000002', '110101200202020022', 1, '2026-02-12', '2030-02-11', '正常'),
('R20260003', '王老师', '男', '信息工程学院', '13800000003', '110101198001010033', 2, '2026-03-01', '2036-02-28', '正常'),
('R20260004', '赵校友', '其他', '校友会', '13800000004', '110101199501010044', 3, '2026-04-01', '2027-03-31', '正常');

-- 演示密码按角色区分，均符合 12 位强密码策略；仅限本地演示使用。
-- 首次登录会由应用自动把 SHA-256 兼容哈希升级为 BCrypt。
INSERT INTO `user` (
  username, password_hash, linked_reader_card_no, role_id,
  account_status, login_failed_count, locked_until, must_change_password
) VALUES
('zkd1', SHA2('pass123', 256), NULL, 1, '正常', 0, NULL, FALSE),
('zkd2', SHA2('pass123', 256), NULL, 2, '正常', 0, NULL, FALSE),
('zkd3', SHA2('pass123', 256), 'R20260001', 3, '正常', 0, NULL, FALSE),
('zkd4', SHA2('pass123', 256), 'R20260002', 3, '正常', 0, NULL, FALSE);

INSERT INTO audit_log (operator_user_id, operation_type, ip_address, operation_summary) VALUES
(1, '权限变更', '127.0.0.1', '初始化系统角色与权限'),
(2, '图书入库', '127.0.0.1', '初始化测试图书数据'),
(2, '读者办证', '127.0.0.1', '初始化测试读者数据');
