package com.huike.service.impl;

import com.huike.entity.SystemLog;
import com.huike.mapper.SystemLogMapper;
import com.huike.service.SystemLogService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class SystemLogServiceImpl implements SystemLogService {
    @Autowired
    private SystemLogMapper systemLogMapper;

    @Override
    public void save(SystemLog log) {
        systemLogMapper.save(log);
    }
}
