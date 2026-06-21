package org.university.library.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.university.library.entity.BookCategory;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface BookCategoryMapper extends BaseMapper<BookCategory> {
    @Delete("DELETE FROM book_category WHERE isbn = #{isbn}")
    int deleteByIsbn(@Param("isbn") String isbn);

    @Select("SELECT category_id FROM book_category WHERE isbn = #{isbn} ORDER BY category_id")
    List<Long> selectCategoryIdsByIsbn(@Param("isbn") String isbn);

    @Select("""
            SELECT c.category_name
            FROM book_category bc
            JOIN category c ON c.category_id = bc.category_id
            WHERE bc.isbn = #{isbn}
            ORDER BY c.category_name
            """)
    List<String> selectCategoryNamesByIsbn(@Param("isbn") String isbn);

    @Select("SELECT COUNT(1) FROM book_category WHERE category_id = #{categoryId}")
    long countByCategoryId(@Param("categoryId") Long categoryId);

    @Select("""
            SELECT MAX(c.default_borrow_days)
            FROM book_category bc
            JOIN category c ON c.category_id = bc.category_id
            WHERE bc.isbn = #{isbn}
            """)
    Integer selectMaxDefaultBorrowDaysByIsbn(@Param("isbn") String isbn);
}
