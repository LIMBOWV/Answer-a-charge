package com.huike.mapper;

import com.huike.entity.SystemLog;
import org.apache.ibatis.annotations.Insert;

public interface SystemLogMapper {
    @Insert("insert into systemlog(opUser_id, opTime, opIp, function, params) values(#{opUser.id}, #{opTime}, #{opIp}, #{function}, #{params})")
    void save(SystemLog log);
}
