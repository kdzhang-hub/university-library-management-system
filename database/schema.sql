/*
  高校图书借阅管理系统数据库结构
  适用：MySQL 8.0.16+
  本文件只创建数据库对象，不插入演示业务数据，也不会删除现有数据库。
*/

SET NAMES utf8mb4;
SET time_zone = '+08:00';

CREATE DATABASE IF NOT EXISTS university_library
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_0900_ai_ci;
USE university_library;

/*
  一、数据库整体设计说明
  本系统围绕“图书馆藏、读者、借阅、罚款、权限、审计”六个核心主题建模。
  基础资料表包括出版社、图书类别、馆藏位置、读者类型、系统参数。
  业务主表包括图书、读者、借阅记录、罚款记录、剔旧/报废记录。
  安全审计表包括用户、角色、操作日志。

  关键一致性规则：
  - book.available_count 由借书、还书、剔旧存储过程维护，并通过 CHECK 限制范围。
  - borrow 使用生成列 active_borrow_key + 唯一索引，限制同一读者不能同时借同一 ISBN 且未归还。
  - 还书时若逾期，由还书存储过程自动生成罚款记录。
  - 借书、还书、续借、罚款收缴、图书剔旧均使用事务型存储过程。
  - 删除图书、删除/注销读者通过触发器检查未还图书和未缴罚款。

  二、E-R 关系说明
  - publisher N -- M book：出版社与图书通过 book_publisher 表转换为多对多关系。
  - category N -- M book：图书类别与图书通过 book_category 表转换为多对多关系。
  - location 1 -- N book：一个馆藏位置可放置多种图书。
  - reader_type 1 -- N reader：一种读者类型可对应多个读者。
  - reader 1 -- N borrow：一个读者可产生多条借阅记录。
  - book 1 -- N borrow：一本 ISBN 图书可产生多条历史借阅记录。
  - borrow 1 -- 0/1 fine：一条借阅记录最多对应一条罚款记录。
  - role 1 -- N user：一个角色可分配给多个用户。
  - reader 1 -- 0/1 user：读者可关联一个登录用户。
  - user 1 -- N audit_log / disposal / fine：用户可执行操作、剔旧和收款。
*/

-- 出版社表：维护出版社基础资料。
CREATE TABLE publisher (
  publisher_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '出版社编号，主键',
  publisher_name VARCHAR(100) NOT NULL COMMENT '出版社名称',
  order_no VARCHAR(50) NULL COMMENT '订书编号',
  phone VARCHAR(30) NULL COMMENT '联系电话',
  postal_code VARCHAR(10) NULL COMMENT '邮政编码',
  address VARCHAR(255) NULL COMMENT '出版社地址',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (publisher_id),
  UNIQUE KEY uk_publisher_name (publisher_name),
  KEY idx_publisher_order_no (order_no)
) ENGINE=InnoDB COMMENT='出版社表';

-- 图书类别表：维护图书分类及默认借阅天数。
CREATE TABLE category (
  category_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '类别编号，主键',
  category_name VARCHAR(80) NOT NULL COMMENT '类别名称',
  default_borrow_days INT NOT NULL DEFAULT 30 COMMENT '该类别默认借阅天数',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (category_id),
  UNIQUE KEY uk_category_name (category_name),
  CONSTRAINT chk_category_default_days CHECK (default_borrow_days > 0)
) ENGINE=InnoDB COMMENT='图书类别表';

-- 书架位置表：维护馆藏区域、书架和层位。
CREATE TABLE location (
  location_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '位置编号，主键',
  area_name VARCHAR(80) NOT NULL COMMENT '馆藏区域，例如一楼社科区',
  shelf_no VARCHAR(50) NOT NULL COMMENT '书架号',
  layer_desc VARCHAR(100) NULL COMMENT '层位说明',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (location_id),
  UNIQUE KEY uk_location_area_shelf_layer (area_name, shelf_no, layer_desc)
) ENGINE=InnoDB COMMENT='书架位置表';

-- 读者类型表：定义不同读者的借阅上限、周期和有效年限。
CREATE TABLE reader_type (
  reader_type_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '类型编号，主键',
  type_name VARCHAR(50) NOT NULL COMMENT '类型名称，例如学生、教师、校外读者',
  max_borrow_count INT NOT NULL COMMENT '借阅上限，最多可同时借阅册数',
  borrow_days INT NOT NULL COMMENT '借阅周期，单位：天',
  valid_years INT NOT NULL COMMENT '借书证有效年限',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (reader_type_id),
  UNIQUE KEY uk_reader_type_name (type_name),
  CONSTRAINT chk_reader_type_max_count CHECK (max_borrow_count > 0),
  CONSTRAINT chk_reader_type_borrow_days CHECK (borrow_days > 0),
  CONSTRAINT chk_reader_type_valid_years CHECK (valid_years > 0)
) ENGINE=InnoDB COMMENT='读者类型表';

