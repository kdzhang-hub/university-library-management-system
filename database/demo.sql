-- PRIVACY NOTICE: all names, phone numbers and identity numbers are fictitious test data.
-- This script is not idempotent; execute it only once after schema.sql and seed.sql.
-- ========================================
-- 图书管理系统 - 使用记录种子数据
-- 包含：借书、还书、续借、罚款、罚款收缴、图书剔旧
-- 日期：2026-06-05
-- ========================================

SET NAMES utf8mb4;
USE university_library;

-- ========================================
-- 一、新增读者和用户
-- ========================================
INSERT INTO reader (reader_card_no, reader_name, gender, department, phone, id_card_no, reader_type_id, issue_date, expire_date, reader_status) VALUES
('R20260005', '王小明', '男', '计算机学院', '13800000005', '110101200303030055', 1, '2026-03-01', '2030-02-28', '正常'),
('R20260006', '陈芳',   '女', '软件学院',   '13800000006', '110101200404040066', 1, '2026-03-15', '2030-03-14', '正常'),
('R20260007', '刘教授', '男', '信息工程学院', '13800000007', '110101197501010077', 2, '2026-01-01', '2035-12-31', '正常'),
('R20260008', '孙丽',   '女', '经济管理学院', '13800000008', '110101200505050088', 1, '2026-04-01', '2030-03-31', '正常');

INSERT INTO `user` (username, password_hash, linked_reader_card_no, role_id, account_status) VALUES
('reader_wangxm',   SHA2('Reader@123456', 256), 'R20260005', 3, '正常'),
('reader_chenfang', SHA2('Reader@123456', 256), 'R20260006', 3, '正常'),
('reader_liujs',    SHA2('Reader@123456', 256), 'R20260007', 3, '正常'),
('reader_sunli',    SHA2('Reader@123456', 256), 'R20260008', 3, '正常');

-- ========================================
-- 二、历史借阅记录（已归还）
-- 用直接 INSERT 以便指定历史日期
-- ========================================

-- 张三 借 数据库系统概论 (borrow_id=1)
INSERT INTO borrow (borrow_id, reader_card_no, isbn, borrow_date, due_date, actual_return_date, renew_count, borrow_status) VALUES
(1, 'R20260001', '9787302423287', '2026-01-15', '2026-02-14', '2026-02-10', 0, '已归还');
UPDATE book SET available_count = available_count - 1 WHERE isbn = '9787302423287';
UPDATE book SET available_count = available_count + 1 WHERE isbn = '9787302423287';

-- 张三 借 Python编程 (borrow_id=2)，续借一次后归还
INSERT INTO borrow (borrow_id, reader_card_no, isbn, borrow_date, due_date, actual_return_date, renew_count, borrow_status) VALUES
(2, 'R20260001', '9787115428028', '2026-02-20', '2026-04-21', '2026-04-15', 1, '已归还');
UPDATE book SET available_count = available_count - 1 WHERE isbn = '9787115428028';
UPDATE book SET available_count = available_count + 1 WHERE isbn = '9787115428028';

-- 张三 借 深入理解计算机系统 (borrow_id=3)，逾期11天归还 → 罚款1.10
INSERT INTO borrow (borrow_id, reader_card_no, isbn, borrow_date, due_date, actual_return_date, renew_count, borrow_status) VALUES
(3, 'R20260001', '9787111641247', '2026-03-10', '2026-04-09', '2026-04-20', 0, '已归还');
UPDATE book SET available_count = available_count - 1 WHERE isbn = '9787111641247';
UPDATE book SET available_count = available_count + 1 WHERE isbn = '9787111641247';

-- 李四 借 数据库系统概论 (borrow_id=4)
INSERT INTO borrow (borrow_id, reader_card_no, isbn, borrow_date, due_date, actual_return_date, renew_count, borrow_status) VALUES
(4, 'R20260002', '9787302423287', '2026-02-01', '2026-03-03', '2026-02-28', 0, '已归还');
UPDATE book SET available_count = available_count - 1 WHERE isbn = '9787302423287';
UPDATE book SET available_count = available_count + 1 WHERE isbn = '9787302423287';

