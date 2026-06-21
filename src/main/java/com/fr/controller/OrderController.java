package com.fr.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.fr.javaBean.Cart;
import com.fr.javaBean.Goods;
import com.fr.javaBean.Order;
import com.fr.javaBean.OrderItem;
import com.fr.javaBean.Type;
import com.fr.javaBean.User;
import com.fr.service.CartService;
import com.fr.service.GoodsService;
import com.fr.service.LogService;
import com.fr.service.OrderItemService;
import com.fr.service.OrderService;
import com.fr.service.TypeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.ModelAndView;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/order")
public class OrderController {

    @Autowired
    OrderService orderService;

    @Autowired
    OrderItemService orderItemService;

    @Autowired
    GoodsService goodsService;

    @Autowired
    CartService cartService;

    @Autowired
    TypeService typeService;

    @Autowired
    LogService logService;

    @RequestMapping("/orderList")
    public ModelAndView orderList(HttpServletRequest request) {
        ModelAndView modelAndView = new ModelAndView();
        HttpSession session = request.getSession();
        
        User user = (User) session.getAttribute("user");
        if (user == null) {
            modelAndView.addObject("msg", "请先登录！");
            modelAndView.setViewName("login");
            return modelAndView;
        }

        String currentPageStr = request.getParameter("currentPage");
        int currentPage = 0;
        if (currentPageStr != null && !currentPageStr.isEmpty()) {
            currentPage = Integer.parseInt(currentPageStr);
        }
        int pageSize = 5;

        String orderId = request.getParameter("orderId");
        String receiverName = request.getParameter("receiverName");

        QueryWrapper<Order> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("user_id", user.getId());
        
        if (orderId != null && !orderId.isEmpty()) {
            queryWrapper.eq("id", orderId);
        }
        
        if (receiverName != null && !receiverName.isEmpty()) {
            queryWrapper.like("name", receiverName);
        }
        
        queryWrapper.orderByDesc("datetime");
        
        List<Order> orderList = orderService.findOrderList(queryWrapper);
        int totalCount = orderList.size();
        int pageCount = (int) Math.ceil((double) totalCount / pageSize);
        
        if (currentPage >= pageCount && pageCount > 0) {
            currentPage = pageCount - 1;
        }

        int start = currentPage * pageSize;
        int end = Math.min(start + pageSize, orderList.size());
        List<Order> pageList = new ArrayList<>();
        if (totalCount > 0 && start < orderList.size()) {
            pageList = orderList.subList(start, end);
        }

        List<Type> types = typeService.findTypes(null);
        
        modelAndView.addObject("orderList", pageList);
        modelAndView.addObject("currentPage", currentPage);
        modelAndView.addObject("pageCount", pageCount);
        modelAndView.addObject("totalCount", totalCount);
        modelAndView.addObject("orderId", orderId);
        modelAndView.addObject("receiverName", receiverName);
        modelAndView.addObject("types", types);
        modelAndView.setViewName("admin/myOrder");

        return modelAndView;
    }

    @RequestMapping("/orderDetail")
    public ModelAndView orderDetail(HttpServletRequest request) {
        ModelAndView modelAndView = new ModelAndView();
        HttpSession session = request.getSession();
        
        User user = (User) session.getAttribute("user");
        if (user == null) {
            modelAndView.addObject("msg", "请先登录！");
            modelAndView.setViewName("login");
            return modelAndView;
        }

        String orderId = request.getParameter("id");
        String currentPageStr = request.getParameter("currentPage");
        int currentPage = 0;
        if (currentPageStr != null && !currentPageStr.isEmpty()) {
            currentPage = Integer.parseInt(currentPageStr);
        }
        int pageSize = 5;

        if (orderId == null || orderId.isEmpty()) {
            modelAndView.addObject("msg", "订单ID不能为空！");
            modelAndView.setViewName("redirect:/order/orderList");
            return modelAndView;
        }

        QueryWrapper<OrderItem> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("order_id", orderId);
        List<OrderItem> orderItemList = orderItemService.findOrderItemList(queryWrapper);

        List<Map<String, Object>> goodsList = new ArrayList<>();
        for (OrderItem item : orderItemList) {
            QueryWrapper<Goods> goodsQueryWrapper = new QueryWrapper<>();
            goodsQueryWrapper.eq("id", item.getGoodsId());
            List<Goods> goodsResult = goodsService.findGoods(goodsQueryWrapper);
            
            if (!goodsResult.isEmpty()) {
                Goods goods = goodsResult.get(0);
                Map<String, Object> map = new HashMap<>();
                map.put("id", goods.getId());
                map.put("name", goods.getName());
                map.put("price", goods.getPrice());
                map.put("cover", goods.getCover());
                map.put("intro", goods.getIntro());
                map.put("amount", item.getAmount());
                goodsList.add(map);
            }
        }

        QueryWrapper<Order> orderQueryWrapper = new QueryWrapper<>();
        orderQueryWrapper.eq("user_id", user.getId());
        orderQueryWrapper.orderByDesc("datetime");
        List<Order> orderList = orderService.findOrderList(orderQueryWrapper);

        int totalCount = orderList.size();
        int pageCount = (int) Math.ceil((double) totalCount / pageSize);
        
        if (currentPage >= pageCount && pageCount > 0) {
            currentPage = pageCount - 1;
        }
        
        int start = currentPage * pageSize;
        int end = Math.min(start + pageSize, orderList.size());
        List<Order> pageList = new ArrayList<>();
        if (totalCount > 0 && start < orderList.size()) {
            pageList = orderList.subList(start, end);
        }

        List<Type> types = typeService.findTypes(null);
        
        modelAndView.addObject("orderList", orderList);
        modelAndView.addObject("goodsList", goodsList);
        modelAndView.addObject("currentPage", currentPage);
        modelAndView.addObject("pageCount", pageCount);
        modelAndView.addObject("totalCount", totalCount);
        modelAndView.addObject("types", types);
        modelAndView.setViewName("admin/myOrder");
        // 记录用户查看订单详情行为
        try {
            logService.addLog(user.getUsername(), "VIEW_ORDER", 
                "订单ID=" + orderId, "用户查看订单详情", 
                request.getRemoteAddr());
        } catch (Exception logEx) {
            System.out.println("[日志] 记录查看订单失败: " + logEx.getMessage());
        }

        return modelAndView;
    }

