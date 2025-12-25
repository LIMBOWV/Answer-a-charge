package com.huike.controller;

import com.github.pagehelper.PageInfo;
import com.huike.entity.Customer;
import com.huike.entity.CustomerTraceHistory;
import com.huike.entity.Employee;
import com.huike.entity.ReportData;
import com.huike.entity.SystemDictionaryItem;
import com.huike.query.CustomerQuery;
import com.huike.query.ReportQuery;
import com.huike.service.CustomerService;
import com.huike.service.CustomerTraceHistoryService;
import com.huike.service.CustomerTransferService;
import com.huike.service.EmployeeService;
import com.huike.service.SystemDictionaryItemService;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.shiro.SecurityUtils;
import org.apache.shiro.subject.Subject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 客户管理控制器
 * 0 = 流失客
 * 1 = 开发失败
 * 2 = 潜在客户
 * 3 = 正式客户
 * 4 = 资源池客户
 */
@Controller
@RequestMapping("/customer")
public class CustomerController {

    @Autowired
    private CustomerService customerService;

    @Autowired
    private SystemDictionaryItemService dictionaryItemService;

    @Autowired
    private EmployeeService employeeService;

    @Autowired
    private CustomerTraceHistoryService traceHistoryService;
    
    @Autowired
    private CustomerTransferService transferService;

    /**
     * 导出客户列表到 Excel
     * 请求地址: /customer/export
     */
    @RequestMapping("/export")
    public void export(HttpServletResponse response, CustomerQuery qo) throws IOException {
        // 1. 设置响应头
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setHeader("Content-Disposition", "attachment; filename=customers.xlsx");

        // 2. 查询数据 (复用 listAll 逻辑)
        List<Customer> customers = customerService.listAll(qo);

        // 3. 创建 Excel
        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("客户列表");

            // 创建标题行
            Row headerRow = sheet.createRow(0);
            String[] headers = {"姓名", "电话", "性别", "年龄", "QQ", "职业", "来源", "销售人员"};
            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
            }

            // 填充数据
            int rowNum = 1;
            for (Customer customer : customers) {
                Row row = sheet.createRow(rowNum++);
                row.createCell(0).setCellValue(customer.getName());
                row.createCell(1).setCellValue(customer.getTel());
                row.createCell(2).setCellValue(customer.getGender() != null && customer.getGender() == 1 ? "女" : "男");
                row.createCell(3).setCellValue(customer.getAge() != null ? customer.getAge() : 0);
                row.createCell(4).setCellValue(customer.getQq());
                row.createCell(5).setCellValue(customer.getJob() != null ? customer.getJob().getTitle() : "");
                row.createCell(6).setCellValue(customer.getSource() != null ? customer.getSource().getTitle() : "");
                row.createCell(7).setCellValue(customer.getSeller() != null ? customer.getSeller().getName() : "");
            }