-- 李四 借 红楼梦 (borrow_id=5)，逾期11天归还 → 罚款1.10
INSERT INTO borrow (borrow_id, reader_card_no, isbn, borrow_date, due_date, actual_return_date, renew_count, borrow_status) VALUES
(5, 'R20260002', '9787020002207', '2026-03-15', '2026-04-14', '2026-04-25', 0, '已归还');
UPDATE book SET available_count = available_count - 1 WHERE isbn = '9787020002207';
UPDATE book SET available_count = available_count + 1 WHERE isbn = '9787020002207';

-- 王老师 借 工程项目管理 (borrow_id=6)，教师60天
INSERT INTO borrow (borrow_id, reader_card_no, isbn, borrow_date, due_date, actual_return_date, renew_count, borrow_status) VALUES
(6, 'R20260003', '9787111558422', '2026-01-20', '2026-03-20', '2026-03-15', 0, '已归还');
UPDATE book SET available_count = available_count - 1 WHERE isbn = '9787111558422';
UPDATE book SET available_count = available_count + 1 WHERE isbn = '9787111558422';

-- 王老师 借 数据库系统概论 (borrow_id=7)，逾期15天 → 罚款1.50
INSERT INTO borrow (borrow_id, reader_card_no, isbn, borrow_date, due_date, actual_return_date, renew_count, borrow_status) VALUES
(7, 'R20260003', '9787302423287', '2026-02-15', '2026-04-16', '2026-05-01', 0, '已归还');
UPDATE book SET available_count = available_count - 1 WHERE isbn = '9787302423287';
UPDATE book SET available_count = available_count + 1 WHERE isbn = '9787302423287';

-- 王老师 借 计算机网络基础 第6版 (borrow_id=8)
INSERT INTO borrow (borrow_id, reader_card_no, isbn, borrow_date, due_date, actual_return_date, renew_count, borrow_status) VALUES
(8, 'R20260003', '9787000000006', '2026-03-01', '2026-04-30', '2026-04-28', 0, '已归还');
UPDATE book SET available_count = available_count - 1 WHERE isbn = '9787000000006';
UPDATE book SET available_count = available_count + 1 WHERE isbn = '9787000000006';

-- 赵校友 借 Python编程 (borrow_id=9)
INSERT INTO borrow (borrow_id, reader_card_no, isbn, borrow_date, due_date, actual_return_date, renew_count, borrow_status) VALUES
(9, 'R20260004', '9787115428028', '2026-03-01', '2026-03-21', '2026-03-20', 0, '已归还');
UPDATE book SET available_count = available_count - 1 WHERE isbn = '9787115428028';
UPDATE book SET available_count = available_count + 1 WHERE isbn = '9787115428028';

-- 王小明 借 Java后端开发实战 第1版 (borrow_id=10)，已归还
INSERT INTO borrow (borrow_id, reader_card_no, isbn, borrow_date, due_date, actual_return_date, renew_count, borrow_status) VALUES
(10, 'R20260005', '9787000000001', '2026-04-01', '2026-05-01', '2026-04-28', 0, '已归还');
UPDATE book SET available_count = available_count - 1 WHERE isbn = '9787000000001';
UPDATE book SET available_count = available_count + 1 WHERE isbn = '9787000000001';

-- 陈芳 借 MySQL数据库设计 第3版 (borrow_id=11)，逾期5天归还 → 罚款0.50
INSERT INTO borrow (borrow_id, reader_card_no, isbn, borrow_date, due_date, actual_return_date, renew_count, borrow_status) VALUES
(11, 'R20260006', '9787000000003', '2026-04-10', '2026-05-10', '2026-05-15', 0, '已归还');
UPDATE book SET available_count = available_count - 1 WHERE isbn = '9787000000003';
UPDATE book SET available_count = available_count + 1 WHERE isbn = '9787000000003';

-- 孙丽 借 管理学原理 第13版 (borrow_id=12)，已归还
INSERT INTO borrow (borrow_id, reader_card_no, isbn, borrow_date, due_date, actual_return_date, renew_count, borrow_status) VALUES
(12, 'R20260008', '9787000000013', '2026-04-15', '2026-05-15', '2026-05-10', 0, '已归还');
UPDATE book SET available_count = available_count - 1 WHERE isbn = '9787000000013';
UPDATE book SET available_count = available_count + 1 WHERE isbn = '9787000000013';

