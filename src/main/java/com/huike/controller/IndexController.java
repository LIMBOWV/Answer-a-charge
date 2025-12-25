package com.huike.controller;

import com.huike.mapper.CustomerMapper;
import com.huike.mapper.EmployeeMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
public class IndexController {

    @Autowired
    private EmployeeMapper employeeMapper;
    @Autowired
    private CustomerMapper customerMapper;

    @RequestMapping("/index")
    public String index(Model model) {
        // 1. 员工总数
        int employeeCount = employeeMapper.countAll();
        // 2. 客户总数
        int customerCount = customerMapper.countAll();
        // 3. 潜在客户数
        int potentialCount = customerMapper.countPotential();
        
        model.addAttribute("employeeCount", employeeCount);
        model.addAttribute("customerCount", customerCount);
        model.addAttribute("potentialCount", potentialCount);
        
        return "index";
    }
}
