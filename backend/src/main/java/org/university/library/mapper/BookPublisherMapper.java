package org.university.library.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.university.library.entity.BookPublisher;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface BookPublisherMapper extends BaseMapper<BookPublisher> {
    @Delete("DELETE FROM book_publisher WHERE isbn = #{isbn}")
    int deleteByIsbn(@Param("isbn") String isbn);

    @Select("SELECT publisher_id FROM book_publisher WHERE isbn = #{isbn} ORDER BY publisher_id")
    List<Long> selectPublisherIdsByIsbn(@Param("isbn") String isbn);

    @Select("""
            SELECT p.publisher_name
            FROM book_publisher bp
            JOIN publisher p ON p.publisher_id = bp.publisher_id
            WHERE bp.isbn = #{isbn}
            ORDER BY p.publisher_name
            """)
    List<String> selectPublisherNamesByIsbn(@Param("isbn") String isbn);

    @Select("SELECT COUNT(1) FROM book_publisher WHERE publisher_id = #{publisherId}")
    long countByPublisherId(@Param("publisherId") Long publisherId);
}