-- 刘教授 借 人工智能概论 第8版 (borrow_id=13)，教师60天，逾期 → 罚款
INSERT INTO borrow (borrow_id, reader_card_no, isbn, borrow_date, due_date, actual_return_date, renew_count, borrow_status) VALUES
(13, 'R20260007', '9787000000008', '2026-02-01', '2026-04-02', '2026-04-20', 0, '已归还');
UPDATE book SET available_count = available_count - 1 WHERE isbn = '9787000000008';
UPDATE book SET available_count = available_count + 1 WHERE isbn = '9787000000008';

-- ========================================
-- 三、当前借阅记录（未归还）
-- ========================================

-- 张三 借 红楼梦 (borrow_id=14)，快到期
INSERT INTO borrow (borrow_id, reader_card_no, isbn, borrow_date, due_date, actual_return_date, renew_count, borrow_status) VALUES
(14, 'R20260001', '9787020002207', '2026-05-10', '2026-06-09', NULL, 0, '借出');
UPDATE book SET available_count = available_count - 1 WHERE isbn = '9787020002207';

-- 张三 借 Spring Boot 第11版 (borrow_id=15)
INSERT INTO borrow (borrow_id, reader_card_no, isbn, borrow_date, due_date, actual_return_date, renew_count, borrow_status) VALUES
(15, 'R20260001', '9787000000011', '2026-05-20', '2026-06-19', NULL, 0, '借出');
UPDATE book SET available_count = available_count - 1 WHERE isbn = '9787000000011';

-- 张三 借 大学英语阅读 第12版 (borrow_id=16)
INSERT INTO borrow (borrow_id, reader_card_no, isbn, borrow_date, due_date, actual_return_date, renew_count, borrow_status) VALUES
(16, 'R20260001', '9787000000012', '2026-05-25', '2026-06-24', NULL, 0, '借出');
UPDATE book SET available_count = available_count - 1 WHERE isbn = '9787000000012';

-- 李四 借 Python编程 (borrow_id=17)，超期！due 2026-05-15
INSERT INTO borrow (borrow_id, reader_card_no, isbn, borrow_date, due_date, actual_return_date, renew_count, borrow_status) VALUES
(17, 'R20260002', '9787115428028', '2026-04-15', '2026-05-15', NULL, 0, '借出');
UPDATE book SET available_count = available_count - 1 WHERE isbn = '9787115428028';

-- 李四 借 深入理解计算机系统 (borrow_id=18)，超期！due 2026-05-31
INSERT INTO borrow (borrow_id, reader_card_no, isbn, borrow_date, due_date, actual_return_date, renew_count, borrow_status) VALUES
(18, 'R20260002', '9787111641247', '2026-05-01', '2026-05-31', NULL, 0, '借出');
UPDATE book SET available_count = available_count - 1 WHERE isbn = '9787111641247';

-- 李四 借 机械制图基础 第16版 (borrow_id=19)
INSERT INTO borrow (borrow_id, reader_card_no, isbn, borrow_date, due_date, actual_return_date, renew_count, borrow_status) VALUES
(19, 'R20260002', '9787000000016', '2026-05-20', '2026-06-19', NULL, 0, '借出');
UPDATE book SET available_count = available_count - 1 WHERE isbn = '9787000000016';

-- 王老师 借 Spring Boot 第21版 (borrow_id=20)，超期！due 2026-05-31
INSERT INTO borrow (borrow_id, reader_card_no, isbn, borrow_date, due_date, actual_return_date, renew_count, borrow_status) VALUES
(20, 'R20260003', '9787000000021', '2026-04-01', '2026-05-31', NULL, 0, '借出');
UPDATE book SET available_count = available_count - 1 WHERE isbn = '9787000000021';

