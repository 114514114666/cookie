package com.fr.interceptor;

import com.fr.javaBean.Rider;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * 骑手端登录拦截器
 * 检查骑手是否已登录，未登录则重定向到登录页
 * 放行规则：登录页、登录请求、静态资源
 */
public class RiderInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String requestURI = request.getRequestURI();
        System.out.println("[骑手端拦截器] 请求路径: " + requestURI);

        // 直接放行登录相关请求和静态资源
        if (requestURI.equals("/rider/login") || requestURI.equals("/rider/doLogin") ||
            requestURI.startsWith("/css/") || requestURI.startsWith("/js/") ||
            requestURI.startsWith("/images/") || requestURI.startsWith("/picture/")) {
            return true;
        }

        // 检查Session中是否有骑手信息
        Rider rider = (Rider) request.getSession().getAttribute("rider");
        if (rider != null) {
            System.out.println("[骑手端拦截器] 骑手已登录: " + rider.getUsername());
            return true;
        }

        // 未登录，重定向到骑手登录页
        System.out.println("[骑手端拦截器] 未登录，重定向到登录页");
        response.setContentType("text/html;charset=UTF-8");
        response.sendRedirect("/rider/login");
        return false;
    }
}