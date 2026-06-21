package org.university.library.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.university.library.entity.Fine;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public interface FineMapper extends BaseMapper<Fine> {
    @Select("SELECT * FROM fine WHERE fine_id = #{fineId} FOR UPDATE")
    Fine selectByIdForUpdate(@Param("fineId") Long fineId);

    @Select("""
            SELECT f.*, b.reader_card_no, b.isbn
            FROM fine f
            JOIN borrow b ON b.borrow_id = f.borrow_id
            WHERE f.payment_status = '未缴'
              AND (#{readerCardNo} IS NULL OR b.reader_card_no = #{readerCardNo})
            ORDER BY f.created_at DESC
            """)
    List<Map<String, Object>> selectUnpaid(@Param("readerCardNo") String readerCardNo);

    /** @deprecated 使用 {@link #selectListWithBorrowPaged} 替代，避免全量内存分页导致 OOM */
    @Select("""
            <script>
            SELECT f.*, b.reader_card_no, b.isbn
            FROM fine f
            JOIN borrow b ON b.borrow_id = f.borrow_id
            WHERE 1 = 1
              <if test="readerCardNo != null and readerCardNo != ''">
              AND b.reader_card_no = #{readerCardNo}
              </if>
              <if test="paymentStatus != null and paymentStatus != ''">
              AND f.payment_status = #{paymentStatus}
              </if>
            ORDER BY f.created_at DESC
            </script>
            """)
    @Deprecated
    List<Map<String, Object>> selectListWithBorrow(@Param("readerCardNo") String readerCardNo,
                                                   @Param("paymentStatus") String paymentStatus);

    /** 罚款分页查询：统计符合条件的总记录数 */
    @Select("""
            <script>
            SELECT COUNT(1)
            FROM fine f
            JOIN borrow b ON b.borrow_id = f.borrow_id
            WHERE 1 = 1
              <if test="readerCardNo != null and readerCardNo != ''">
              AND b.reader_card_no = #{readerCardNo}
              </if>
              <if test="paymentStatus != null and paymentStatus != ''">
              AND f.payment_status = #{paymentStatus}
              </if>
            </script>
            """)
    long countListWithBorrow(@Param("readerCardNo") String readerCardNo,
                             @Param("paymentStatus") String paymentStatus);

    /** 罚款分页查询：SQL 级别 LIMIT/OFFSET，避免全量数据加载到内存 */
    @Select("""
            <script>
            SELECT f.*, b.reader_card_no, b.isbn
            FROM fine f
            JOIN borrow b ON b.borrow_id = f.borrow_id
            WHERE 1 = 1
              <if test="readerCardNo != null and readerCardNo != ''">
              AND b.reader_card_no = #{readerCardNo}
              </if>
              <if test="paymentStatus != null and paymentStatus != ''">
              AND f.payment_status = #{paymentStatus}
              </if>
            ORDER BY f.created_at DESC
            LIMIT #{offset}, #{limit}
            </script>
            """)
    List<Map<String, Object>> selectListWithBorrowPaged(@Param("readerCardNo") String readerCardNo,
                                                         @Param("paymentStatus") String paymentStatus,
                                                         @Param("offset") long offset,
                                                         @Param("limit") long limit);

    @Update("""
            UPDATE fine
            SET paid_amount = #{paidAmount},
                payment_status = '已缴',
                paid_date = #{paidDate},
                payment_method = #{paymentMethod},
                collector_user_id = #{collectorUserId}
            WHERE fine_id = #{fineId}
              AND payment_status = '未缴'
            """)
    int markPaid(@Param("fineId") Long fineId,
                 @Param("paidAmount") BigDecimal paidAmount,
                 @Param("paidDate") LocalDate paidDate,
                 @Param("paymentMethod") String paymentMethod,
                 @Param("collectorUserId") Long collectorUserId);
}
