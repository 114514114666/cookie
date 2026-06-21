package com.fr.config;

import com.fr.javaBean.User;
import org.springframework.lang.Nullable;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.ModelAndView;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

public class CustomInterceptor implements HandlerInterceptor {

    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String requestURI = request.getRequestURI();
        System.out.println("请求路径: " + requestURI);
        
        // 直接放行静态资源和登录注册相关页面
        if (requestURI.endsWith(".html") || 
            requestURI.startsWith("/css/") || 
            requestURI.startsWith("/js/") || 
            requestURI.startsWith("/images/") || 
            requestURI.startsWith("/picture/") ||
            requestURI.equals("/") ||
            requestURI.startsWith("/user/login") ||
            requestURI.startsWith("/user/register") ||
            requestURI.startsWith("/goods/") ||
            requestURI.startsWith("/cart/") ||
            requestURI.startsWith("/admin/goods/detail") ||
            requestURI.startsWith("/admin/goods/update") ||
            requestURI.startsWith("/admin/goods/delete") ||
            requestURI.startsWith("/admin/goods/add") ||
            requestURI.startsWith("/admin/goods/save")) {
            System.out.println("直接放行");
            return true;
        }
        
        User user = (User) request.getSession().getAttribute("user");
        System.out.println("当前用户: " + (user != null ? user.getUsername() : "未登录"));
        if (user != null) {
            System.out.println("请求之前,放行");
            return true;
        } else {
            System.out.println("拦截，重定向到登录页");
            request.setAttribute("msg", "您还未登陆");
            request.setCharacterEncoding("UTF-8");
            response.setContentType("text/html;charset=UTF-8");
            response.sendRedirect("/login.html");
            return false;
        }
    }

    public void postHandle(HttpServletRequest request, HttpServletResponse response, Object handler, @Nullable ModelAndView modelAndView) throws Exception {
        System.out.println("请求之后");
    }

    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, @Nullable Exception ex) throws Exception {
        System.out.println("整个请求结束之后");
    }

}
