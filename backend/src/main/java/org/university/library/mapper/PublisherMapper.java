package org.university.library.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.university.library.entity.Publisher;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.Map;

public interface PublisherMapper extends BaseMapper<Publisher> {
    @Select("""
            SELECT
              GROUP_CONCAT(p.publisher_id ORDER BY p.publisher_id SEPARATOR ',') AS publisher_ids,
              GROUP_CONCAT(p.publisher_name ORDER BY p.publisher_name SEPARATOR '、') AS publisher_name,
              GROUP_CONCAT(COALESCE(p.phone, '') ORDER BY p.publisher_name SEPARATOR '、') AS phone,
              GROUP_CONCAT(COALESCE(p.postal_code, '') ORDER BY p.publisher_name SEPARATOR '、') AS postal_code,
              GROUP_CONCAT(COALESCE(p.address, '') ORDER BY p.publisher_name SEPARATOR '、') AS address
            FROM book_publisher bp
            JOIN publisher p ON p.publisher_id = bp.publisher_id
            WHERE bp.isbn = #{isbn}
            """)
    Map<String, Object> selectContactByIsbn(@Param("isbn") String isbn);
}
