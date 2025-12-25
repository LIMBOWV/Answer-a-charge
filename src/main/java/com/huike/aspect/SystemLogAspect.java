package com.huike.aspect;

import com.alibaba.fastjson.JSON;
import com.huike.entity.Employee;
import com.huike.entity.SystemLog;
import com.huike.service.SystemLogService;
import org.apache.shiro.SecurityUtils;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.After;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;
import java.util.Date;

@Aspect
@Component
public class SystemLogAspect {

    @Autowired
    private SystemLogService systemLogService;

    // 定义切入点：拦截 serviceimpl 包下的所有类的 save, update, delete 开头的方法
    // 排除 SystemLogServiceImpl 自己，防止死循环
    @Pointcut("(execution(* com.huike.service.impl.*ServiceImpl.save*(..)) || " +
              "execution(* com.huike.service.impl.*ServiceImpl.update*(..)) || " +
              "execution(* com.huike.service.impl.*ServiceImpl.delete*(..))) " +
              "&& !execution(* com.huike.service.impl.SystemLogServiceImpl.*(..))")
    public void logPointcut() {}

    @After("logPointcut()")
    public void writeLog(JoinPoint joinPoint) {
        try {
            SystemLog log = new SystemLog();
            
            // 1. 设置时间
            log.setOpTime(new Date());

            // 2. 设置操作人
            Object principal = SecurityUtils.getSubject().getPrincipal();
            if (principal instanceof Employee) {
                log.setOpUser((Employee) principal);
            }

            // 3. 设置IP
            if (RequestContextHolder.getRequestAttributes() != null) {
                HttpServletRequest request = ((ServletRequestAttributes) RequestContextHolder.getRequestAttributes()).getRequest();
                log.setOpIp(request.getRemoteAddr());
            }

            // 4. 设置执行的方法
            String className = joinPoint.getTarget().getClass().getName();
            String methodName = joinPoint.getSignature().getName();
            log.setFunction(className + ":" + methodName);

            // 5. 设置参数 (转JSON，防止过长截取一下)
            Object[] args = joinPoint.getArgs();
            try {
                String params = JSON.toJSONString(args);
                if (params != null && params.length() > 2000) { // 防止爆库
                    params = params.substring(0, 2000);
                }
                log.setParams(params);
            } catch (Exception e) {
                log.setParams("参数序列化失败: " + e.getMessage());
            }

            // 6. 保存
            systemLogService.save(log);
            
        } catch (Exception e) {
            e.printStackTrace();
            // 日志记录失败不应影响主业务
        }
    }
}
