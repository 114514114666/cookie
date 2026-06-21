package com.fr.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.fr.javaBean.Delivery;
import com.fr.javaBean.Goods;
import com.fr.javaBean.Order;
import com.fr.javaBean.OrderItem;
import com.fr.javaBean.Rider;
import com.fr.service.DeliveryService;
import com.fr.service.GoodsService;
import com.fr.service.OrderItemService;
import com.fr.service.OrderService;
import com.fr.service.RiderService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.DigestUtils;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.ModelAndView;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 骑手端控制器
 * 处理骑手登录、配送任务管理、个人中心等请求
 */
@Controller
@RequestMapping("/rider")
public class RiderController {

    @Autowired
    private RiderService riderService;

    @Autowired
    private DeliveryService deliveryService;

    @Autowired
    private OrderService orderService;

    @Autowired
    private OrderItemService orderItemService;

    @Autowired
    private GoodsService goodsService;

    // ==================== 登录/登出 ====================

    /**
     * 跳转到骑手登录页面
     */
    @RequestMapping("/login")
    public ModelAndView loginPage() {
        ModelAndView modelAndView = new ModelAndView();
        modelAndView.setViewName("rider/login");
        return modelAndView;
    }

    /**
     * 骑手登录处理
     * 验证用户名密码，将骑手信息存入Session，更新在线状态
     */
    @RequestMapping(value = "/doLogin", method = RequestMethod.POST)
    public ModelAndView doLogin(HttpServletRequest request) {
        ModelAndView modelAndView = new ModelAndView();
        String username = request.getParameter("username");
        String password = request.getParameter("password");

        if (username == null || password == null || username.isEmpty() || password.isEmpty()) {
            modelAndView.addObject("msg", "用户名和密码不能为空！");
            modelAndView.setViewName("rider/login");
            return modelAndView;
        }

        // 验证骑手账号
        Rider rider = riderService.login(username, password);
        if (rider == null) {
            modelAndView.addObject("msg", "用户名或密码错误！");
            modelAndView.setViewName("rider/login");
            return modelAndView;
        }

        // 检查骑手状态是否被禁用
        if (rider.getStatus() != null && rider.getStatus() == 0) {
            modelAndView.addObject("msg", "该账号已被禁用，请联系管理员！");
            modelAndView.setViewName("rider/login");
            return modelAndView;
        }

        // 将骑手信息存入Session
        HttpSession session = request.getSession();
        session.setAttribute("rider", rider);

        // 更新在线状态和登录时间
        riderService.updateOnline(rider.getId(), 1);
        rider.setLoginTime(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()));
        riderService.updateRider(rider);

