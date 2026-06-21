package org.university.library.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.university.library.entity.User;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

public interface UserMapper extends BaseMapper<User> {
    @Select("SELECT * FROM `user` WHERE username = #{username}")
    User selectByUsername(@Param("username") String username);

    @Select("SELECT * FROM `user` WHERE linked_reader_card_no = #{readerCardNo}")
    User selectByReaderCardNo(@Param("readerCardNo") String readerCardNo);
}
