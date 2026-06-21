-- 常用查询与存储过程调用示例
-- 请先执行 schema.sql 和 seed.sql。

SET NAMES utf8mb4;
USE university_library;

-- 五、常用查询 SQL

-- 1. 查询图书库存。
SELECT
  b.isbn AS ISBN,
  b.title AS 书名,
  b.author AS 作者,
  GROUP_CONCAT(DISTINCT p.publisher_name ORDER BY p.publisher_name SEPARATOR '、') AS 出版社,
  GROUP_CONCAT(DISTINCT c.category_name ORDER BY c.category_name SEPARATOR '、') AS 类别,
  b.collection_count AS 馆藏数量,
  b.available_count AS 可借数量,
  b.book_status AS 图书状态,
  CONCAT(l.area_name, '-', l.shelf_no, '-', COALESCE(l.layer_desc, '')) AS 馆藏位置
FROM book b
LEFT JOIN book_publisher bp ON bp.isbn = b.isbn
LEFT JOIN publisher p ON p.publisher_id = bp.publisher_id
LEFT JOIN book_category bc ON bc.isbn = b.isbn
LEFT JOIN category c ON c.category_id = bc.category_id
JOIN location l ON l.location_id = b.location_id
GROUP BY
  b.isbn, b.title, b.author, b.collection_count,
  b.available_count, b.book_status,
  l.area_name, l.shelf_no, l.layer_desc
ORDER BY b.title;

-- 2. 查询当前未还图书。
SELECT
  br.borrow_id AS 借阅编号,
  br.reader_card_no AS 借书证号,
  r.reader_name AS 读者姓名,
  br.isbn AS ISBN,
  b.title AS 书名,
  br.borrow_date AS 借阅日期,
  br.due_date AS 应还日期,
  br.renew_count AS 续借次数
FROM borrow br
JOIN reader r ON r.reader_card_no = br.reader_card_no
JOIN book b ON b.isbn = br.isbn
WHERE br.borrow_status = '借出'
ORDER BY br.due_date;

-- 3. 查询超期未还图书。
SELECT
  br.borrow_id AS 借阅编号,
  br.reader_card_no AS 借书证号,
  r.reader_name AS 读者姓名,
  br.isbn AS ISBN,
  b.title AS 书名,
  br.due_date AS 应还日期,
  DATEDIFF(CURDATE(), br.due_date) AS 超期天数
FROM borrow br
JOIN reader r ON r.reader_card_no = br.reader_card_no
JOIN book b ON b.isbn = br.isbn
WHERE br.borrow_status = '借出'
  AND br.due_date < CURDATE()
ORDER BY 超期天数 DESC;

-- 4. 按读者查询借阅记录。
SET @query_reader_card_no = 'R20260001';
SELECT
  br.borrow_id AS 借阅编号,
  br.reader_card_no AS 借书证号,
  r.reader_name AS 读者姓名,
  br.isbn AS ISBN,
  b.title AS 书名,
  br.borrow_date AS 借阅日期,
  br.due_date AS 应还日期,
  br.actual_return_date AS 实际归还日期,
  br.renew_count AS 续借次数,
  br.borrow_status AS 借阅状态
FROM borrow br
JOIN reader r ON r.reader_card_no = br.reader_card_no
JOIN book b ON b.isbn = br.isbn
WHERE br.reader_card_no = @query_reader_card_no
ORDER BY br.borrow_date DESC, br.borrow_id DESC;

-- 5. 按书号查询借阅历史。
SET @query_isbn = '9787302423287';
SELECT
  br.borrow_id AS 借阅编号,
  br.isbn AS ISBN,
  b.title AS 书名,
  br.reader_card_no AS 借书证号,
  r.reader_name AS 读者姓名,
  br.borrow_date AS 借阅日期,
  br.due_date AS 应还日期,
  br.actual_return_date AS 实际归还日期,
  br.borrow_status AS 借阅状态
FROM borrow br
JOIN book b ON b.isbn = br.isbn
JOIN reader r ON r.reader_card_no = br.reader_card_no
WHERE br.isbn = @query_isbn
ORDER BY br.borrow_date DESC, br.borrow_id DESC;

-- 6. 按类别统计借阅总次数和当前被借数量。
SELECT
  c.category_id AS 类别编号,
  c.category_name AS 类别名称,
  COUNT(br.borrow_id) AS 借阅总次数,
  SUM(CASE WHEN br.borrow_status = '借出' THEN 1 ELSE 0 END) AS 当前被借数量
FROM category c
LEFT JOIN book_category bc ON bc.category_id = c.category_id
LEFT JOIN book b ON b.isbn = bc.isbn
LEFT JOIN borrow br ON br.isbn = b.isbn
GROUP BY c.category_id, c.category_name
ORDER BY 借阅总次数 DESC;

-- 7. 按读者统计借阅总次数、当前借书数量、累计罚款金额。
SELECT
  r.reader_card_no AS 借书证号,
  r.reader_name AS 读者姓名,
  r.department AS 单位,
  COUNT(DISTINCT br.borrow_id) AS 借阅总次数,
  SUM(CASE WHEN br.borrow_status = '借出' THEN 1 ELSE 0 END) AS 当前借书数量,
  COALESCE(SUM(f.fine_amount), 0.00) AS 累计罚款金额
FROM reader r
LEFT JOIN borrow br ON br.reader_card_no = r.reader_card_no
LEFT JOIN fine f ON f.borrow_id = br.borrow_id
GROUP BY r.reader_card_no, r.reader_name, r.department
ORDER BY 借阅总次数 DESC;

-- 8. 按单位统计总借阅次数。
SELECT
  r.department AS 单位,
  COUNT(br.borrow_id) AS 总借阅次数
FROM reader r
LEFT JOIN borrow br ON br.reader_card_no = r.reader_card_no
GROUP BY r.department
ORDER BY 总借阅次数 DESC;

-- 六、事务过程调用示例，可按需取消注释执行。
-- CALL sp_borrow_book('R20260001', '9787302423287', 2, '127.0.0.1');
-- CALL sp_renew_borrow(1, 2, '127.0.0.1');
-- CALL sp_return_book(1, 2, '127.0.0.1', CURDATE());
-- CALL sp_pay_fine(1, 10.00, '校园卡', 2, '127.0.0.1');
-- CALL sp_dispose_book('9787111558422', 1, '旧版教材更新', 2, '127.0.0.1');
