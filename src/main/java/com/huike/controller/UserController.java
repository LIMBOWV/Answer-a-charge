package com.huike.controller;

import com.google.code.kaptcha.impl.DefaultKaptcha;
import com.huike.entity.Employee;
import com.huike.service.UserService;
import com.huike.util.ReturnObject;
import org.apache.shiro.SecurityUtils;
import org.apache.shiro.authc.UsernamePasswordToken;
import org.apache.shiro.subject.Subject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import javax.imageio.ImageIO;
import javax.servlet.ServletOutputStream;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.awt.image.BufferedImage;

@Controller
@RequestMapping("/user")
public class UserController {

    @Autowired
    private DefaultKaptcha defaultKaptcha;

    @RequestMapping("/captchaImage")
    public void getKaptchaImage(HttpServletRequest request, HttpServletResponse response) throws Exception {
        response.setDateHeader("Expires", 0);
        response.setHeader("Cache-Control", "no-store, no-cache, must-revalidate");
        response.addHeader("Cache-Control", "post-check=0, pre-check=0");
        response.setHeader("Pragma", "no-cache");
        response.setContentType("image/jpeg");

        String capText = defaultKaptcha.createText();
        // 存入 Session
        request.getSession().setAttribute("KAPTCHA_SESSION_KEY", capText);
        
        BufferedImage bi = defaultKaptcha.createImage(capText);
        ServletOutputStream out = response.getOutputStream();
        ImageIO.write(bi, "jpg", out);
        try {
            out.flush();
        } finally {
            out.close();
        }
    }

    /*
    *
    *   a.请求地址 : user/login
        b.请求参数: username、password    (Java是面向对象的语言-----万事万物皆对象)
        c.功能：根据用户输入的用户名密码去数据库中匹配
        d.返回：success、msg
    * */
    @RequestMapping("/login")
    @ResponseBody
    public ReturnObject fanfan(Employee employee, String captcha, HttpServletRequest request){
        // 校验验证码
        String sessionCaptcha = (String) request.getSession().getAttribute("KAPTCHA_SESSION_KEY");
        if (captcha == null || sessionCaptcha == null || !captcha.equalsIgnoreCase(sessionCaptcha)) {
            return new ReturnObject().mark("验证码错误");
        }

        Subject subject = SecurityUtils.getSubject();
        UsernamePasswordToken token = new UsernamePasswordToken(employee.getUsername(),employee.getPassword());
        try{
            subject.login(token);
            return new ReturnObject();
        }catch (Exception e){
            e.printStackTrace();
            return new ReturnObject().mark("亲，用户名或密码不正确");
        }
    }
}
