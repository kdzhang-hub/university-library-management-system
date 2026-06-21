package org.university.library.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.university.library.entity.Reader;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

public interface ReaderMapper extends BaseMapper<Reader> {
    @Select("SELECT * FROM reader WHERE reader_card_no = #{readerCardNo} FOR UPDATE")
    Reader selectByCardNoForUpdate(@Param("readerCardNo") String readerCardNo);

    @Select("""
            SELECT COUNT(1)
            FROM borrow
            WHERE reader_card_no = #{readerCardNo}
              AND borrow_status = '借出'
            """)
    int countUnreturned(@Param("readerCardNo") String readerCardNo);

    @Select("""
            SELECT COUNT(1)
            FROM fine f
            JOIN borrow b ON b.borrow_id = f.borrow_id
            WHERE b.reader_card_no = #{readerCardNo}
              AND f.payment_status = '未缴'
            """)
    int countUnpaidFine(@Param("readerCardNo") String readerCardNo);

    @Select("SELECT COUNT(1) FROM reader WHERE id_card_no = #{idCardNo}")
    int countByIdCardNo(@Param("idCardNo") String idCardNo);
}