-- 王老师 借 操作系统原理 第26版 (borrow_id=21)
INSERT INTO borrow (borrow_id, reader_card_no, isbn, borrow_date, due_date, actual_return_date, renew_count, borrow_status) VALUES
(21, 'R20260003', '9787000000026', '2026-05-01', '2026-06-30', NULL, 0, '借出');
UPDATE book SET available_count = available_count - 1 WHERE isbn = '9787000000026';

-- 王老师 借 中国古代文学史 第31版 (borrow_id=22)
INSERT INTO borrow (borrow_id, reader_card_no, isbn, borrow_date, due_date, actual_return_date, renew_count, borrow_status) VALUES
(22, 'R20260003', '9787000000031', '2026-05-15', '2026-07-14', NULL, 0, '借出');
UPDATE book SET available_count = available_count - 1 WHERE isbn = '9787000000031';

-- 王老师 借 数据结构与算法 第5版 (borrow_id=23)
INSERT INTO borrow (borrow_id, reader_card_no, isbn, borrow_date, due_date, actual_return_date, renew_count, borrow_status) VALUES
(23, 'R20260003', '9787000000005', '2026-05-20', '2026-07-19', NULL, 0, '借出');
UPDATE book SET available_count = available_count - 1 WHERE isbn = '9787000000005';

-- 赵校友 借 红楼梦 (borrow_id=24)
INSERT INTO borrow (borrow_id, reader_card_no, isbn, borrow_date, due_date, actual_return_date, renew_count, borrow_status) VALUES
(24, 'R20260004', '9787020002207', '2026-05-25', '2026-06-14', NULL, 0, '借出');
UPDATE book SET available_count = available_count - 1 WHERE isbn = '9787020002207';

-- 赵校友 借 软件工程导论 第7版 (borrow_id=25)
INSERT INTO borrow (borrow_id, reader_card_no, isbn, borrow_date, due_date, actual_return_date, renew_count, borrow_status) VALUES
(25, 'R20260004', '9787000000007', '2026-05-28', '2026-06-17', NULL, 0, '借出');
UPDATE book SET available_count = available_count - 1 WHERE isbn = '9787000000007';

-- 王小明 借 Python编程 (borrow_id=26)
INSERT INTO borrow (borrow_id, reader_card_no, isbn, borrow_date, due_date, actual_return_date, renew_count, borrow_status) VALUES
(26, 'R20260005', '9787115428028', '2026-05-15', '2026-06-14', NULL, 0, '借出');
UPDATE book SET available_count = available_count - 1 WHERE isbn = '9787115428028';

-- 王小明 借 深入理解计算机系统 (borrow_id=27)
INSERT INTO borrow (borrow_id, reader_card_no, isbn, borrow_date, due_date, actual_return_date, renew_count, borrow_status) VALUES
(27, 'R20260005', '9787111641247', '2026-05-22', '2026-06-21', NULL, 0, '借出');
UPDATE book SET available_count = available_count - 1 WHERE isbn = '9787111641247';

-- 陈芳 借 数据库系统概论 (borrow_id=28)
INSERT INTO borrow (borrow_id, reader_card_no, isbn, borrow_date, due_date, actual_return_date, renew_count, borrow_status) VALUES
(28, 'R20260006', '9787302423287', '2026-05-10', '2026-06-09', NULL, 0, '借出');
UPDATE book SET available_count = available_count - 1 WHERE isbn = '9787302423287';

-- 陈芳 借 Vue前端项目实践 第4版 (borrow_id=29)
INSERT INTO borrow (borrow_id, reader_card_no, isbn, borrow_date, due_date, actual_return_date, renew_count, borrow_status) VALUES
(29, 'R20260006', '9787000000004', '2026-05-25', '2026-06-24', NULL, 0, '借出');
UPDATE book SET available_count = available_count - 1 WHERE isbn = '9787000000004';

-- 孙丽 借 市场营销学 第14版 (borrow_id=30)
INSERT INTO borrow (borrow_id, reader_card_no, isbn, borrow_date, due_date, actual_return_date, renew_count, borrow_status) VALUES
(30, 'R20260008', '9787000000014', '2026-05-30', '2026-06-29', NULL, 0, '借出');
UPDATE book SET available_count = available_count - 1 WHERE isbn = '9787000000014';

