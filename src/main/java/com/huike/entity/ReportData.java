package com.huike.entity;

import lombok.Data;

import java.io.Serializable;

/**
 * 报表统计结果实体
 */
@Data
public class ReportData implements Serializable {
    
    private String name;  // 分组名称（员工名、年份、月份、日期）
    private Integer num;  // 新增客户数
    
    private static final long serialVersionUID = 1L;
}