        modelAndView.setViewName("redirect:/rider/main");
        return modelAndView;
    }

    /**
     * 骑手退出登录
     * 清除Session，更新离线状态
     */
    @RequestMapping("/logout")
    public ModelAndView logout(HttpServletRequest request) {
        HttpSession session = request.getSession();
        Rider rider = (Rider) session.getAttribute("rider");
        if (rider != null) {
            // 更新为离线状态
            riderService.updateOnline(rider.getId(), 0);
        }
        session.removeAttribute("rider");
        ModelAndView modelAndView = new ModelAndView();
        modelAndView.setViewName("redirect:/rider/login");
        return modelAndView;
    }

    // ==================== 主框架 ====================

    /**
     * 骑手端主框架页面
     */
    @RequestMapping("/main")
    public ModelAndView main(HttpServletRequest request) {
        ModelAndView modelAndView = new ModelAndView();
        Rider rider = (Rider) request.getSession().getAttribute("rider");
        if (rider == null) {
            modelAndView.setViewName("redirect:/rider/login");
            return modelAndView;
        }
        modelAndView.addObject("rider", rider);
        modelAndView.setViewName("rider/riderMain");
        return modelAndView;
    }

    // ==================== 工作台 ====================

    /**
     * 工作台首页 - 展示今日数据概览
     * 返回 JSON 数据供前端渲染
     */
    @RequestMapping("/dashboard")
    @ResponseBody
    public Map<String, Object> dashboard(HttpServletRequest request) {
        Map<String, Object> result = new HashMap<>();
        Rider rider = (Rider) request.getSession().getAttribute("rider");
        if (rider == null) {
            result.put("success", false);
            result.put("msg", "未登录");
            return result;
        }

        Integer riderId = rider.getId();

        // 今日数据统计
        int todayDeliveries = deliveryService.countTodayDeliveries(riderId);
        BigDecimal todayIncome = deliveryService.getTodayIncome(riderId);

        // 当前配送中数量
        int deliveringCount = deliveryService.countByRiderAndStatus(riderId, 1);

        // 待接单数量
        int pendingCount = deliveryService.countByRiderAndStatus(riderId, 0);

        result.put("success", true);
        result.put("todayDeliveries", todayDeliveries);
        result.put("todayIncome", todayIncome);
        result.put("deliveringCount", deliveringCount);
        result.put("pendingCount", pendingCount);
        result.put("online", rider.getOnline());
        result.put("rider", rider);

        return result;
    }

    // ==================== 配送单列表 ====================

    /**
     * 配送单列表页面（分 Tab 展示：待接单/配送中/已完成）
     * @param status 配送状态: 0=待接单, 1=配送中, 2=已完成
     */
    @RequestMapping("/delivery/list")
    public ModelAndView deliveryList(HttpServletRequest request) {
        ModelAndView modelAndView = new ModelAndView();
        Rider rider = (Rider) request.getSession().getAttribute("rider");
        if (rider == null) {
            modelAndView.setViewName("redirect:/rider/login");
            return modelAndView;
        }

        String statusParam = request.getParameter("status");
        Integer status = null;
        if (statusParam != null && !statusParam.isEmpty()) {
            try {
                status = Integer.parseInt(statusParam);
            } catch (NumberFormatException ignored) {
            }
        }

        List<Delivery> deliveryList;
        if (status != null) {
            // 按指定状态查询
            deliveryList = deliveryService.findByStatus(rider.getId(), status);
        } else {
            // 查询所有配送单
            deliveryList = deliveryService.findByRiderId(rider.getId());
        }

        modelAndView.addObject("deliveryList", deliveryList);
        modelAndView.addObject("currentStatus", status);
        modelAndView.addObject("rider", rider);
        modelAndView.setViewName("rider/fragments/deliveryList");
        return modelAndView;
    }

    // ==================== 配送单详情 ====================

    /**
     * 配送单详情页面
     * 包含配送信息、订单信息、商品清单等
     */
    @RequestMapping("/delivery/detail/{id}")
    public ModelAndView deliveryDetail(@PathVariable("id") Integer id, HttpServletRequest request) {
        ModelAndView modelAndView = new ModelAndView();
        Rider rider = (Rider) request.getSession().getAttribute("rider");
        if (rider == null) {
            modelAndView.setViewName("redirect:/rider/login");
            return modelAndView;
        }

        // 查询配送单信息
        Delivery delivery = deliveryService.findById(id);
        if (delivery == null) {
            modelAndView.addObject("msg", "配送单不存在！");
            modelAndView.setViewName("rider/riderMain");
            return modelAndView;
        }

        // 查询关联的订单信息
        Map<String, Object> orderDetail = orderService.findOrderDetail(delivery.getOrderId());

        modelAndView.addObject("delivery", delivery);
        modelAndView.addObject("orderDetail", orderDetail);
        modelAndView.addObject("rider", rider);
        modelAndView.setViewName("rider/fragments/deliveryDetail");
        return modelAndView;
    }

    // ==================== 接单操作 ====================

    /**
     * 骑手接单
     * 将配送状态从"待接单(0)"更新为"配送中(1)"，记录取餐时间
     * 限制：一次只能接一个配送中订单
     */
    @RequestMapping(value = "/delivery/accept", method = RequestMethod.POST)
    @ResponseBody
    public Map<String, Object> acceptDelivery(HttpServletRequest request) {
        Map<String, Object> result = new HashMap<>();
        Rider rider = (Rider) request.getSession().getAttribute("rider");
        if (rider == null) {
            result.put("success", false);
            result.put("msg", "未登录");
            return result;
        }

        String idParam = request.getParameter("id");
        if (idParam == null || idParam.isEmpty()) {
            result.put("success", false);
            result.put("msg", "配送单ID不能为空");
            return result;
        }

        try {
            Integer deliveryId = Integer.parseInt(idParam);
            Delivery delivery = deliveryService.findById(deliveryId);

            if (delivery == null) {
                result.put("success", false);
                result.put("msg", "配送单不存在");
                return result;
            }

            if (delivery.getStatus() != 0) {
                result.put("success", false);
                result.put("msg", "该配送单已被处理");
                return result;
            }

            // 限制：一次只能接一个配送中订单
            int deliveringCount = deliveryService.countByRiderAndStatus(rider.getId(), 1);
            if (deliveringCount > 0) {
                result.put("success", false);
                result.put("msg", "您已有配送中的订单，请先完成当前配送");
                return result;
            }

            // 更新配送状态为配送中(1)，记录取餐时间
            delivery.setStatus(1);
            delivery.setPickupTime(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()));
            deliveryService.updateDelivery(delivery);

            // 更新订单状态为已发货(3)
            orderService.updateOrderStatus(delivery.getOrderId(), 3);

            result.put("success", true);
            result.put("msg", "接单成功！");
        } catch (Exception e) {
            e.printStackTrace();
            result.put("success", false);
            result.put("msg", "接单失败：" + e.getMessage());
        }

        return result;
    }

    // ==================== 确认取餐 ====================

    /**
     * 骑手确认取餐
     * 记录取餐时间
     */
    @RequestMapping(value = "/delivery/pickup", method = RequestMethod.POST)
    @ResponseBody
    public Map<String, Object> pickupDelivery(HttpServletRequest request) {
        Map<String, Object> result = new HashMap<>();
        Rider rider = (Rider) request.getSession().getAttribute("rider");
        if (rider == null) {
            result.put("success", false);
            result.put("msg", "未登录");
            return result;
        }

        String idParam = request.getParameter("id");
        if (idParam == null || idParam.isEmpty()) {
            result.put("success", false);
            result.put("msg", "配送单ID不能为空");
            return result;
        }

        try {
            Integer deliveryId = Integer.parseInt(idParam);
            Delivery delivery = deliveryService.findById(deliveryId);

            if (delivery == null) {
                result.put("success", false);
                result.put("msg", "配送单不存在");
                return result;
            }

            if (delivery.getStatus() != 1) {
                result.put("success", false);
                result.put("msg", "当前状态不允许确认取餐");
                return result;
            }

            // 记录取餐时间
            delivery.setPickupTime(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()));
            deliveryService.updateDelivery(delivery);

            result.put("success", true);
            result.put("msg", "已确认取餐！");
        } catch (Exception e) {
            e.printStackTrace();
            result.put("success", false);
            result.put("msg", "确认取餐失败：" + e.getMessage());
        }

        return result;
    }

    // ==================== 确认送达 ====================

    /**
     * 骑手确认送达
     * 更新配送状态为"已送达(2)"，记录送达时间
     * 更新订单状态为"已完成(4)"
     * 更新骑手统计数据（累计配送单量、累计收入）
     */
    @RequestMapping(value = "/delivery/complete", method = RequestMethod.POST)
    @ResponseBody
    public Map<String, Object> completeDelivery(HttpServletRequest request) {
        Map<String, Object> result = new HashMap<>();
        Rider rider = (Rider) request.getSession().getAttribute("rider");
        if (rider == null) {
            result.put("success", false);
            result.put("msg", "未登录");
            return result;
        }

        String idParam = request.getParameter("id");
        if (idParam == null || idParam.isEmpty()) {
            result.put("success", false);
            result.put("msg", "配送单ID不能为空");
            return result;
        }

        try {
            Integer deliveryId = Integer.parseInt(idParam);
            Delivery delivery = deliveryService.findById(deliveryId);

            if (delivery == null) {
                result.put("success", false);
                result.put("msg", "配送单不存在");
                return result;
            }

            if (delivery.getStatus() != 1) {
                result.put("success", false);
                result.put("msg", "当前状态不允许确认送达");
                return result;
            }

            String now = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());

            // 更新配送单状态为已送达(2)，记录送达时间
            delivery.setStatus(2);
            delivery.setDeliveryTime(now);
            // 设置配送费（根据订单金额计算，这里按订单总金额的5%作为配送费）
            Order order = orderService.findOrderList(new QueryWrapper<Order>().eq("id", delivery.getOrderId())).stream().findFirst().orElse(null);
            if (order != null) {
                BigDecimal income = BigDecimal.valueOf(order.getTotal() * 0.05);
                delivery.setRiderIncome(income);
            }
            deliveryService.updateDelivery(delivery);

            // 更新订单状态为已完成(4)
            orderService.updateOrderStatus(delivery.getOrderId(), 4);

            // 更新骑手统计数据（累计配送单量、累计收入）
            Rider updateRider = riderService.findById(rider.getId());
            if (updateRider != null) {
                updateRider.setTotalDeliveries(updateRider.getTotalDeliveries() == null ? 1 : updateRider.getTotalDeliveries() + 1);
                BigDecimal income = delivery.getRiderIncome() != null ? delivery.getRiderIncome() : BigDecimal.ZERO;
                updateRider.setTotalIncome(updateRider.getTotalIncome() == null ? income : updateRider.getTotalIncome().add(income));
                riderService.updateRider(updateRider);
                // 更新Session中的骑手信息
                request.getSession().setAttribute("rider", updateRider);
            }

            result.put("success", true);
            result.put("msg", "确认送达成功！");
        } catch (Exception e) {
            e.printStackTrace();
            result.put("success", false);
            result.put("msg", "确认送达失败：" + e.getMessage());
        }

        return result;
    }

    // ==================== 配送历史 ====================

    /**
     * 配送历史页面
     * 可按日期筛选已完成的配送记录
     */
    @RequestMapping("/delivery/history")
    public ModelAndView deliveryHistory(HttpServletRequest request) {
        ModelAndView modelAndView = new ModelAndView();
        Rider rider = (Rider) request.getSession().getAttribute("rider");
        if (rider == null) {
            modelAndView.setViewName("redirect:/rider/login");
            return modelAndView;
        }

        String startDate = request.getParameter("startDate");
        String endDate = request.getParameter("endDate");

        // 查询已完成的配送记录（status=2）
        List<Delivery> deliveryList;
        if (startDate != null && !startDate.isEmpty() && endDate != null && !endDate.isEmpty()) {
            // 按日期范围筛选
            QueryWrapper<Delivery> queryWrapper = new QueryWrapper<>();
            queryWrapper.eq("rider_id", rider.getId())
                        .eq("status", 2)
                        .ge("delivery_time", startDate + " 00:00:00")
                        .le("delivery_time", endDate + " 23:59:59")
                        .orderByDesc("delivery_time");
            deliveryList = deliveryService.findByRiderId(rider.getId());
            // 手动筛选日期范围
            List<Delivery> filteredList = new ArrayList<>();
            for (Delivery d : deliveryList) {
                if (d.getDeliveryTime() != null && d.getDeliveryTime().compareTo(startDate + " 00:00:00") >= 0
                        && d.getDeliveryTime().compareTo(endDate + " 23:59:59") <= 0) {
                    filteredList.add(d);
                }
            }
            deliveryList = filteredList;
        } else {
            // 查询所有已完成的配送单
            deliveryList = deliveryService.findByStatus(rider.getId(), 2);
        }

        modelAndView.addObject("deliveryList", deliveryList);
        modelAndView.addObject("startDate", startDate);
        modelAndView.addObject("endDate", endDate);
        modelAndView.addObject("rider", rider);
        modelAndView.setViewName("rider/fragments/history");
        return modelAndView;
    }

    // ==================== 个人中心 ====================

    /**
     * 个人中心页面
     * 展示骑手个人信息和业绩概览
     */
    @RequestMapping("/profile")
    public ModelAndView profile(HttpServletRequest request) {
        ModelAndView modelAndView = new ModelAndView();
        Rider rider = (Rider) request.getSession().getAttribute("rider");
        if (rider == null) {
            modelAndView.setViewName("redirect:/rider/login");
            return modelAndView;
        }

        modelAndView.addObject("rider", rider);
        modelAndView.setViewName("rider/fragments/profile");
        return modelAndView;
    }

    // ==================== 业绩统计 ====================

    /**
     * 业绩统计接口
     * 返回骑手的今日业绩和累计业绩数据（JSON）
     */
    @RequestMapping("/statistics")
    @ResponseBody
    public Map<String, Object> statistics(HttpServletRequest request) {
        Map<String, Object> result = new HashMap<>();
        Rider rider = (Rider) request.getSession().getAttribute("rider");
        if (rider == null) {
            result.put("success", false);
            result.put("msg", "未登录");
            return result;
        }

        Integer riderId = rider.getId();

        // 今日数据
        int todayDeliveries = deliveryService.countTodayDeliveries(riderId);
        BigDecimal todayIncome = deliveryService.getTodayIncome(riderId);

        // 累计数据
        Rider fullRider = riderService.findById(riderId);
        int totalDeliveries = fullRider.getTotalDeliveries() != null ? fullRider.getTotalDeliveries() : 0;
        BigDecimal totalIncome = fullRider.getTotalIncome() != null ? fullRider.getTotalIncome() : BigDecimal.ZERO;

        result.put("success", true);
        result.put("todayDeliveries", todayDeliveries);
        result.put("todayIncome", todayIncome);
        result.put("totalDeliveries", totalDeliveries);
        result.put("totalIncome", totalIncome);
        result.put("rating", fullRider.getRating());

        return result;
    }

    // ==================== 上下线操作 ====================

    /**
     * 切换骑手上下线状态
     */
    @RequestMapping(value = "/toggleOnline", method = RequestMethod.POST)
    @ResponseBody
    public Map<String, Object> toggleOnline(HttpServletRequest request) {
        Map<String, Object> result = new HashMap<>();
        Rider rider = (Rider) request.getSession().getAttribute("rider");
        if (rider == null) {
            result.put("success", false);
            result.put("msg", "未登录");
            return result;
        }

        String onlineParam = request.getParameter("online");
        if (onlineParam == null || onlineParam.isEmpty()) {
            result.put("success", false);
            result.put("msg", "参数错误");
            return result;
        }

        try {
            int online = Integer.parseInt(onlineParam);
            riderService.updateOnline(rider.getId(), online);
            rider.setOnline(online);
            request.getSession().setAttribute("rider", rider);

            result.put("success", true);
            result.put("online", online);
            result.put("msg", online == 1 ? "已上线" : "已下线");
        } catch (Exception e) {
            result.put("success", false);
            result.put("msg", "操作失败：" + e.getMessage());
        }

        return result;
    }

    // ==================== 修改密码 ====================

    /**
     * 修改密码
     */
    @RequestMapping(value = "/profile/password", method = RequestMethod.POST)
    @ResponseBody
    public Map<String, Object> changePassword(HttpServletRequest request) {
        Map<String, Object> result = new HashMap<>();
        Rider rider = (Rider) request.getSession().getAttribute("rider");
        if (rider == null) {
            result.put("success", false);
            result.put("msg", "未登录");
            return result;
        }

        String oldPassword = request.getParameter("oldPassword");
        String newPassword = request.getParameter("newPassword");
        String confirmPassword = request.getParameter("confirmPassword");

        if (oldPassword == null || newPassword == null || confirmPassword == null) {
            result.put("success", false);
            result.put("msg", "参数不能为空");
            return result;
        }

        // 验证旧密码（MD5加密后比较）
        if (!DigestUtils.md5DigestAsHex(oldPassword.getBytes()).equals(rider.getPassword())) {
            result.put("success", false);
            result.put("msg", "旧密码不正确");
            return result;
        }

        // 验证新密码一致性
        if (!newPassword.equals(confirmPassword)) {
            result.put("success", false);
            result.put("msg", "两次输入的新密码不一致");
            return result;
        }

        // 新密码MD5加密后更新
        rider.setPassword(DigestUtils.md5DigestAsHex(newPassword.getBytes()));
        riderService.updateRider(rider);
        request.getSession().setAttribute("rider", rider);

        result.put("success", true);
        result.put("msg", "密码修改成功");
        return result;
    }

    // ==================== 内容片段端点（供 AJAX 加载） ====================

    /**
     * 工作台内容片段
     * 返回 dashboard.html 片段，包含今日数据统计
     */
    @RequestMapping("/dashboard/fragment")
    public ModelAndView dashboardFragment(HttpServletRequest request) {
        ModelAndView modelAndView = new ModelAndView();
        Rider rider = (Rider) request.getSession().getAttribute("rider");
        if (rider == null) {
            modelAndView.setViewName("redirect:/rider/login");
            return modelAndView;
        }

        Integer riderId = rider.getId();
        int todayDeliveries = deliveryService.countTodayDeliveries(riderId);
        BigDecimal todayIncome = deliveryService.getTodayIncome(riderId);
        int deliveringCount = deliveryService.countByRiderAndStatus(riderId, 1);
        int pendingCount = deliveryService.countByRiderAndStatus(riderId, 0);

        Map<String, Object> todayStats = new HashMap<>();
        todayStats.put("totalOrders", todayDeliveries);
        todayStats.put("delivering", deliveringCount);
        todayStats.put("completed", todayDeliveries);
        todayStats.put("income", todayIncome != null ? todayIncome : BigDecimal.ZERO);

        modelAndView.addObject("rider", rider);
        modelAndView.addObject("riderOnline", rider.getOnline() != null && rider.getOnline() == 1);
        modelAndView.addObject("todayStats", todayStats);
        modelAndView.setViewName("rider/fragments/dashboard");
        return modelAndView;
    }

    /**
     * 配送单列表内容片段
     * 返回 deliveryList.html 片段，包含按状态筛选的配送单列表
     */
    @RequestMapping("/delivery/list/fragment")
    public ModelAndView deliveryListFragment(HttpServletRequest request) {
        ModelAndView modelAndView = new ModelAndView();
        Rider rider = (Rider) request.getSession().getAttribute("rider");
        if (rider == null) {
            modelAndView.setViewName("redirect:/rider/login");
            return modelAndView;
        }

        String statusParam = request.getParameter("status");
        Integer status = 0;
        if (statusParam != null && !statusParam.isEmpty()) {
            try {
                status = Integer.parseInt(statusParam);
            } catch (NumberFormatException ignored) {
            }
        }

        List<Delivery> deliveryList = deliveryService.findByStatus(rider.getId(), status);

        int pendingCount = deliveryService.countByRiderAndStatus(rider.getId(), 0);
        int deliveringCount = deliveryService.countByRiderAndStatus(rider.getId(), 1);

        modelAndView.addObject("deliveryList", deliveryList);
        modelAndView.addObject("status", status);
        modelAndView.addObject("currentStatus", status);
        modelAndView.addObject("pendingCount", pendingCount);
        modelAndView.addObject("deliveringCount", deliveringCount);
        modelAndView.addObject("rider", rider);
        modelAndView.setViewName("rider/fragments/deliveryList");
        return modelAndView;
    }

    /**
     * 个人中心内容片段
     * 返回 profile.html 片段，包含个人信息和业绩统计
     */
    @RequestMapping("/profile/fragment")
    public ModelAndView profileFragment(HttpServletRequest request) {
        ModelAndView modelAndView = new ModelAndView();
        Rider rider = (Rider) request.getSession().getAttribute("rider");
        if (rider == null) {
            modelAndView.setViewName("redirect:/rider/login");
            return modelAndView;
        }

        // 今日数据
        Integer riderId = rider.getId();
        int todayDeliveries = deliveryService.countTodayDeliveries(riderId);
        BigDecimal todayIncome = deliveryService.getTodayIncome(riderId);

        Map<String, Object> todayStats = new HashMap<>();
        todayStats.put("totalOrders", todayDeliveries);
        todayStats.put("income", todayIncome != null ? todayIncome : BigDecimal.ZERO);

        // 从数据库获取最新骑手数据（累计数据）
        Rider fullRider = riderService.findById(riderId);
        if (fullRider.getTotalIncome() == null) fullRider.setTotalIncome(BigDecimal.ZERO);
        if (fullRider.getTotalDeliveries() == null) fullRider.setTotalDeliveries(0);
        if (fullRider.getRating() == null) fullRider.setRating(BigDecimal.valueOf(5.0));

        modelAndView.addObject("rider", fullRider);
        modelAndView.addObject("todayStats", todayStats);
        modelAndView.setViewName("rider/fragments/profile");
        return modelAndView;
    }

    // ==================== 首页 ====================

    /**
     * 首页内容片段
     * 展示在线状态、数据概览、待接单列表
     */
    @RequestMapping("/home/fragment")
    public ModelAndView homeFragment(HttpServletRequest request) {
        ModelAndView modelAndView = new ModelAndView();
        Rider rider = (Rider) request.getSession().getAttribute("rider");
        if (rider == null) {
            modelAndView.setViewName("redirect:/rider/login");
            return modelAndView;
        }

        Integer riderId = rider.getId();

        // 在线状态
        boolean riderOnline = rider.getOnline() != null && rider.getOnline() == 1;

        // 骑手自己配送中的数量
        int deliveringCount = deliveryService.countByRiderAndStatus(riderId, 1);

        // 今日收入
        BigDecimal todayIncome = deliveryService.getTodayIncome(riderId);
        if (todayIncome == null) todayIncome = BigDecimal.ZERO;

        // 多表联查可接取订单
        List<Map<String, Object>> pendingList = deliveryService.findAvailableOrders();
        int pendingCount = pendingList != null ? pendingList.size() : 0;

        modelAndView.addObject("riderOnline", riderOnline);
        modelAndView.addObject("pendingCount", pendingCount);
        modelAndView.addObject("deliveringCount", deliveringCount);
        modelAndView.addObject("todayIncome", todayIncome);
        modelAndView.addObject("pendingList", pendingList);
        modelAndView.setViewName("rider/fragments/home");
        return modelAndView;
    }

    // ==================== 收入页面 ====================

    /**
     * 骑手接单
     * 处理骑手从首页接取的订单，支持以下情况：
     * 1. 订单已有配送记录(delivery存在) → 更新配送单为当前骑手，状态设为配送中
     * 2. 订单无配送记录 → 创建新的配送单，关联当前骑手
     */
    @RequestMapping("/order/accept")
    @ResponseBody
    public Map<String, Object> acceptOrder(HttpServletRequest request, String orderId) {
        Map<String, Object> result = new HashMap<>();
        Rider rider = (Rider) request.getSession().getAttribute("rider");
        if (rider == null) {
            result.put("success", false);
            result.put("message", "未登录");
            return result;
        }

        // 检查骑手是否已有配送中的订单（一次只能接一单）
        int deliveringCount = deliveryService.countByRiderAndStatus(rider.getId(), 1);
        if (deliveringCount > 0) {
            result.put("success", false);
            result.put("message", "您已有配送中的订单，请完成当前配送后再接新单");
            return result;
        }

        try {
            // 查询是否已有配送记录
            Delivery delivery = deliveryService.findByOrderId(orderId);

            if (delivery == null) {
                // 情况1：无配送记录，创建新配送单
                delivery = new Delivery();
                delivery.setOrderId(orderId);
                delivery.setRiderId(rider.getId());
                delivery.setStatus(1); // 配送中
                delivery.setPickupTime(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()));
                delivery.setAssignTime(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()));
                // 默认配送费，或从订单信息获取
                delivery.setRiderIncome(new BigDecimal("5.00"));
                deliveryService.addDelivery(delivery);
            } else if (delivery.getStatus() == 0) {
                // 情况2：已有配送记录且待接单，更新为当前骑手
                delivery.setRiderId(rider.getId());
                delivery.setStatus(1); // 配送中
                delivery.setPickupTime(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()));
                deliveryService.updateDelivery(delivery);
            } else {
                result.put("success", false);
                result.put("message", "该订单已被接取，无法重复接单");
                return result;
            }

            // 更新订单状态为已发货（如果还没发货）
            orderService.updateOrderStatus(orderId, 3);

            result.put("success", true);
            result.put("message", "接单成功");
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "接单失败：" + e.getMessage());
        }
        return result;
    }

    // ==================== 收入页面 ====================

    /**
     * 收入页面内容片段
     * 展示今日收入、本月收入、累计收入和配送明细
     */
    @RequestMapping("/income/fragment")
    public ModelAndView incomeFragment(HttpServletRequest request) {
        ModelAndView modelAndView = new ModelAndView();
        Rider rider = (Rider) request.getSession().getAttribute("rider");
        if (rider == null) {
            modelAndView.setViewName("redirect:/rider/login");
            return modelAndView;
        }

        Integer riderId = rider.getId();

        // 今日收入
        BigDecimal todayIncome = deliveryService.getTodayIncome(riderId);
        if (todayIncome == null) todayIncome = BigDecimal.ZERO;

        // 今日配送单数
        int todayDeliveries = deliveryService.countTodayDeliveries(riderId);

        // 本月收入
        BigDecimal monthIncome = deliveryService.getMonthIncome(riderId);
        if (monthIncome == null) monthIncome = BigDecimal.ZERO;

        // 累计数据从 rider 表获取
        Rider fullRider = riderService.findById(riderId);
        int totalDeliveries = fullRider.getTotalDeliveries() != null ? fullRider.getTotalDeliveries() : 0;
        BigDecimal totalIncome = fullRider.getTotalIncome() != null ? fullRider.getTotalIncome() : BigDecimal.ZERO;

        // 今日配送明细
        List<Delivery> deliveryList = deliveryService.findTodayDeliveries(riderId);

        modelAndView.addObject("todayIncome", todayIncome);
        modelAndView.addObject("todayDeliveries", todayDeliveries);
        modelAndView.addObject("monthIncome", monthIncome);
        modelAndView.addObject("totalDeliveries", totalDeliveries);
        modelAndView.addObject("totalIncome", totalIncome);
        modelAndView.addObject("deliveryList", deliveryList);
        modelAndView.setViewName("rider/fragments/income");
        return modelAndView;
    }

    // ==================== 消息通知页面 ====================

    /**
     * 消息通知页面内容片段
     * 展示骑手的通知消息列表（配送分配、完成、系统消息等）
     */
    @RequestMapping("/notifications/fragment")
    public ModelAndView notificationsFragment(HttpServletRequest request) {
        ModelAndView modelAndView = new ModelAndView();
        Rider rider = (Rider) request.getSession().getAttribute("rider");
        if (rider == null) {
            modelAndView.setViewName("redirect:/rider/login");
            return modelAndView;
        }

        Integer riderId = rider.getId();

        // 从配送记录生成通知列表
        List<Map<String, Object>> notifications = new ArrayList<>();

        // 获取今日完成的配送单（生成为收入通知）
        List<Delivery> todayDeliveries = deliveryService.findTodayDeliveries(riderId);

        // 配送完成通知
        for (Delivery d : todayDeliveries) {
            Map<String, Object> notif = new HashMap<>();
            notif.put("type", "income");
            notif.put("content", "订单 " + d.getOrderId() + " 配送完成，收入 ¥" +
                    (d.getRiderIncome() != null ? d.getRiderIncome().setScale(2) : "0.00"));
            // deliveryTime 是 String 类型，直接取前16个字符（yyyy-MM-dd HH:mm）
            notif.put("createTime", d.getDeliveryTime() != null && d.getDeliveryTime().length() >= 16 ? d.getDeliveryTime().substring(0, 16) : "--");
            notif.put("read", true);
            notifications.add(notif);
        }

        // 获取配送中 / 待接单的配送单（生成订单通知）
        List<Delivery> pendingDeliveries = deliveryService.findByStatus(riderId, 0);
        for (Delivery d : pendingDeliveries) {
            Map<String, Object> notif = new HashMap<>();
            notif.put("type", "order");
            notif.put("content", "您有新的配送订单 " + d.getOrderId() + "，请及时接单");
            notif.put("createTime", d.getCreateTime() != null && d.getCreateTime().length() >= 16 ? d.getCreateTime().substring(0, 16) : "--");
            notif.put("read", false);
            notifications.add(notif);
        }

        List<Delivery> deliveringList = deliveryService.findByStatus(riderId, 1);
        for (Delivery d : deliveringList) {
            Map<String, Object> notif = new HashMap<>();
            notif.put("type", "order");
            notif.put("content", "订单 " + d.getOrderId() + " 配送中，请尽快送达");
            notif.put("createTime", d.getCreateTime() != null && d.getCreateTime().length() >= 16 ? d.getCreateTime().substring(0, 16) : "--");
            notif.put("read", true);
            notifications.add(notif);
        }

        // 按时间倒序排列
        notifications.sort((a, b) -> {
            String ta = (String) a.get("createTime");
            String tb = (String) b.get("createTime");
            return tb.compareTo(ta);
        });

        modelAndView.addObject("notifications", notifications);
        modelAndView.setViewName("rider/fragments/notifications");
        return modelAndView;
    }
}