package org.university.library.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.university.library.entity.Book;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

public interface BookMapper extends BaseMapper<Book> {
    @Select("SELECT * FROM book WHERE isbn = #{isbn} FOR UPDATE")
    Book selectByIsbnForUpdate(@Param("isbn") String isbn);

    @Update("UPDATE book SET available_count = available_count - 1 WHERE isbn = #{isbn} AND available_count > 0")
    int decreaseAvailable(@Param("isbn") String isbn);

    @Update("UPDATE book SET available_count = available_count + 1 WHERE isbn = #{isbn} AND available_count < collection_count")
    int increaseAvailable(@Param("isbn") String isbn);

    @Update("UPDATE book SET collection_count = collection_count + #{count}, available_count = available_count + #{count}, book_status = '正常' WHERE isbn = #{isbn}")
    int purchase(@Param("isbn") String isbn, @Param("count") Integer count);

    /** 原子剔旧：在一条 SQL 中完成库存扣减和状态更新，防止并发导致计数错误 */
    @Update("""
            UPDATE book
            SET collection_count = collection_count - #{count},
                available_count = available_count - #{count},
                book_status = CASE WHEN collection_count - #{count} = 0 THEN '剔旧' ELSE book_status END
            WHERE isbn = #{isbn}
              AND book_status = '正常'
              AND available_count >= #{count}
            """)
    int disposeAtomic(@Param("isbn") String isbn, @Param("count") Integer count);

    @Select("SELECT COUNT(1) FROM book WHERE isbn = #{isbn}")
    int countByIsbn(@Param("isbn") String isbn);

    /**
     * 借出遗失剔旧：仅扣减馆藏总册数（不扣可借数量，因为该书已被借出，可借数量已减）。
     * 当总册数归零时自动将图书状态改为"剔旧"。
     */
    @Update("""
            UPDATE book
            SET collection_count = collection_count - #{count},
                book_status = CASE WHEN collection_count - #{count} = 0 THEN '剔旧' ELSE book_status END
            WHERE isbn = #{isbn}
              AND book_status = '正常'
              AND collection_count >= #{count}
            """)
    int disposeLostAtomic(@Param("isbn") String isbn, @Param("count") Integer count);
}
