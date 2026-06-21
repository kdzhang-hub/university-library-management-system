package org.university.library.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.university.library.entity.SysConfig;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

public interface SysConfigMapper extends BaseMapper<SysConfig> {
    @Select("SELECT * FROM sys_config WHERE config_key = #{configKey}")
    SysConfig selectByKey(@Param("configKey") String configKey);
}