-- 刘教授 借 数据库系统概论 (borrow_id=31)，教师60天
INSERT INTO borrow (borrow_id, reader_card_no, isbn, borrow_date, due_date, actual_return_date, renew_count, borrow_status) VALUES
(31, 'R20260007', '9787302423287', '2026-05-01', '2026-06-30', NULL, 0, '借出');
UPDATE book SET available_count = available_count - 1 WHERE isbn = '9787302423287';

-- 刘教授 借 大数据技术基础 第9版 (borrow_id=32)
INSERT INTO borrow (borrow_id, reader_card_no, isbn, borrow_date, due_date, actual_return_date, renew_count, borrow_status) VALUES
(32, 'R20260007', '9787000000009', '2026-05-10', '2026-07-09', NULL, 0, '借出');
UPDATE book SET available_count = available_count - 1 WHERE isbn = '9787000000009';

-- 刘教授 借 现代文学作品选读 第10版 (borrow_id=33)
INSERT INTO borrow (borrow_id, reader_card_no, isbn, borrow_date, due_date, actual_return_date, renew_count, borrow_status) VALUES
(33, 'R20260007', '9787000000010', '2026-05-20', '2026-07-19', NULL, 0, '借出');
UPDATE book SET available_count = available_count - 1 WHERE isbn = '9787000000010';

-- ========================================
-- 四、罚款记录
-- 逾期归还时自动计算：逾期天数 * 0.10 元/天
-- ========================================

-- 张三 逾期11天 (borrow_id=3)：11 * 0.10 = 1.10，已缴
INSERT INTO fine (fine_id, borrow_id, overdue_days, fine_amount, paid_amount, payment_status, paid_date, payment_method, collector_user_id) VALUES
(1, 3, 11, 1.10, 1.20, '已缴', '2026-04-21', '微信', 2);

-- 李四 逾期11天 (borrow_id=5)：11 * 0.10 = 1.10，未缴
INSERT INTO fine (fine_id, borrow_id, overdue_days, fine_amount, paid_amount, payment_status, paid_date, payment_method, collector_user_id) VALUES
(2, 5, 11, 1.10, 0.00, '未缴', NULL, NULL, NULL);

-- 王老师 逾期15天 (borrow_id=7)：15 * 0.10 = 1.50，未缴
INSERT INTO fine (fine_id, borrow_id, overdue_days, fine_amount, paid_amount, payment_status, paid_date, payment_method, collector_user_id) VALUES
(3, 7, 15, 1.50, 0.00, '未缴', NULL, NULL, NULL);

-- 陈芳 逾期5天 (borrow_id=11)：5 * 0.10 = 0.50，已缴
INSERT INTO fine (fine_id, borrow_id, overdue_days, fine_amount, paid_amount, payment_status, paid_date, payment_method, collector_user_id) VALUES
(4, 11, 5, 0.50, 0.50, '已缴', '2026-05-16', '校园卡', 2);

-- 刘教授 逾期18天 (borrow_id=13)：18 * 0.10 = 1.80，已缴
INSERT INTO fine (fine_id, borrow_id, overdue_days, fine_amount, paid_amount, payment_status, paid_date, payment_method, collector_user_id) VALUES
(5, 13, 18, 1.80, 2.00, '已缴', '2026-04-21', '支付宝', 2);

-- ========================================
-- 五、图书剔旧记录
-- ========================================

-- 剔旧：高校创新创业教程 第20版，破损
INSERT INTO disposal (disposal_id, isbn, disposal_count, disposal_reason, operator_user_id, disposal_date) VALUES
(1, '9787000000020', 2, '书页严重破损，多次修补无效', 2, '2026-04-15');
UPDATE book SET collection_count = collection_count - 2, available_count = available_count - 2, book_status = CASE WHEN collection_count - 2 = 0 THEN '剔旧' ELSE book_status END WHERE isbn = '9787000000020';

