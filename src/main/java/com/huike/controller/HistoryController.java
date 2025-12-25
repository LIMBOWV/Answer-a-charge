package com.huike.controller;

import com.github.pagehelper.PageInfo;
import com.huike.entity.CustomerTraceHistory;
import com.huike.entity.CustomerTransfer;
import com.huike.entity.SystemDictionaryItem;
import com.huike.query.HistoryQuery;
import com.huike.service.CustomerTraceHistoryService;
import com.huike.service.CustomerTransferService;
import com.huike.service.SystemDictionaryItemService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.List;

/**
 * 历史记录统一管理控制器
 * 用于处理跟进历史和移交历史的页面跳转
 */
@Controller
@RequestMapping("/history")
public class HistoryController {
    
    @Autowired
    private CustomerTraceHistoryService traceHistoryService;
    
    @Autowired
    private CustomerTransferService transferService;
    
    @Autowired
    private SystemDictionaryItemService dictionaryItemService;
    
    /**
     * 跟进历史页面
     * 请求地址: /history/toTraceHistoryPage
     * 功能: 显示客户跟进记录列表
     */
    @RequestMapping("/toTraceHistoryPage")
    public String toTraceHistoryPage(Model model, @ModelAttribute("qo") HistoryQuery qo) {
        PageInfo<CustomerTraceHistory> pageInfo = traceHistoryService.list(qo);
        
        // 查询数据字典: 跟进类型
        List<SystemDictionaryItem> types = dictionaryItemService.listBySn("tracePurpose");
        // 查询数据字典: 跟进方式（沟通方式）
        List<SystemDictionaryItem> traceTypeIds = dictionaryItemService.listBySn("communicationMethod");
        
        model.addAttribute("pageInfo", pageInfo);
        model.addAttribute("types", types);
        model.addAttribute("traceTypeIds", traceTypeIds);
        
        return "history/tracehistorypage";
    }
    
    /**
     * 移交历史页面
     * 请求地址: /history/toTransferPage
     * 功能: 显示客户移交记录列表
     */
    @RequestMapping("/toTransferPage")
    public String toTransferPage(Model model, @ModelAttribute("qo") HistoryQuery qo) {
        PageInfo<CustomerTransfer> pageInfo = transferService.list(qo);
        
        model.addAttribute("pageInfo", pageInfo);
        
        return "history/transferpage";
    }
    
    /**
     * 更新跟进记录
     * 请求地址: /history/update
     * 功能: 编辑保存跟进记录
     */
    @RequestMapping("/update")
    public String update(CustomerTraceHistory history, Long customerId) {
        // customerId 参数接收真实的跟进记录ID（前端通过historyId字段传递）
        if (customerId != null) {
            history.setId(customerId);
        }
        traceHistoryService.update(history);
        return "redirect:/history/toTraceHistoryPage";
    }
}

