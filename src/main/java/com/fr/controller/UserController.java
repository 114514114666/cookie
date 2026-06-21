package com.fr.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.fr.javaBean.User;
import com.fr.service.LogService;
import com.fr.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.ModelAndView;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import javax.validation.Valid;
import java.util.List;

@Controller
@RequestMapping("/user")
public class UserController {

    @Autowired
    private UserService userService;
    
    @Autowired
    private LogService logService;

    @RequestMapping("/login")
    public ModelAndView userLogin(HttpServletRequest request) {

        ModelAndView modelAndView = new ModelAndView();

        HttpSession session = request.getSession(true);
        System.out.println(session);
        //int succ = 0;

        String username = request.getParameter("username");//就是form表单里的 name="username"的文本输入框
        String pwd = request.getParameter("passwd");

        if (username != null && pwd != null && !"".equals(username.trim()) && !"".equals(pwd.trim())) {

            QueryWrapper<User> userQuery = new QueryWrapper<>();
            userQuery.eq("username", username);
            userQuery.eq("password", pwd);

            List<User> users = userService.findUsers(userQuery);
            if (users == null || users.size() == 0) {
                session.invalidate();
                modelAndView.addObject("msg", "用户名或者密码错误！");
                modelAndView.setViewName("login");

            } else {
                session.setAttribute("user", users.get(0));
                modelAndView.addObject("users", users.get(0));

                // 判断是否是管理员
                User user = users.get(0);
                if ("1".equals(user.getIsadmin())) {
                    // 管理员跳转到管理员后台
                    modelAndView.setViewName("admin/adminMain");
                    // 记录管理员登录日志
                    try {
                        logService.addLog(user.getUsername(), "LOGIN", 
                            "admin login", "管理员登录系统", 
                            request.getRemoteAddr());
                    } catch (Exception logEx) {
                        System.out.println("[登录日志] 记录失败: " + logEx.getMessage());
                    }
                } else {
                    // 普通用户跳转到前台首页
                    modelAndView.setViewName("forward:/goods/goodsList");
                    // 记录普通用户登录日志
                    try {
                        logService.addLog(user.getUsername(), "USER_LOGIN", 
                            "user login", "用户登录系统", 
                            request.getRemoteAddr());
                    } catch (Exception logEx) {
                        System.out.println("[登录日志] 记录失败: " + logEx.getMessage());
                    }
                }
            }
        } else {
            modelAndView.addObject("msg", "请输入用户名或者密码！");
            modelAndView.setViewName("login");
        }

        return modelAndView;


    }

    @RequestMapping("/register")
    public ModelAndView registerUser(@Valid HttpServletRequest request) {

        ModelAndView modelAndView = new ModelAndView();

        String username = request.getParameter("username");

        String email = request.getParameter("email");
        String passwd = request.getParameter("passwd");
        String receiveName = request.getParameter("receiveName");
        String receivePhone = request.getParameter("receivePhone");
        String receiveAddress = request.getParameter("receiveAddress");
        int succ = 0;
        //实例化user
        User user = new User(0, username, email, passwd, receiveName, receivePhone, receiveAddress, "1", "0");
        //调用数据库添加数据
        int result = userService.addUser(user);

        if (result > 0) {
            modelAndView.addObject("msg2", "注册成功！");
            succ = 1;
            modelAndView.addObject("succ", succ);
            modelAndView.setViewName("/../login");
            // 记录用户注册行为
            try {
                logService.addLog(username, "USER_REGISTER", 
                    "username=" + username, "用户注册账号", 
                    request.getRemoteAddr());
            } catch (Exception logEx) {
                System.out.println("[日志] 记录注册失败: " + logEx.getMessage());
            }
        } else {
            modelAndView.addObject("msg2", "系统繁忙，请稍后再试！");
            modelAndView.addObject("succ", succ);
            modelAndView.setViewName("/../register");
        }

        return modelAndView;
    }

    @RequestMapping("/loginout")
    public ModelAndView loginout(HttpServletRequest request){

        ModelAndView modelAndView = new ModelAndView();

        // 记录用户退出登录行为
        try {
            User currentUser = (User) request.getSession().getAttribute("user");
            if (currentUser != null) {
                String actionType = "1".equals(currentUser.getIsadmin()) ? "LOGOUT" : "USER_LOGOUT";
                String desc = "1".equals(currentUser.getIsadmin()) ? "管理员退出登录" : "用户退出登录";
                logService.addLog(currentUser.getUsername(), actionType, 
                    "user logout", desc, 
                    request.getRemoteAddr());
            }
        } catch (Exception logEx) {
            System.out.println("[日志] 记录退出登录失败: " + logEx.getMessage());
        }

        request.getSession().removeAttribute("user");

        modelAndView.setViewName("login");

        return  modelAndView;

    }
}