-- 剔旧：电路分析基础 第17版，内容过时
INSERT INTO disposal (disposal_id, isbn, disposal_count, disposal_reason, operator_user_id, disposal_date) VALUES
(2, '9787000000017', 1, '旧版教材内容过时，已被新版替代', 2, '2026-05-10');
UPDATE book SET collection_count = collection_count - 1, available_count = available_count - 1, book_status = CASE WHEN collection_count - 1 = 0 THEN '剔旧' ELSE book_status END WHERE isbn = '9787000000017';

-- 剔旧：工程数学 第19版，借阅量极低
INSERT INTO disposal (disposal_id, isbn, disposal_count, disposal_reason, operator_user_id, disposal_date) VALUES
(3, '9787000000019', 1, '连续3年无借阅记录，优化馆藏', 2, '2026-05-20');
UPDATE book SET collection_count = collection_count - 1, available_count = available_count - 1, book_status = CASE WHEN collection_count - 1 = 0 THEN '剔旧' ELSE book_status END WHERE isbn = '9787000000019';

-- ========================================
-- 六、操作日志（补充）
-- ========================================
INSERT INTO audit_log (operator_user_id, operation_type, ip_address, operation_summary) VALUES
(2, '借书',   '127.0.0.1', '读者 R20260001 借阅 ISBN 9787302423287，应还日期 2026-02-14'),
(2, '还书',   '127.0.0.1', '借阅编号 1 已归还；逾期天数 0'),
(2, '借书',   '127.0.0.1', '读者 R20260001 借阅 ISBN 9787115428028，应还日期 2026-03-22'),
(2, '续借',   '127.0.0.1', '借阅编号 2 续借 30 天'),
(2, '还书',   '127.0.0.1', '借阅编号 2 已归还；逾期天数 0'),
(2, '借书',   '127.0.0.1', '读者 R20260001 借阅 ISBN 9787111641247，应还日期 2026-04-09'),
(2, '还书',   '127.0.0.1', '借阅编号 3 已归还；逾期天数 11'),
(2, '借书',   '127.0.0.1', '读者 R20260002 借阅 ISBN 9787302423287，应还日期 2026-03-03'),
(2, '还书',   '127.0.0.1', '借阅编号 4 已归还；逾期天数 0'),
(2, '借书',   '127.0.0.1', '读者 R20260002 借阅 ISBN 9787020002207，应还日期 2026-04-14'),
(2, '还书',   '127.0.0.1', '借阅编号 5 已归还；逾期天数 11'),
(2, '借书',   '127.0.0.1', '读者 R20260003 借阅 ISBN 9787111558422，应还日期 2026-03-20'),
(2, '还书',   '127.0.0.1', '借阅编号 6 已归还；逾期天数 0'),
(2, '借书',   '127.0.0.1', '读者 R20260003 借阅 ISBN 9787302423287，应还日期 2026-04-16'),
(2, '还书',   '127.0.0.1', '借阅编号 7 已归还；逾期天数 15'),
(2, '借书',   '127.0.0.1', '读者 R20260003 借阅 ISBN 9787000000006，应还日期 2026-04-30'),
(2, '还书',   '127.0.0.1', '借阅编号 8 已归还；逾期天数 0'),
(2, '借书',   '127.0.0.1', '读者 R20260004 借阅 ISBN 9787115428028，应还日期 2026-03-21'),
(2, '还书',   '127.0.0.1', '借阅编号 9 已归还；逾期天数 0'),
(2, '借书',   '127.0.0.1', '读者 R20260005 借阅 ISBN 9787000000001，应还日期 2026-05-01'),
(2, '还书',   '127.0.0.1', '借阅编号 10 已归还；逾期天数 0'),
(2, '借书',   '127.0.0.1', '读者 R20260006 借阅 ISBN 9787000000003，应还日期 2026-05-10'),
(2, '还书',   '127.0.0.1', '借阅编号 11 已归还；逾期天数 5'),
(2, '借书',   '127.0.0.1', '读者 R20260008 借阅 ISBN 9787000000013，应还日期 2026-05-15'),
(2, '还书',   '127.0.0.1', '借阅编号 12 已归还；逾期天数 0'),
(2, '借书',   '127.0.0.1', '读者 R20260007 借阅 ISBN 9787000000008，应还日期 2026-04-02'),
(2, '还书',   '127.0.0.1', '借阅编号 13 已归还；逾期天数 18'),

