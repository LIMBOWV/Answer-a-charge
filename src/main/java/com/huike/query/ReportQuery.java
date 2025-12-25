package com.huike.query;

import lombok.Data;
import lombok.EqualsAndHashCode;
import org.springframework.format.annotation.DateTimeFormat;

import java.util.Date;

/**
 * 报表查询对象
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class ReportQuery extends QueryObject {
    
    private String keyword;
    
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private Date dateBegin;
    
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private Date dateEnd;
    
    /**
     * 分组类型：0-员工，1-年，2-月，3-日
     */
    private Integer groupType = 0;
}
