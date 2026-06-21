package org.university.library.mapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public interface StatisticsMapper {
    @Select("""
            SELECT b.isbn, b.title, b.collection_count, b.available_count, b.book_status,
                   GROUP_CONCAT(DISTINCT c.category_name ORDER BY c.category_name SEPARATOR '、') AS category_name,
                   GROUP_CONCAT(DISTINCT p.publisher_name ORDER BY p.publisher_name SEPARATOR '、') AS publisher_name,
                   l.area_name, l.shelf_no, l.layer_desc
            FROM book b
            LEFT JOIN book_category bc ON bc.isbn = b.isbn
            LEFT JOIN category c ON c.category_id = bc.category_id
            LEFT JOIN book_publisher bp ON bp.isbn = b.isbn
            LEFT JOIN publisher p ON p.publisher_id = bp.publisher_id
            LEFT JOIN location l ON l.location_id = b.location_id
            GROUP BY b.isbn, b.title, b.collection_count, b.available_count, b.book_status,
                     l.area_name, l.shelf_no, l.layer_desc
            ORDER BY b.available_count DESC
            """)
    List<Map<String, Object>> bookInventory();

    @Select("""
            <script>
            SELECT br.borrow_id, br.reader_card_no, r.reader_name, r.department,
                   br.isbn, b.title, br.borrow_date, br.due_date,
                   br.actual_return_date, br.borrow_status,
                   GREATEST(DATEDIFF(COALESCE(br.actual_return_date, CURDATE()), br.due_date), 0) AS overdue_days,
                   COALESCE(f.fine_amount, 0) AS fine_amount,
                   COALESCE(f.payment_status, '') AS payment_status
            FROM borrow br
            JOIN reader r ON r.reader_card_no = br.reader_card_no
            JOIN book b ON b.isbn = br.isbn
            LEFT JOIN fine f ON f.borrow_id = br.borrow_id
            WHERE 1 = 1
              <if test="readerCardNo != null and readerCardNo != ''">
              AND br.reader_card_no = #{readerCardNo}
              </if>
              <if test="isbn != null and isbn != ''">
              AND br.isbn = #{isbn}
              </if>
              <if test="status != null and status != ''">
              AND br.borrow_status = #{status}
              </if>
              <if test="startDate != null">
              AND br.borrow_date &gt;= #{startDate}
              </if>
              <if test="endDate != null">
              AND br.borrow_date &lt;= #{endDate}
              </if>
            ORDER BY br.borrow_date DESC, br.borrow_id DESC
            </script>
            """)
    List<Map<String, Object>> borrowDetails(Page<Map<String, Object>> page,
                                            @Param("readerCardNo") String readerCardNo,
                                            @Param("isbn") String isbn,
                                            @Param("status") String status,
                                            @Param("startDate") LocalDate startDate,
                                            @Param("endDate") LocalDate endDate);

    @Select("""
            <script>
            SELECT br.borrow_id, br.reader_card_no, r.reader_name, r.department,
                   br.isbn, b.title, br.borrow_date, br.due_date,
                   br.actual_return_date, br.borrow_status,
                   DATEDIFF(CURDATE(), br.due_date) AS overdue_days,
                   COALESCE(f.fine_amount, 0) AS fine_amount,
                   COALESCE(f.payment_status, '') AS payment_status
            FROM borrow br
            JOIN reader r ON r.reader_card_no = br.reader_card_no
            JOIN book b ON b.isbn = br.isbn
            LEFT JOIN fine f ON f.borrow_id = br.borrow_id
            WHERE br.borrow_status = '借出'
              AND br.due_date &lt; CURDATE()
              <if test="startDate != null">
              AND br.borrow_date &gt;= #{startDate}
              </if>
              <if test="endDate != null">
              AND br.borrow_date &lt;= #{endDate}
              </if>
            ORDER BY overdue_days DESC
            </script>
            """)
    List<Map<String, Object>> overdueUnreturned(@Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate);

    @Select("""
            SELECT c.category_id, c.category_name,
                   COUNT(br.borrow_id) AS borrow_total,
                   SUM(CASE WHEN br.borrow_status = '借出' THEN 1 ELSE 0 END) AS current_borrowed
            FROM category c
            LEFT JOIN book_category bc ON bc.category_id = c.category_id
            LEFT JOIN book b ON b.isbn = bc.isbn
            LEFT JOIN borrow br ON br.isbn = b.isbn
              AND (#{startDate} IS NULL OR br.borrow_date >= #{startDate})
              AND (#{endDate} IS NULL OR br.borrow_date <= #{endDate})
            GROUP BY c.category_id, c.category_name
            ORDER BY borrow_total DESC
            """)
    List<Map<String, Object>> categoryStats(@Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate);

    @Select("""
            SELECT r.reader_card_no, r.reader_name, r.department,
                   COUNT(DISTINCT br.borrow_id) AS borrow_total,
                   SUM(CASE WHEN br.borrow_status = '借出' THEN 1 ELSE 0 END) AS current_borrowed,
                   COALESCE(SUM(f.fine_amount), 0) AS fine_total
            FROM reader r
            LEFT JOIN borrow br ON br.reader_card_no = r.reader_card_no
              AND (#{startDate} IS NULL OR br.borrow_date >= #{startDate})
              AND (#{endDate} IS NULL OR br.borrow_date <= #{endDate})
            LEFT JOIN fine f ON f.borrow_id = br.borrow_id
            GROUP BY r.reader_card_no, r.reader_name, r.department
            ORDER BY borrow_total DESC
            """)
    List<Map<String, Object>> readerStats(@Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate);

    @Select("""
            SELECT r.department, COUNT(br.borrow_id) AS borrow_total
            FROM reader r
            LEFT JOIN borrow br ON br.reader_card_no = r.reader_card_no
              AND (#{startDate} IS NULL OR br.borrow_date >= #{startDate})
              AND (#{endDate} IS NULL OR br.borrow_date <= #{endDate})
            GROUP BY r.department
            ORDER BY borrow_total DESC
            """)
    List<Map<String, Object>> departmentStats(@Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate);
}