            // 4. 写入输出流
            workbook.write(response.getOutputStream());
        }
    }

    /**
     * 客户列表页面
     * 请求地址: /customer/list
     * 功能: 分页查询所有客户
     */
    @RequestMapping("/list")
    public String list(Model model, @ModelAttribute("qo") CustomerQuery qo) {
        PageInfo<Customer> pageInfo = customerService.list(qo);

        // 查询数据字典: 职业、来源、跟进类型
        List<SystemDictionaryItem> jobs = dictionaryItemService.listBySn("job");
        List<SystemDictionaryItem> sources = dictionaryItemService.listBySn("source");
        List<SystemDictionaryItem> traceTypes = dictionaryItemService.listBySn("communicationMethod");

        // 查询所有员工作为销售人员选项
        List<Employee> sellers = employeeService.getAll();

        model.addAttribute("pageInfo", pageInfo);
        model.addAttribute("pageInfoJob", jobs);
        model.addAttribute("pageInfoSource", sources);
        model.addAttribute("pageInfoTraceType", traceTypes);
        model.addAttribute("sellers", sellers);

        return "customer/list";
    }

    /**
     * 客户池页面
     * 请求地址: /customer/customerPool
     * 功能: 显示未分配销售人员的客户
     */
    @RequestMapping("/customerPool")
    public String customerPool(Model model, @ModelAttribute("qo") CustomerQuery qo) {
        PageInfo<Customer> pageInfo = customerService.listCustomerPool(qo);

        // 查询销售人员和员工列表
        List<Employee> sellers = employeeService.getAll();
        List<Employee> employees = employeeService.getAll();

        model.addAttribute("pageInfo", pageInfo);
        model.addAttribute("sellers", sellers);
        model.addAttribute("employees", employees);

        return "customer/customerpoollist";
    }

    /**
     * 潜在客户列表
     * 请求地址: /customer/potentialCustomer
     * 功能: 显示状态为潜在客户(status=2)的客户
     */
    @RequestMapping("/potentialCustomer")
    public String potentialCustomer(Model model, @ModelAttribute("qo") CustomerQuery qo) {
        qo.setStatus(2L); // 潜在客户状态
        PageInfo<Customer> pageInfo = customerService.list(qo);

        // 查询数据字典: 职业、来源、跟进类型、跟进目的
        List<SystemDictionaryItem> jobs = dictionaryItemService.listBySn("job");
        List<SystemDictionaryItem> sources = dictionaryItemService.listBySn("source");
        List<SystemDictionaryItem> traceTypeIds = dictionaryItemService.listBySn("communicationMethod");
        List<SystemDictionaryItem> types = dictionaryItemService.listBySn("tracePurpose");

        // 查询所有员工
        List<Employee> employees = employeeService.getAll();
        List<Employee> sellers = employeeService.getAll();

        model.addAttribute("pageInfo", pageInfo);
        model.addAttribute("jobs", jobs);
        model.addAttribute("sources", sources);
        model.addAttribute("traceTypeIds", traceTypeIds);
        model.addAttribute("types", types);
        model.addAttribute("employees", employees);
        model.addAttribute("sellers", sellers);

        return "customer/potentialcustomerlist";
    }

    /**
     * 正式客户列表
     * 请求地址: /customer/formalCustomer
     * 功能: 显示状态为正式客户(status=1)的客户
     */
    @RequestMapping("/formalCustomer")
    public String formalCustomer(Model model, @ModelAttribute("qo") CustomerQuery qo) {
        qo.setStatus(3L); // 正式客户状态
        PageInfo<Customer> pageInfo = customerService.list(qo);

        // 查询数据字典和员工列表
        List<SystemDictionaryItem> jobs = dictionaryItemService.listBySn("job");
        List<SystemDictionaryItem> sources = dictionaryItemService.listBySn("source");
        List<SystemDictionaryItem> traceTypeIds = dictionaryItemService.listBySn("communicationMethod");
        List<SystemDictionaryItem> types = dictionaryItemService.listBySn("tracePurpose");
        List<Employee> employees = employeeService.getAll();
        List<Employee> sellers = employeeService.getAll();

        model.addAttribute("pageInfo", pageInfo);
        model.addAttribute("jobs", jobs);
        model.addAttribute("sources", sources);
        model.addAttribute("traceTypeIds", traceTypeIds);
        model.addAttribute("types", types);
        model.addAttribute("employees", employees);
        model.addAttribute("sellers", sellers);

        return "customer/formallist";
    }

    /**
     * 流失客户列表
     * 请求地址: /customer/loseCustomer
     * 功能: 显示状态为流失客户(status=0)的客户
     */
    @RequestMapping("/loseCustomer")
    public String loseCustomer(Model model, @ModelAttribute("qo") CustomerQuery qo) {
        qo.setStatus(0L); // 流失客户状态
        PageInfo<Customer> pageInfo = customerService.list(qo);

        // 查询数据字典和员工列表
        List<SystemDictionaryItem> jobs = dictionaryItemService.listBySn("job");
        List<SystemDictionaryItem> sources = dictionaryItemService.listBySn("source");
        List<SystemDictionaryItem> traceTypeIds = dictionaryItemService.listBySn("communicationMethod");
        List<SystemDictionaryItem> types = dictionaryItemService.listBySn("tracePurpose");
        List<Employee> employees = employeeService.getAll();
        List<Employee> sellers = employeeService.getAll();

        model.addAttribute("pageInfo", pageInfo);
        model.addAttribute("jobs", jobs);
        model.addAttribute("sources", sources);
        model.addAttribute("traceTypeIds", traceTypeIds);
        model.addAttribute("types", types);
        model.addAttribute("employees", employees);
        model.addAttribute("sellers", sellers);

        return "customer/losecustomerlist";
    }

    /**
     * 失败客户列表
     * 请求地址: /customer/failCustomer
     * 功能: 显示状态为失败客户(status=3)的客户
     */
    @RequestMapping("/failCustomer")
    public String failCustomer(Model model, @ModelAttribute("qo") CustomerQuery qo) {
        qo.setStatus(1L); // 失败客户状态
        PageInfo<Customer> pageInfo = customerService.list(qo);

        // 查询数据字典和员工列表
        List<SystemDictionaryItem> jobs = dictionaryItemService.listBySn("job");
        List<SystemDictionaryItem> sources = dictionaryItemService.listBySn("source");
        List<SystemDictionaryItem> traceTypeIds = dictionaryItemService.listBySn("communicationMethod");
        List<SystemDictionaryItem> types = dictionaryItemService.listBySn("tracePurpose");
        List<Employee> employees = employeeService.getAll();
        List<Employee> sellers = employeeService.getAll();

        model.addAttribute("pageInfo", pageInfo);
        model.addAttribute("jobs", jobs);
        model.addAttribute("sources", sources);
        model.addAttribute("traceTypeIds", traceTypeIds);
        model.addAttribute("types", types);
        model.addAttribute("employees", employees);
        model.addAttribute("sellers", sellers);

        return "customer/failcustomerlist";
    }

    /**
     * 跳转到客户添加/编辑页面
     * 请求地址: /customer/input
     * 功能: 显示客户表单页面,如果有id则回显数据
     */
    @RequestMapping("/input")
    public String input(Model model, Long id) {
        if (id != null) {
            // 编辑回显
            Customer customer = customerService.getCustomerById(id);
            model.addAttribute("customer", customer);
        }

        // 查询数据字典
        List<SystemDictionaryItem> jobs = dictionaryItemService.listBySn("job");
        List<SystemDictionaryItem> sources = dictionaryItemService.listBySn("source");

        model.addAttribute("jobs", jobs);
        model.addAttribute("sources", sources);

        return "customer/input";
    }

    /**
     * 保存或更新客户
     * 请求地址: /customer/saveOrUpdate
     * 功能: 新增或修改客户信息
     */
    @RequestMapping("/saveOrUpdate")
    public String saveOrUpdate(Customer customer) {
        // 获取当前登录用户作为录入人员
        Subject subject = SecurityUtils.getSubject();
        Employee currentUser = (Employee) subject.getPrincipal();

        if (customer.getId() == null) {
            // 新增
            customer.setInputUserId(currentUser.getId());
            customer.setStatus(2); // 默认为潜在客户
            customerService.save(customer);
        } else {
            // 更新
            customerService.update(customer);
        }

        return "redirect:/customer/list";
    }

    /**
     * 删除客户
     * 请求地址: /customer/delete
     * 功能: 删除指定客户
     */
    @RequestMapping("/delete")
    @ResponseBody
    public Map<String, Object> delete(Long id) {
        Map<String, Object> result = new HashMap<>();
        try {
            customerService.delete(id);
            result.put("success", true);
            result.put("msg", "删除成功");
        } catch (Exception e) {
            result.put("success", false);
            result.put("msg", "删除失败: " + e.getMessage());
        }
        return result;
    }

    /**
     * 分配客户给销售人员
     * 请求地址: /customer/assign
     * 功能: 从客户池分配客户给销售人员
     */
    @RequestMapping("/assign")
    @ResponseBody
    public Map<String, Object> assignSeller(Long customerId, Long sellerId) {
        Map<String, Object> result = new HashMap<>();
        try {
            customerService.assignSeller(customerId, sellerId);
            result.put("success", true);
            result.put("msg", "分配成功");
        } catch (Exception e) {
            result.put("success", false);
            result.put("msg", "分配失败: " + e.getMessage());
        }
        return result;
    }

    /**
     * 更新客户状态
     * 请求地址: /customer/updateStatus
     * 功能: 修改客户状态(潜在、正式、流失、失败)
     */
    @RequestMapping("/updateStatus")
    @ResponseBody
    public Map<String, Object> updateStatus(Long id, Integer status) {
        Map<String, Object> result = new HashMap<>();
        try {
            customerService.updateStatus(id, status);
            result.put("success", true);
            result.put("msg", "状态更新成功");
        } catch (Exception e) {
            result.put("success", false);
            result.put("msg", "状态更新失败: " + e.getMessage());
        }
        return result;
    }

    /**
     * 客户数据统计页面
     * 请求地址: /customer/echarts
     * 功能: 显示客户数据可视化图表
     */
    @RequestMapping("/echarts")
    public String echarts(Model model) {
        // 统计各状态客户数量
        List<Map<String, Object>> statusCount = customerService.countByStatus();
        model.addAttribute("statusCount", statusCount);

        return "customer/echarts";
    }

    /**
     * 客户跟进提交
     * 请求地址: /customer/followEdit
     * 功能: 保存客户跟进记录
     */
    @RequestMapping("/followEdit")
    public String followEdit(CustomerTraceHistory traceHistory) {
        // 获取当前登录用户作为录入人员
        Subject subject = SecurityUtils.getSubject();
        Employee currentUser = (Employee) subject.getPrincipal();

        traceHistory.setInputUserId(currentUser.getId());
        traceHistory.setInputTime(new Date());

        traceHistoryService.save(traceHistory);

        // 重定向回潜在客户页面
        return "redirect:/customer/potentialCustomer";
    }
    
    /**
     * 客户移交提交
     * 请求地址: /customer/transfer
     * 功能: 移交客户给新的销售人员
     */
    @RequestMapping("/transfer")
    public String transfer(Long customerId, Long newSellerId, String reason) {
        // 获取当前登录用户作为操作人员
        Subject subject = SecurityUtils.getSubject();
        Employee currentUser = (Employee) subject.getPrincipal();
        
        // 调用转移服务
        transferService.transfer(customerId, newSellerId, reason, currentUser.getId());
        
        // 重定向回潜在客户页面
        return "redirect:/customer/potentialCustomer";
    }
    
    /**
     * 客户池吸纳客户
     * 请求地址: /customer/absorb
     * 功能: 当前登录用户从客户池吸纳客户给自己
     */
    @RequestMapping("/absorb")
    public String absorb(Long customerId, String reason) {
        // 获取当前登录用户
        Subject subject = SecurityUtils.getSubject();
        Employee currentUser = (Employee) subject.getPrincipal();
        
        // 将客户分配给当前登录用户
        customerService.assignSeller(customerId, currentUser.getId());
        
        // 如果提供了备注，记录为转移记录
        if (reason != null && !reason.trim().isEmpty()) {
            transferService.transfer(customerId, currentUser.getId(), reason, currentUser.getId());
        }
        
        // 重定向回客户池页面
        return "redirect:/customer/customerPool";
    }
    
    /**
     * 客户池移交客户
     * 请求地址: /customer/poolTransfer
     * 功能: 从客户池将客户移交给指定销售人员
     */
    @RequestMapping("/poolTransfer")
    public String poolTransfer(Long customerId, Long newSellerId, String reason) {
        // 获取当前登录用户作为操作人员
        Subject subject = SecurityUtils.getSubject();
        Employee currentUser = (Employee) subject.getPrincipal();
        
        // 调用转移服务
        transferService.transfer(customerId, newSellerId, reason, currentUser.getId());
        
        // 重定向回客户池页面
        return "redirect:/customer/customerPool";
    }
    
    /**
     * 报表统计页面
     * 请求地址: /customer/toReportsPage
     * 功能: 显示潜在客户报表统计
     */
    @RequestMapping("/toReportsPage")
    public String toReportsPage(Model model, @ModelAttribute("qo") ReportQuery qo) {
        PageInfo<ReportData> pageInfo = customerService.reportData(qo);
        
        model.addAttribute("pageInfo", pageInfo);
        
        return "customer/echarts";
    }
    
    /**
     * 柱状图数据接口
     * 请求地址: /customer/zhuAjax
     * 功能: 返回柱状图所需的JSON数据
     */
    @RequestMapping("/zhuAjax")
    @ResponseBody
    public Map<String, Object> zhuAjax(ReportQuery qo) {
        List<ReportData> reportList = customerService.reportDataAll(qo);
        
        // 提取分组名称和数量
        List<String> names = reportList.stream()
                .map(ReportData::getName)
                .collect(Collectors.toList());
        List<Integer> nums = reportList.stream()
                .map(ReportData::getNum)
                .collect(Collectors.toList());
        
        Map<String, Object> result = new HashMap<>();
        result.put("data1", names);  // X轴数据（分组名称）
        result.put("data2", nums);   // Y轴数据（数量）
        
        return result;
    }
    
    /**
     * 饼状图数据接口
     * 请求地址: /customer/bingAjax
     * 功能: 返回饼状图所需的JSON数据
     */
    @RequestMapping("/bingAjax")
    @ResponseBody
    public Map<String, Object> bingAjax(ReportQuery qo) {
        List<ReportData> reportList = customerService.reportDataAll(qo);
        
        // 提取分组名称
        List<String> names = reportList.stream()
                .map(ReportData::getName)
                .collect(Collectors.toList());
        
        // 转换为饼图所需的格式 [{name: 'xx', value: 123}, ...]
        List<Map<String, Object>> pieData = reportList.stream()
                .map(item -> {
                    Map<String, Object> map = new HashMap<>();
                    map.put("name", item.getName());
                    map.put("value", item.getNum());
                    return map;
                })
                .collect(Collectors.toList());
        
        Map<String, Object> result = new HashMap<>();
        result.put("data1", names);    // 图例数据
        result.put("data2", pieData);  // 饼图数据
        
        return result;
    }
}