-- 角色表：定义系统管理员、图书管理员、读者等角色及权限列表。
CREATE TABLE role (
  role_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '角色编号，主键',
  role_name VARCHAR(50) NOT NULL COMMENT '角色名称',
  permission_list JSON NOT NULL COMMENT '权限列表，JSON 数组',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (role_id),
  UNIQUE KEY uk_role_name (role_name),
  CONSTRAINT chk_role_permission_json CHECK (JSON_VALID(permission_list))
) ENGINE=InnoDB COMMENT='角色表';

-- 图书表：以 ISBN 作为馆藏图书品种主键，维护图书自身信息、馆藏数量和可借数量。
CREATE TABLE book (
  isbn VARCHAR(20) NOT NULL COMMENT 'ISBN，图书唯一标识',
  title VARCHAR(200) NOT NULL COMMENT '书名',
  author VARCHAR(120) NOT NULL COMMENT '作者',
  price DECIMAL(10,2) NOT NULL COMMENT '单价',
  publish_date DATE NULL COMMENT '出版日期',
  collection_count INT NOT NULL DEFAULT 0 COMMENT '馆藏数量',
  available_count INT NOT NULL DEFAULT 0 COMMENT '可借数量',
  location_id BIGINT UNSIGNED NOT NULL COMMENT '位置编号，外键',
  book_status ENUM('正常','剔旧') NOT NULL DEFAULT '正常' COMMENT '图书状态：正常、剔旧',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (isbn),
  KEY idx_book_title (title),
  KEY idx_book_author (author),
  KEY idx_book_location (location_id),
  KEY idx_book_status (book_status),
  CONSTRAINT fk_book_location
    FOREIGN KEY (location_id) REFERENCES location (location_id)
    ON UPDATE CASCADE ON DELETE RESTRICT,
  CONSTRAINT chk_book_price CHECK (price >= 0),
  CONSTRAINT chk_book_collection_count CHECK (collection_count >= 0),
  CONSTRAINT chk_book_available_count CHECK (available_count >= 0 AND available_count <= collection_count)
) ENGINE=InnoDB COMMENT='图书表';

