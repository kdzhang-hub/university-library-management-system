CREATE TABLE IF NOT EXISTS book_publisher (
  isbn VARCHAR(20) NOT NULL,
  publisher_id BIGINT UNSIGNED NOT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (isbn, publisher_id),
  KEY idx_book_publisher_isbn (isbn),
  KEY idx_book_publisher_publisher (publisher_id),
  CONSTRAINT fk_book_publisher_book FOREIGN KEY (isbn) REFERENCES book (isbn) ON UPDATE CASCADE ON DELETE CASCADE,
  CONSTRAINT fk_book_publisher_publisher FOREIGN KEY (publisher_id) REFERENCES publisher (publisher_id) ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS book_category (
  isbn VARCHAR(20) NOT NULL,
  category_id BIGINT UNSIGNED NOT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (isbn, category_id),
  KEY idx_book_category_isbn (isbn),
  KEY idx_book_category_category (category_id),
  CONSTRAINT fk_book_category_book FOREIGN KEY (isbn) REFERENCES book (isbn) ON UPDATE CASCADE ON DELETE CASCADE,
  CONSTRAINT fk_book_category_category FOREIGN KEY (category_id) REFERENCES category (category_id) ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB;

SET @has_publisher_id = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'book' AND COLUMN_NAME = 'publisher_id');
SET @migrate_publishers = IF(@has_publisher_id > 0, 'INSERT IGNORE INTO book_publisher (isbn, publisher_id) SELECT isbn, publisher_id FROM book WHERE publisher_id IS NOT NULL', 'SELECT 1');
PREPARE migrate_publishers_stmt FROM @migrate_publishers;
EXECUTE migrate_publishers_stmt;
DEALLOCATE PREPARE migrate_publishers_stmt;
SET @publisher_nullable = IF(@has_publisher_id > 0, 'ALTER TABLE book MODIFY COLUMN publisher_id BIGINT UNSIGNED NULL', 'SELECT 1');
PREPARE publisher_nullable_stmt FROM @publisher_nullable;
EXECUTE publisher_nullable_stmt;
DEALLOCATE PREPARE publisher_nullable_stmt;

SET @has_category_id = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'book' AND COLUMN_NAME = 'category_id');
SET @migrate_categories = IF(@has_category_id > 0, 'INSERT IGNORE INTO book_category (isbn, category_id) SELECT isbn, category_id FROM book WHERE category_id IS NOT NULL', 'SELECT 1');
PREPARE migrate_categories_stmt FROM @migrate_categories;
EXECUTE migrate_categories_stmt;
DEALLOCATE PREPARE migrate_categories_stmt;
SET @category_nullable = IF(@has_category_id > 0, 'ALTER TABLE book MODIFY COLUMN category_id BIGINT UNSIGNED NULL', 'SELECT 1');
PREPARE category_nullable_stmt FROM @category_nullable;
EXECUTE category_nullable_stmt;
DEALLOCATE PREPARE category_nullable_stmt;