    @RequestMapping("/orderUpdate")
    public ModelAndView orderUpdate(HttpServletRequest request) {
        ModelAndView modelAndView = new ModelAndView();
        HttpSession session = request.getSession();
        
        User user = (User) session.getAttribute("user");
        if (user == null) {
            modelAndView.addObject("msg", "请先登录！");
            modelAndView.setViewName("login");
            return modelAndView;
        }

        String orderId = request.getParameter("id");
        String statusStr = request.getParameter("status");
        String currentPageStr = request.getParameter("currentPage");
        int currentPage = 0;
        if (currentPageStr != null && !currentPageStr.isEmpty()) {
            currentPage = Integer.parseInt(currentPageStr);
        }
        
        if (orderId == null || orderId.isEmpty() || statusStr == null || statusStr.isEmpty()) {
            modelAndView.addObject("msg", "参数错误！");
            modelAndView.setViewName("redirect:/order/orderList?currentPage=" + currentPage);
            return modelAndView;
        }

        try {
            int status = Integer.parseInt(statusStr);
            
            QueryWrapper<Order> queryWrapper = new QueryWrapper<>();
            queryWrapper.eq("id", orderId);
            List<Order> orderList = orderService.findOrderList(queryWrapper);
            
            if (!orderList.isEmpty()) {
                Order order = orderList.get(0);
                order.setStatus(status);
                orderService.updateOrder(order);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        modelAndView.setViewName("redirect:/order/orderList?currentPage=" + currentPage);
        return modelAndView;
    }

    @RequestMapping("/cancelOrder")
    @org.springframework.transaction.annotation.Transactional
    public ModelAndView cancelOrder(HttpServletRequest request) {
        ModelAndView modelAndView = new ModelAndView();
        HttpSession session = request.getSession();
        
        User user = (User) session.getAttribute("user");
        if (user == null) {
            modelAndView.addObject("msg", "请先登录！");
            modelAndView.setViewName("login");
            return modelAndView;
        }

        String orderId = request.getParameter("id");
        String currentPageStr = request.getParameter("currentPage");
        int currentPage = 0;
        if (currentPageStr != null && !currentPageStr.isEmpty()) {
            currentPage = Integer.parseInt(currentPageStr);
        }

        if (orderId == null || orderId.isEmpty()) {
            modelAndView.addObject("msg", "订单ID不能为空！");
            modelAndView.setViewName("redirect:/order/orderList?currentPage=" + currentPage);
            return modelAndView;
        }

        try {
            QueryWrapper<OrderItem> orderItemQueryWrapper = new QueryWrapper<>();
            orderItemQueryWrapper.eq("order_id", orderId);
            List<OrderItem> orderItemList = orderItemService.findOrderItemList(orderItemQueryWrapper);
            
            System.out.println("取消订单: orderId=" + orderId + ", 订单项数量=" + (orderItemList != null ? orderItemList.size() : 0));

            if (orderItemList == null || orderItemList.isEmpty()) {
                modelAndView.addObject("msg", "未找到订单商品信息！");
                modelAndView.setViewName("redirect:/order/orderList?currentPage=" + currentPage);
                return modelAndView;
            }

            for (OrderItem item : orderItemList) {
                System.out.println("处理商品: goodsId=" + item.getGoodsId() + ", amount=" + item.getAmount());
                
                QueryWrapper<Goods> goodsQueryWrapper = new QueryWrapper<>();
                goodsQueryWrapper.eq("id", item.getGoodsId());
                List<Goods> goodsResult = goodsService.findGoods(goodsQueryWrapper);
                
                if (!goodsResult.isEmpty()) {
                    Goods goods = goodsResult.get(0);
                    System.out.println("找到商品: " + goods.getName());
                    
                    QueryWrapper<Cart> cartQueryWrapper = new QueryWrapper<>();
                    cartQueryWrapper.eq("user_name", user.getUsername());
                    cartQueryWrapper.eq("good_id", String.valueOf(item.getGoodsId()));
                    List<Cart> existingCartList = cartService.findCartList(cartQueryWrapper);
                    
                    if (existingCartList != null && !existingCartList.isEmpty()) {
                        Cart existingCart = existingCartList.get(0);
                        existingCart.setAmount(existingCart.getAmount() + item.getAmount());
                        existingCart.setTotal_price(existingCart.getPrice() * existingCart.getAmount());
                        cartService.updateCart(existingCart);
                        System.out.println("更新购物车成功");
                    } else {
                        Cart cart = new Cart();
                        cart.setGoodId(String.valueOf(item.getGoodsId()));
                        cart.setUserName(user.getUsername());
                        cart.setIntro(goods.getIntro());
                        cart.setAmount(item.getAmount());
                        cart.setPrice(item.getPrice());
                        cart.setTotal_price(item.getPrice() * item.getAmount());
                        cartService.addToCart(cart);
                        System.out.println("添加购物车成功");
                    }
                    
                    goodsService.increaseStock(item.getGoodsId(), item.getAmount());
                    System.out.println("库存已恢复");
                } else {
                    System.out.println("未找到商品: goodsId=" + item.getGoodsId());
                }
            }

            orderItemService.deleteByOrderId(orderId);
            orderService.deleteOrder(orderId);
            System.out.println("订单已删除");
            
        } catch (Exception e) {
            e.printStackTrace();
            modelAndView.addObject("msg", "取消订单失败！错误：" + e.getMessage());
            modelAndView.setViewName("redirect:/order/orderList?currentPage=" + currentPage);
            return modelAndView;
        }

        modelAndView.addObject("msg", "订单已取消，商品已退回购物车！");
        modelAndView.setViewName("redirect:/cart/cartList");
        // 记录用户取消订单行为
        try {
            logService.addLog(user.getUsername(), "CANCEL_ORDER", 
                "订单ID=" + orderId, "用户取消订单", 
                request.getRemoteAddr());
        } catch (Exception logEx) {
            System.out.println("[日志] 记录取消订单失败: " + logEx.getMessage());
        }
        return modelAndView;
    }

    /**
     * 提交订单评价
     * @param orderId 订单ID
     * @param rating 评分（1-5）
     * @param review 评价内容（可选）
     */
    @RequestMapping("/submitReview")
    @ResponseBody
    public Map<String, Object> submitReview(HttpServletRequest request) {
        Map<String, Object> result = new HashMap<>();
        HttpSession session = request.getSession();
        
        User user = (User) session.getAttribute("user");
        if (user == null) {
            result.put("success", false);
            result.put("message", "请先登录");
            return result;
        }

        String orderId = request.getParameter("orderId");
        String ratingStr = request.getParameter("rating");
        String review = request.getParameter("review");

        if (orderId == null || orderId.isEmpty()) {
            result.put("success", false);
            result.put("message", "订单ID不能为空");
            return result;
        }

        if (ratingStr == null || ratingStr.isEmpty()) {
            result.put("success", false);
            result.put("message", "请选择评分");
            return result;
        }

        try {
            int rating = Integer.parseInt(ratingStr);
            if (rating < 1 || rating > 5) {
                result.put("success", false);
                result.put("message", "评分范围为1-5星");
                return result;
            }

            // 查询订单，验证订单属于当前用户且已完成
            QueryWrapper<Order> orderQuery = new QueryWrapper<>();
            orderQuery.eq("id", orderId).eq("user_id", user.getId());
            List<Order> orderList = orderService.findOrderList(orderQuery);
            
            if (orderList.isEmpty()) {
                result.put("success", false);
                result.put("message", "订单不存在或不属于当前用户");
                return result;
            }

            Order order = orderList.get(0);
            if (order.getStatus() != 4) {
                result.put("success", false);
                result.put("message", "只能对已完成的订单进行评价");
                return result;
            }

            if (order.getRating() != null) {
                result.put("success", false);
                result.put("message", "该订单已评价过了");
                return result;
            }

            // 更新评价信息
            order.setRating(rating);
            order.setReview(review != null ? review.trim() : "");
            order.setReviewTime(new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new java.util.Date()));
            orderService.updateOrder(order);

            result.put("success", true);
            result.put("message", "评价成功，感谢您的反馈！");

            // 记录评价日志
            try {
                logService.addLog(user.getUsername(), "SUBMIT_REVIEW", 
                    "订单ID=" + orderId, "用户提交评价，评分=" + rating, 
                    request.getRemoteAddr());
            } catch (Exception logEx) {
                System.out.println("[日志] 记录评价失败: " + logEx.getMessage());
            }

        } catch (NumberFormatException e) {
            result.put("success", false);
            result.put("message", "评分格式错误");
        } catch (Exception e) {
            e.printStackTrace();
            result.put("success", false);
            result.put("message", "评价提交失败: " + e.getMessage());
        }

        return result;
    }
}