-- 图书出版社关联表：将图书与出版社的 N:M 联系转换为关系表。
CREATE TABLE book_publisher (
  isbn VARCHAR(20) NOT NULL COMMENT 'ISBN，外键',
  publisher_id BIGINT UNSIGNED NOT NULL COMMENT '出版社编号，外键',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (isbn, publisher_id),
  KEY idx_book_publisher_isbn (isbn),
  KEY idx_book_publisher_publisher (publisher_id),
  CONSTRAINT fk_book_publisher_book
    FOREIGN KEY (isbn) REFERENCES book (isbn)
    ON UPDATE CASCADE ON DELETE CASCADE,
  CONSTRAINT fk_book_publisher_publisher
    FOREIGN KEY (publisher_id) REFERENCES publisher (publisher_id)
    ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB COMMENT='图书出版社关联表';

-- 图书类别关联表：将图书与类别的 N:M 联系转换为关系表。
CREATE TABLE book_category (
  isbn VARCHAR(20) NOT NULL COMMENT 'ISBN，外键',
  category_id BIGINT UNSIGNED NOT NULL COMMENT '类别编号，外键',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (isbn, category_id),
  KEY idx_book_category_isbn (isbn),
  KEY idx_book_category_category (category_id),
  CONSTRAINT fk_book_category_book
    FOREIGN KEY (isbn) REFERENCES book (isbn)
    ON UPDATE CASCADE ON DELETE CASCADE,
  CONSTRAINT fk_book_category_category
    FOREIGN KEY (category_id) REFERENCES category (category_id)
    ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB COMMENT='图书类别关联表';

-- 读者表：维护借书证、身份信息、读者类型和读者状态。
CREATE TABLE reader (
  reader_card_no VARCHAR(30) NOT NULL COMMENT '借书证号，主键且唯一',
  reader_name VARCHAR(80) NOT NULL COMMENT '姓名',
  gender ENUM('男','女','其他') NOT NULL COMMENT '性别',
  department VARCHAR(120) NOT NULL COMMENT '单位、院系或部门',
  phone VARCHAR(30) NULL COMMENT '联系电话',
  id_card_no VARCHAR(30) NOT NULL COMMENT '身份证号，唯一',
  reader_type_id BIGINT UNSIGNED NOT NULL COMMENT '读者类型编号，外键',
  issue_date DATE NOT NULL COMMENT '办证日期',
  expire_date DATE NOT NULL COMMENT '有效期',
  reader_status ENUM('正常','挂失','注销') NOT NULL DEFAULT '正常' COMMENT '状态：正常、挂失、注销',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (reader_card_no),
  UNIQUE KEY uk_reader_id_card_no (id_card_no),
  KEY idx_reader_name (reader_name),
  KEY idx_reader_department (department),
  KEY idx_reader_type (reader_type_id),
  KEY idx_reader_status (reader_status),
  CONSTRAINT fk_reader_reader_type
    FOREIGN KEY (reader_type_id) REFERENCES reader_type (reader_type_id)
    ON UPDATE CASCADE ON DELETE RESTRICT,
  CONSTRAINT chk_reader_valid_period CHECK (expire_date >= issue_date)
) ENGINE=InnoDB COMMENT='读者表';

-- 用户表：维护登录账户，密码字段只保存哈希值，不保存明文密码。
CREATE TABLE `user` (
  user_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '用户编号，主键',
  username VARCHAR(60) NOT NULL COMMENT '用户名，唯一',
  password_hash VARCHAR(255) NOT NULL COMMENT '密码哈希，禁止保存明文密码',
  linked_reader_card_no VARCHAR(30) NULL COMMENT '关联借书证号，读者账户使用',
  role_id BIGINT UNSIGNED NOT NULL COMMENT '角色编号，外键',
  account_status ENUM('正常','锁定','禁用') NOT NULL DEFAULT '正常' COMMENT '账户状态：正常、锁定、禁用',
  login_failed_count INT NOT NULL DEFAULT 0 COMMENT '登录失败次数',
  locked_until DATETIME NULL COMMENT '锁定到期时间',
  must_change_password BOOLEAN NOT NULL DEFAULT FALSE COMMENT '是否必须在下次登录时修改密码',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (user_id),
  UNIQUE KEY uk_user_username (username),
  UNIQUE KEY uk_user_linked_reader (linked_reader_card_no),
  KEY idx_user_role (role_id),
  KEY idx_user_locked_until (locked_until),
  KEY idx_user_account_status (account_status),
  CONSTRAINT fk_user_reader
    FOREIGN KEY (linked_reader_card_no) REFERENCES reader (reader_card_no)
    ON UPDATE CASCADE ON DELETE SET NULL,
  CONSTRAINT fk_user_role
    FOREIGN KEY (role_id) REFERENCES role (role_id)
    ON UPDATE CASCADE ON DELETE RESTRICT,
  CONSTRAINT chk_user_login_failed_count CHECK (login_failed_count >= 0),
  CONSTRAINT chk_user_password_hash_not_plain CHECK (CHAR_LENGTH(password_hash) >= 32)
) ENGINE=InnoDB COMMENT='用户表';

-- 借阅记录表：记录借书、还书、续借过程；未填写实际归还日期表示未还。
CREATE TABLE borrow (
  borrow_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '借阅编号，主键',
  reader_card_no VARCHAR(30) NOT NULL COMMENT '借书证号，外键',
  isbn VARCHAR(20) NOT NULL COMMENT 'ISBN，外键',
  borrow_date DATE NOT NULL COMMENT '借阅日期',
  due_date DATE NOT NULL COMMENT '应还日期',
  actual_return_date DATE NULL COMMENT '实际归还日期，NULL 表示未还',
  renew_count TINYINT NOT NULL DEFAULT 0 COMMENT '续借次数，只能为 0 或 1',
  borrow_status ENUM('借出','已归还') NOT NULL DEFAULT '借出' COMMENT '借阅状态：借出、已归还',
  active_borrow_key VARCHAR(80)
    GENERATED ALWAYS AS (
      CASE
        WHEN actual_return_date IS NULL AND borrow_status = '借出'
        THEN CONCAT(reader_card_no, '#', isbn)
        ELSE NULL
      END
    ) STORED COMMENT '未还借阅唯一键，限制同一读者同时借同一 ISBN',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (borrow_id),
  UNIQUE KEY uk_borrow_active_reader_book (active_borrow_key),
  KEY idx_borrow_reader (reader_card_no),
  KEY idx_borrow_reader_status (reader_card_no, borrow_status),
  KEY idx_borrow_isbn (isbn),
  KEY idx_borrow_due_status (due_date, borrow_status),
  KEY idx_borrow_status (borrow_status),
  CONSTRAINT fk_borrow_reader
    FOREIGN KEY (reader_card_no) REFERENCES reader (reader_card_no)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  CONSTRAINT fk_borrow_book
    FOREIGN KEY (isbn) REFERENCES book (isbn)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  CONSTRAINT chk_borrow_due_date CHECK (due_date >= borrow_date),
  CONSTRAINT chk_borrow_renew_count CHECK (renew_count IN (0, 1)),
  CONSTRAINT chk_borrow_status_return_date CHECK (
    (borrow_status = '借出' AND actual_return_date IS NULL)
    OR
    (borrow_status = '已归还' AND actual_return_date IS NOT NULL)
  )
) ENGINE=InnoDB COMMENT='借阅记录表';

-- 罚款表：一条借阅记录最多对应一条罚款记录。
CREATE TABLE fine (
  fine_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '罚款编号，主键',
  borrow_id BIGINT UNSIGNED NOT NULL COMMENT '借阅编号，唯一外键',
  overdue_days INT NOT NULL COMMENT '逾期天数',
  fine_amount DECIMAL(10,2) NOT NULL COMMENT '罚款金额',
  paid_amount DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '缴纳金额',
  payment_status ENUM('未缴','已缴') NOT NULL DEFAULT '未缴' COMMENT '缴纳状态：未缴、已缴',
  paid_date DATE NULL COMMENT '缴纳日期',
  payment_method ENUM('现金','校园卡','微信','支付宝','银行卡') NULL COMMENT '缴费方式',
  collector_user_id BIGINT UNSIGNED NULL COMMENT '收款人用户编号',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (fine_id),
  UNIQUE KEY uk_fine_borrow (borrow_id),
  KEY idx_fine_status (payment_status),
  KEY idx_fine_collector (collector_user_id),
  CONSTRAINT fk_fine_borrow
    FOREIGN KEY (borrow_id) REFERENCES borrow (borrow_id)
    ON UPDATE CASCADE ON DELETE RESTRICT,
  CONSTRAINT fk_fine_collector
    FOREIGN KEY (collector_user_id) REFERENCES `user` (user_id)
    ON UPDATE CASCADE ON DELETE SET NULL,
  CONSTRAINT chk_fine_overdue_days CHECK (overdue_days > 0),
  CONSTRAINT chk_fine_amount CHECK (fine_amount >= 0 AND paid_amount >= 0),
  CONSTRAINT chk_fine_payment_status CHECK (
    (payment_status = '未缴' AND paid_amount = 0 AND paid_date IS NULL)
    OR
    (payment_status = '已缴' AND paid_amount >= fine_amount AND paid_date IS NOT NULL)
  )
) ENGINE=InnoDB COMMENT='罚款表';

-- 操作日志表：记录借书、还书、续借、图书入库、剔旧、读者状态变更、罚款收缴、权限变更等操作。
CREATE TABLE audit_log (
  log_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '日志编号，主键',
  operator_user_id BIGINT UNSIGNED NULL COMMENT '操作人用户编号',
  operation_type ENUM(
    '借书','还书','续借','图书入库','图书剔旧','读者办证',
    '挂失','解挂','注销','罚款收缴','权限变更','登录','其他',
    '出版社维护','类别维护','位置维护','读者类型维护',
    '读者信息修改','系统参数修改','用户注册','用户登出','密码修改'
  ) NOT NULL COMMENT '操作类型（v1 扩展：新增 8 种）',
  operation_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
  ip_address VARCHAR(45) NULL COMMENT 'IP 地址，兼容 IPv4/IPv6',
  operation_summary VARCHAR(500) NOT NULL COMMENT '操作内容摘要',
  PRIMARY KEY (log_id),
  KEY idx_audit_operator (operator_user_id),
  KEY idx_audit_type_time (operation_type, operation_time),
  KEY idx_audit_operation_time (operation_time),
  CONSTRAINT fk_audit_operator
    FOREIGN KEY (operator_user_id) REFERENCES `user` (user_id)
    ON UPDATE CASCADE ON DELETE SET NULL
) ENGINE=InnoDB COMMENT='操作日志表';

-- 图书剔旧/报废记录表：记录图书剔旧或报废业务。
CREATE TABLE disposal (
  disposal_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '报废编号，主键',
  isbn VARCHAR(20) NOT NULL COMMENT 'ISBN，外键',
  disposal_count INT NOT NULL COMMENT '报废册数',
  disposal_reason VARCHAR(255) NOT NULL COMMENT '报废原因',
  operator_user_id BIGINT UNSIGNED NULL COMMENT '操作人用户编号',
  disposal_date DATE NOT NULL COMMENT '报废日期',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (disposal_id),
  KEY idx_disposal_isbn (isbn),
  KEY idx_disposal_operator (operator_user_id),
  KEY idx_disposal_date (disposal_date),
  CONSTRAINT fk_disposal_book
    FOREIGN KEY (isbn) REFERENCES book (isbn)
    ON UPDATE CASCADE ON DELETE RESTRICT,
  CONSTRAINT fk_disposal_operator
    FOREIGN KEY (operator_user_id) REFERENCES `user` (user_id)
    ON UPDATE CASCADE ON DELETE SET NULL,
  CONSTRAINT chk_disposal_count CHECK (disposal_count > 0)
) ENGINE=InnoDB COMMENT='图书剔旧/报废记录表';

-- 系统参数配置表：维护罚款、登录失败、锁定和会话超时等参数。
CREATE TABLE sys_config (
  config_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '参数编号，主键',
  config_name VARCHAR(80) NOT NULL COMMENT '参数名称',
  config_key VARCHAR(80) NOT NULL COMMENT '参数键，唯一',
  config_value VARCHAR(100) NOT NULL COMMENT '参数值',
  config_desc VARCHAR(255) NULL COMMENT '参数说明',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  modified_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
  PRIMARY KEY (config_id),
  UNIQUE KEY uk_sys_config_key (config_key)
) ENGINE=InnoDB COMMENT='系统参数配置表';

DELIMITER $$

-- 删除图书前必须保证没有未还副本。
CREATE TRIGGER trg_book_before_delete
BEFORE DELETE ON book
FOR EACH ROW
BEGIN
  IF OLD.available_count <> OLD.collection_count THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '删除图书失败：存在未归还副本';
  END IF;

  IF EXISTS (
    SELECT 1 FROM borrow
    WHERE isbn = OLD.isbn AND borrow_status = '借出'
    LIMIT 1
  ) THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '删除图书失败：存在未还借阅记录';
  END IF;
END$$

-- 删除读者前必须保证无未还图书、无未缴罚款。
CREATE TRIGGER trg_reader_before_delete
BEFORE DELETE ON reader
FOR EACH ROW
BEGIN
  IF EXISTS (
    SELECT 1 FROM borrow
    WHERE reader_card_no = OLD.reader_card_no
      AND borrow_status = '借出'
    LIMIT 1
  ) THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '删除读者失败：存在未还图书';
  END IF;

  IF EXISTS (
    SELECT 1
    FROM fine f
    JOIN borrow b ON b.borrow_id = f.borrow_id
    WHERE b.reader_card_no = OLD.reader_card_no
      AND f.payment_status = '未缴'
    LIMIT 1
  ) THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '删除读者失败：存在未缴罚款';
  END IF;
END$$

-- 注销读者前必须保证无未还图书、无未缴罚款。
CREATE TRIGGER trg_reader_before_update
BEFORE UPDATE ON reader
FOR EACH ROW
BEGIN
  IF NEW.reader_status = '注销' AND OLD.reader_status <> '注销' THEN
    IF EXISTS (
      SELECT 1 FROM borrow
      WHERE reader_card_no = OLD.reader_card_no
        AND borrow_status = '借出'
      LIMIT 1
    ) THEN
      SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '注销读者失败：存在未还图书';
    END IF;

    IF EXISTS (
      SELECT 1
      FROM fine f
      JOIN borrow b ON b.borrow_id = f.borrow_id
      WHERE b.reader_card_no = OLD.reader_card_no
        AND f.payment_status = '未缴'
      LIMIT 1
    ) THEN
      SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '注销读者失败：存在未缴罚款';
    END IF;
  END IF;
END$$

DELIMITER ;


-- 四、事务型存储过程
DELIMITER $$

-- 借书事务：校验读者状态、超期、未缴罚款、借阅上限、库存，并减少可借数量。
CREATE PROCEDURE sp_borrow_book (
  IN p_reader_card_no VARCHAR(30),
  IN p_isbn VARCHAR(20),
  IN p_operator_user_id BIGINT UNSIGNED,
  IN p_ip_address VARCHAR(45)
)
BEGIN
  DECLARE v_reader_status VARCHAR(10);
  DECLARE v_expire_date DATE;
  DECLARE v_max_borrow_count INT;
  DECLARE v_borrow_days INT;
  DECLARE v_current_borrow_count INT DEFAULT 0;
  DECLARE v_available_count INT;
  DECLARE v_book_status VARCHAR(10);
  DECLARE v_due_date DATE;

  DECLARE EXIT HANDLER FOR SQLEXCEPTION
  BEGIN
    ROLLBACK;
    RESIGNAL;
  END;

  START TRANSACTION;

  SELECT r.reader_status, r.expire_date, rt.max_borrow_count, rt.borrow_days
    INTO v_reader_status, v_expire_date, v_max_borrow_count, v_borrow_days
  FROM reader r
  JOIN reader_type rt ON rt.reader_type_id = r.reader_type_id
  WHERE r.reader_card_no = p_reader_card_no
  FOR UPDATE;

  IF v_reader_status IS NULL THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '借书失败：读者不存在';
  END IF;

  IF v_reader_status <> '正常' THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '借书失败：读者状态不是正常';
  END IF;

  IF v_expire_date < CURDATE() THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '借书失败：读者证已过期';
  END IF;

  IF EXISTS (
    SELECT 1 FROM borrow
    WHERE reader_card_no = p_reader_card_no
      AND borrow_status = '借出'
      AND due_date < CURDATE()
    LIMIT 1
  ) THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '借书失败：存在未还超期图书';
  END IF;

  IF EXISTS (
    SELECT 1
    FROM fine f
    JOIN borrow b ON b.borrow_id = f.borrow_id
    WHERE b.reader_card_no = p_reader_card_no
      AND f.payment_status = '未缴'
    LIMIT 1
  ) THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '借书失败：存在未缴罚款';
  END IF;

  SELECT COUNT(*)
    INTO v_current_borrow_count
  FROM borrow
  WHERE reader_card_no = p_reader_card_no
    AND borrow_status = '借出';

  IF v_current_borrow_count >= v_max_borrow_count THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '借书失败：已达到借阅上限';
  END IF;

  SELECT available_count, book_status
    INTO v_available_count, v_book_status
  FROM book
  WHERE isbn = p_isbn
  FOR UPDATE;

  IF v_book_status IS NULL THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '借书失败：图书不存在';
  END IF;

  IF v_book_status <> '正常' THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '借书失败：图书状态不是正常';
  END IF;

  IF v_available_count <= 0 THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '借书失败：图书无可借库存';
  END IF;

  SET v_due_date = DATE_ADD(CURDATE(), INTERVAL v_borrow_days DAY);

  INSERT INTO borrow (
    reader_card_no, isbn, borrow_date, due_date,
    actual_return_date, renew_count, borrow_status
  ) VALUES (
    p_reader_card_no, p_isbn, CURDATE(), v_due_date,
    NULL, 0, '借出'
  );

  UPDATE book
  SET available_count = available_count - 1
  WHERE isbn = p_isbn;

  INSERT INTO audit_log (operator_user_id, operation_type, ip_address, operation_summary)
  VALUES (
    p_operator_user_id,
    '借书',
    p_ip_address,
    CONCAT('读者 ', p_reader_card_no, ' 借阅 ISBN ', p_isbn, '，应还日期 ', v_due_date)
  );

  COMMIT;
END$$

-- 还书事务：归还图书、增加可借数量；若逾期，按系统参数自动生成罚款。
CREATE PROCEDURE sp_return_book (
  IN p_borrow_id BIGINT UNSIGNED,
  IN p_operator_user_id BIGINT UNSIGNED,
  IN p_ip_address VARCHAR(45),
  IN p_return_date DATE
)
BEGIN
  DECLARE v_reader_card_no VARCHAR(30);
  DECLARE v_isbn VARCHAR(20);
  DECLARE v_due_date DATE;
  DECLARE v_return_date DATE;
  DECLARE v_overdue_days INT DEFAULT 0;
  DECLARE v_daily_fine_rate DECIMAL(10,2) DEFAULT 0.10;
  DECLARE v_fine_amount DECIMAL(10,2) DEFAULT 0.00;

  DECLARE EXIT HANDLER FOR SQLEXCEPTION
  BEGIN
    ROLLBACK;
    RESIGNAL;
  END;

  START TRANSACTION;

  SET v_return_date = COALESCE(p_return_date, CURDATE());

  SELECT reader_card_no, isbn, due_date
    INTO v_reader_card_no, v_isbn, v_due_date
  FROM borrow
  WHERE borrow_id = p_borrow_id
    AND borrow_status = '借出'
  FOR UPDATE;

  IF v_isbn IS NULL THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '还书失败：借阅记录不存在或已归还';
  END IF;

  -- 检查图书是否已被剔旧，防止对已剔旧图书执行还书操作
  IF (SELECT book_status FROM book WHERE isbn = v_isbn) = '剔旧' THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '还书失败：该书已剔旧，请联系管理员';
  END IF;

  UPDATE borrow
  SET actual_return_date = v_return_date,
      borrow_status = '已归还'
  WHERE borrow_id = p_borrow_id;

  UPDATE book
  SET available_count = available_count + 1
  WHERE isbn = v_isbn;

  SET v_overdue_days = GREATEST(DATEDIFF(v_return_date, v_due_date), 0);

  IF v_overdue_days > 0 THEN
    SELECT CAST(config_value AS DECIMAL(10,2))
      INTO v_daily_fine_rate
    FROM sys_config
    WHERE config_key = 'daily_fine_rate';

    SET v_fine_amount = ROUND(v_overdue_days * v_daily_fine_rate, 2);

    INSERT INTO fine (
      borrow_id, overdue_days, fine_amount, paid_amount,
      payment_status, paid_date, payment_method, collector_user_id
    ) VALUES (
      p_borrow_id, v_overdue_days, v_fine_amount, 0.00,
      '未缴', NULL, NULL, NULL
    );
  END IF;

  INSERT INTO audit_log (operator_user_id, operation_type, ip_address, operation_summary)
  VALUES (
    p_operator_user_id,
    '还书',
    p_ip_address,
    CONCAT('借阅编号 ', p_borrow_id, ' 已归还；逾期天数 ', v_overdue_days)
  );

  COMMIT;
END$$

-- 续借事务：读者状态正常、无未缴罚款、当前借阅未逾期且未续借过，才允许续借一次。
CREATE PROCEDURE sp_renew_borrow (
  IN p_borrow_id BIGINT UNSIGNED,
  IN p_operator_user_id BIGINT UNSIGNED,
  IN p_ip_address VARCHAR(45)
)
BEGIN
  DECLARE v_reader_card_no VARCHAR(30);
  DECLARE v_reader_status VARCHAR(10);
  DECLARE v_expire_date DATE;
  DECLARE v_due_date DATE;
  DECLARE v_renew_count TINYINT;
  DECLARE v_borrow_days INT;

  DECLARE EXIT HANDLER FOR SQLEXCEPTION
  BEGIN
    ROLLBACK;
    RESIGNAL;
  END;

  START TRANSACTION;

  SELECT b.reader_card_no, r.reader_status, r.expire_date, b.due_date, b.renew_count, rt.borrow_days
    INTO v_reader_card_no, v_reader_status, v_expire_date, v_due_date, v_renew_count, v_borrow_days
  FROM borrow b
  JOIN reader r ON r.reader_card_no = b.reader_card_no
  JOIN reader_type rt ON rt.reader_type_id = r.reader_type_id
  WHERE b.borrow_id = p_borrow_id
    AND b.borrow_status = '借出'
  FOR UPDATE;

  IF v_reader_card_no IS NULL THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '续借失败：借阅记录不存在或已归还';
  END IF;

  IF v_reader_status <> '正常' THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '续借失败：读者状态不是正常';
  END IF;

  IF v_expire_date < CURDATE() THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '续借失败：读者证已过期';
  END IF;

  IF v_due_date < CURDATE() THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '续借失败：当前借阅已逾期';
  END IF;

  IF v_renew_count >= 1 THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '续借失败：该借阅已续借过';
  END IF;

  IF EXISTS (
    SELECT 1
    FROM fine f
    JOIN borrow b ON b.borrow_id = f.borrow_id
    WHERE b.reader_card_no = v_reader_card_no
      AND f.payment_status = '未缴'
    LIMIT 1
  ) THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '续借失败：存在未缴罚款';
  END IF;

  UPDATE borrow
  SET renew_count = 1,
      due_date = DATE_ADD(due_date, INTERVAL v_borrow_days DAY)
  WHERE borrow_id = p_borrow_id;

  INSERT INTO audit_log (operator_user_id, operation_type, ip_address, operation_summary)
  VALUES (
    p_operator_user_id,
    '续借',
    p_ip_address,
    CONCAT('借阅编号 ', p_borrow_id, ' 续借 ', v_borrow_days, ' 天')
  );

  COMMIT;
END$$

-- 罚款收缴事务：校验罚款状态并登记缴纳金额、日期、方式和收款人。
CREATE PROCEDURE sp_pay_fine (
  IN p_fine_id BIGINT UNSIGNED,
  IN p_paid_amount DECIMAL(10,2),
  IN p_payment_method VARCHAR(20),
  IN p_collector_user_id BIGINT UNSIGNED,
  IN p_ip_address VARCHAR(45)
)
BEGIN
  DECLARE v_fine_amount DECIMAL(10,2);
  DECLARE v_payment_status VARCHAR(10);
  DECLARE v_method VARCHAR(20);

  DECLARE EXIT HANDLER FOR SQLEXCEPTION
  BEGIN
    ROLLBACK;
    RESIGNAL;
  END;

  START TRANSACTION;

  SELECT fine_amount, payment_status
    INTO v_fine_amount, v_payment_status
  FROM fine
  WHERE fine_id = p_fine_id
  FOR UPDATE;

  IF v_payment_status IS NULL THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '罚款收缴失败：罚款记录不存在';
  END IF;

  IF v_payment_status = '已缴' THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '罚款收缴失败：该罚款已缴纳';
  END IF;

  IF p_paid_amount < v_fine_amount THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '罚款收缴失败：缴纳金额不足';
  END IF;

  SET v_method = COALESCE(p_payment_method, '现金');

  UPDATE fine
  SET paid_amount = p_paid_amount,
      payment_status = '已缴',
      paid_date = CURDATE(),
      payment_method = v_method,
      collector_user_id = p_collector_user_id
  WHERE fine_id = p_fine_id;

  INSERT INTO audit_log (operator_user_id, operation_type, ip_address, operation_summary)
  VALUES (
    p_collector_user_id,
    '罚款收缴',
    p_ip_address,
    CONCAT('罚款编号 ', p_fine_id, ' 已缴纳，金额 ', p_paid_amount, ' 元')
  );

  COMMIT;
END$$

-- 图书剔旧事务：只允许剔除当前可借库存，避免剔除已借出的副本。
CREATE PROCEDURE sp_dispose_book (
  IN p_isbn VARCHAR(20),
  IN p_disposal_count INT,
  IN p_disposal_reason VARCHAR(255),
  IN p_operator_user_id BIGINT UNSIGNED,
  IN p_ip_address VARCHAR(45)
)
BEGIN
  DECLARE v_collection_count INT;
  DECLARE v_available_count INT;
  DECLARE v_book_status VARCHAR(10);

  DECLARE EXIT HANDLER FOR SQLEXCEPTION
  BEGIN
    ROLLBACK;
    RESIGNAL;
  END;

  START TRANSACTION;

  SELECT collection_count, available_count, book_status
    INTO v_collection_count, v_available_count, v_book_status
  FROM book
  WHERE isbn = p_isbn
  FOR UPDATE;

  IF v_book_status IS NULL THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '图书剔旧失败：图书不存在';
  END IF;

  IF v_book_status <> '正常' THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '图书剔旧失败：图书状态不是正常';
  END IF;

  IF p_disposal_count <= 0 THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '图书剔旧失败：报废册数必须大于 0';
  END IF;

  IF p_disposal_count > v_available_count THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '图书剔旧失败：报废册数不能超过当前可借册数';
  END IF;

  INSERT INTO disposal (
    isbn, disposal_count, disposal_reason,
    operator_user_id, disposal_date
  ) VALUES (
    p_isbn, p_disposal_count, p_disposal_reason,
    p_operator_user_id, CURDATE()
  );

  UPDATE book
  SET collection_count = collection_count - p_disposal_count,
      available_count = available_count - p_disposal_count,
      book_status = CASE
        WHEN collection_count - p_disposal_count = 0 THEN '剔旧'
        ELSE book_status
      END
  WHERE isbn = p_isbn;

  INSERT INTO audit_log (operator_user_id, operation_type, ip_address, operation_summary)
  VALUES (
    p_operator_user_id,
    '图书剔旧',
    p_ip_address,
    CONCAT('ISBN ', p_isbn, ' 剔旧 ', p_disposal_count, ' 册，原因：', p_disposal_reason)
  );

  COMMIT;
END$$

DELIMITER ;