-- 当前借出
(2, '借书',   '127.0.0.1', '读者 R20260001 借阅 ISBN 9787020002207，应还日期 2026-06-09'),
(2, '借书',   '127.0.0.1', '读者 R20260001 借阅 ISBN 9787000000011，应还日期 2026-06-19'),
(2, '借书',   '127.0.0.1', '读者 R20260001 借阅 ISBN 9787000000012，应还日期 2026-06-24'),
(2, '借书',   '127.0.0.1', '读者 R20260002 借阅 ISBN 9787115428028，应还日期 2026-05-15'),
(2, '借书',   '127.0.0.1', '读者 R20260002 借阅 ISBN 9787111641247，应还日期 2026-05-31'),
(2, '借书',   '127.0.0.1', '读者 R20260002 借阅 ISBN 9787000000016，应还日期 2026-06-19'),
(2, '借书',   '127.0.0.1', '读者 R20260003 借阅 ISBN 9787000000021，应还日期 2026-05-31'),
(2, '借书',   '127.0.0.1', '读者 R20260003 借阅 ISBN 9787000000026，应还日期 2026-06-30'),
(2, '借书',   '127.0.0.1', '读者 R20260003 借阅 ISBN 9787000000031，应还日期 2026-07-14'),
(2, '借书',   '127.0.0.1', '读者 R20260003 借阅 ISBN 9787000000005，应还日期 2026-07-19'),
(2, '借书',   '127.0.0.1', '读者 R20260004 借阅 ISBN 9787020002207，应还日期 2026-06-14'),
(2, '借书',   '127.0.0.1', '读者 R20260004 借阅 ISBN 9787000000007，应还日期 2026-06-17'),
(2, '借书',   '127.0.0.1', '读者 R20260005 借阅 ISBN 9787115428028，应还日期 2026-06-14'),
(2, '借书',   '127.0.0.1', '读者 R20260005 借阅 ISBN 9787111641247，应还日期 2026-06-21'),
(2, '借书',   '127.0.0.1', '读者 R20260006 借阅 ISBN 9787302423287，应还日期 2026-06-09'),
(2, '借书',   '127.0.0.1', '读者 R20260006 借阅 ISBN 9787000000004，应还日期 2026-06-24'),
(2, '借书',   '127.0.0.1', '读者 R20260008 借阅 ISBN 9787000000014，应还日期 2026-06-29'),
(2, '借书',   '127.0.0.1', '读者 R20260007 借阅 ISBN 9787302423287，应还日期 2026-06-30'),
(2, '借书',   '127.0.0.1', '读者 R20260007 借阅 ISBN 9787000000009，应还日期 2026-07-09'),
(2, '借书',   '127.0.0.1', '读者 R20260007 借阅 ISBN 9787000000010，应还日期 2026-07-19'),

-- 罚款收缴
(2, '罚款收缴', '127.0.0.1', '罚款编号 1 已缴纳，金额 1.20 元'),
(2, '罚款收缴', '127.0.0.1', '罚款编号 4 已缴纳，金额 0.50 元'),
(2, '罚款收缴', '127.0.0.1', '罚款编号 5 已缴纳，金额 2.00 元'),

-- 图书剔旧
(2, '图书剔旧', '127.0.0.1', 'ISBN 9787000000020 剔旧 2 册，原因：书页严重破损，多次修补无效'),
(2, '图书剔旧', '127.0.0.1', 'ISBN 9787000000017 剔旧 1 册，原因：旧版教材内容过时，已被新版替代'),
(2, '图书剔旧', '127.0.0.1', 'ISBN 9787000000019 剔旧 1 册，原因：连续3年无借阅记录，优化馆藏'),

-- 读者办证
(2, '读者办证', '127.0.0.1', '新增读者 R20260005 王小明'),
(2, '读者办证', '127.0.0.1', '新增读者 R20260006 陈芳'),
(2, '读者办证', '127.0.0.1', '新增读者 R20260007 刘教授'),
(2, '读者办证', '127.0.0.1', '新增读者 R20260008 孙丽');
