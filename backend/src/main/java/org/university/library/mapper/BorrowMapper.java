package org.university.library.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.university.library.entity.Borrow;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDate;

public interface BorrowMapper extends BaseMapper<Borrow> {
    @Select("SELECT * FROM borrow WHERE borrow_id = #{borrowId} FOR UPDATE")
    Borrow selectByIdForUpdate(@Param("borrowId") Long borrowId);

    @Select("""
            SELECT COUNT(1)
            FROM borrow
            WHERE reader_card_no = #{readerCardNo}
              AND borrow_status = '借出'
            """)
    int countCurrentBorrow(@Param("readerCardNo") String readerCardNo);

    @Select("""
            SELECT COUNT(1)
            FROM borrow
            WHERE reader_card_no = #{readerCardNo}
              AND borrow_status = '借出'
              AND due_date < CURDATE()
            """)
    int countOverdueUnreturned(@Param("readerCardNo") String readerCardNo);

    @Select("""
            SELECT COUNT(1)
            FROM borrow
            WHERE reader_card_no = #{readerCardNo}
              AND isbn = #{isbn}
              AND borrow_status = '借出'
            """)
    int countActiveSameBook(@Param("readerCardNo") String readerCardNo, @Param("isbn") String isbn);

    @Update("""
            UPDATE borrow
            SET actual_return_date = #{returnDate}, borrow_status = '已归还'
            WHERE borrow_id = #{borrowId}
              AND borrow_status = '借出'
            """)
    int markReturned(@Param("borrowId") Long borrowId, @Param("returnDate") LocalDate returnDate);

    @Update("""
            UPDATE borrow
            SET renew_count = 1, due_date = DATE_ADD(due_date, INTERVAL #{days} DAY)
            WHERE borrow_id = #{borrowId}
              AND borrow_status = '借出'
              AND renew_count = 0
              AND due_date >= CURDATE()
            """)
    int renew(@Param("borrowId") Long borrowId, @Param("days") Integer days);
}
