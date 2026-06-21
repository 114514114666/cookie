package com.fr.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.fr.javaBean.*;
import com.fr.service.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.ModelAndView;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/cart")
public class CartController {

    @Autowired
    CartService cartService;

    @Autowired
    GoodsService goodsService;

    @Autowired
    OrderService orderService;

    @Autowired
    UserService userService;

    @Autowired
    TypeService typeService;

    @Autowired
    LogService logService;

    private static final int PAGE_SIZE = 5;

    @RequestMapping("/addToCart")
    public ModelAndView addToCart(HttpServletRequest request) {
        ModelAndView modelAndView = new ModelAndView();
        HttpSession session = request.getSession();
        
        User user = (User) session.getAttribute("user");
        if (user == null) {
            modelAndView.addObject("msg", "请先登录！");
            modelAndView.setViewName("login");
            return modelAndView;
        }

        String goodsIdStr = request.getParameter("id");
        String from = request.getParameter("from");
        
        if (goodsIdStr == null || goodsIdStr.isEmpty()) {
            modelAndView.addObject("msg", "商品信息错误！");
            modelAndView.setViewName("forward:/goods/goodsList");
            return modelAndView;
        }

        try {
            int goodsId = Integer.parseInt(goodsIdStr);
            
            QueryWrapper<Goods> goodsQueryWrapper = new QueryWrapper<>();
            goodsQueryWrapper.eq("id", goodsId);
            List<Goods> goodsList = goodsService.findGoods(goodsQueryWrapper);
            
            if (goodsList == null || goodsList.isEmpty()) {
                modelAndView.addObject("msg", "商品不存在！");
                modelAndView.setViewName("forward:/goods/goodsList");
                return modelAndView;
            }
            
            Goods goods = goodsList.get(0);
            
            if (goods.getStock() <= 0) {
                modelAndView.addObject("msg", "商品库存不足！");
                modelAndView.setViewName("forward:/goods/goodsList");
                return modelAndView;
            }
            
            QueryWrapper<Cart> cartQueryWrapper = new QueryWrapper<>();
            cartQueryWrapper.eq("user_name", user.getUsername());
            cartQueryWrapper.eq("good_id", goodsId);
            List<Cart> existingCartList = cartService.findCartList(cartQueryWrapper);
            
            if (existingCartList != null && !existingCartList.isEmpty()) {
                Cart existingCart = existingCartList.get(0);
                existingCart.setAmount(existingCart.getAmount() + 1);
                existingCart.setTotal_price(existingCart.getPrice() * existingCart.getAmount());
                cartService.updateCart(existingCart);
            } else {
                Cart cart = new Cart();
                cart.setGoodId(String.valueOf(goodsId));
                cart.setUserName(user.getUsername());
                cart.setIntro(goods.getIntro());
                cart.setAmount(1);
                float price = Float.parseFloat(goods.getPrice());
                cart.setPrice(price);
                cart.setTotal_price(price);
                cartService.addToCart(cart);
            }
            
            goodsService.decreaseStock(goodsId);
            modelAndView.addObject("msg", "添加购物车成功！");
            // 记录用户添加购物车行为
            try {
                logService.addLog(user.getUsername(), "ADD_TO_CART", 
                    "商品ID=" + goodsId, "用户添加商品到购物车", 
                    request.getRemoteAddr());
            } catch (Exception logEx) {
                System.out.println("[日志] 记录添加购物车失败: " + logEx.getMessage());
            }
            
        } catch (Exception e) {
            e.printStackTrace();
            modelAndView.addObject("msg", "添加购物车失败！");
        }
        
        if ("detail".equals(from)) {
            String goodsId = request.getParameter("id");
            modelAndView.setViewName("forward:/goods/goodsList?id=" + goodsId);
        } else if ("topSell".equals(from)) {
            modelAndView.setViewName("forward:/goods/topSell");
        } else {
            modelAndView.setViewName("forward:/goods/goodsList");
        }
        
        return modelAndView;
    }

    @RequestMapping("/cartList")
    public ModelAndView cartList(HttpServletRequest request, 
                                 @RequestParam(defaultValue = "0") int currentPage) {
        ModelAndView modelAndView = new ModelAndView();
        HttpSession session = request.getSession();
        
        User user = (User) session.getAttribute("user");
        if (user == null) {
            modelAndView.addObject("msg", "请先登录！");
            modelAndView.setViewName("login");
            return modelAndView;
        }
        
        List<CartGoodsDTO> cartGoodsList = cartService.findCartGoodsList(user.getUsername());
        int totalCount = cartGoodsList != null ? cartGoodsList.size() : 0;
        
        int pageCount = totalCount > 0 ? (int) Math.ceil((double) totalCount / PAGE_SIZE) : 1;
        
        if (currentPage < 0) {
            currentPage = 0;
        }
        if (currentPage >= pageCount && pageCount > 0) {
            currentPage = pageCount - 1;
        }
        
        int fromIndex = currentPage * PAGE_SIZE;
        int toIndex = Math.min(fromIndex + PAGE_SIZE, totalCount);
        
        List<CartGoodsDTO> pageList = new ArrayList<>();
        if (cartGoodsList != null && totalCount > 0 && fromIndex < cartGoodsList.size() && fromIndex < toIndex) {
            pageList = cartGoodsList.subList(fromIndex, toIndex);
        }
        
        float totalPrice = 0;
        for (CartGoodsDTO dto : cartGoodsList) {
            totalPrice += dto.getTotalPrice();
        }
        
        List<Type> types = typeService.findTypes(null);
        
        modelAndView.addObject("cartList", pageList);
        modelAndView.addObject("totalCount", totalCount);
        modelAndView.addObject("pageCount", pageCount);
        modelAndView.addObject("currentPage", currentPage);
        modelAndView.addObject("totalPrice", totalPrice);
        modelAndView.addObject("count", totalCount);
        modelAndView.addObject("user", user);
        modelAndView.addObject("types", types);
        modelAndView.setViewName("cartList");
        
        return modelAndView;
    }

    @RequestMapping("/increaseAmount")
    public ModelAndView increaseAmount(HttpServletRequest request) {
        ModelAndView modelAndView = new ModelAndView();
        
        String idStr = request.getParameter("id");
        String currentPageStr = request.getParameter("currentPage");
        int currentPage = 0;
        if (currentPageStr != null && !currentPageStr.isEmpty()) {
            currentPage = Integer.parseInt(currentPageStr);
        }
        
        if (idStr != null && !idStr.isEmpty()) {
            try {
                int id = Integer.parseInt(idStr);
                
                QueryWrapper<Cart> queryWrapper = new QueryWrapper<>();
                queryWrapper.eq("id", id);
                List<Cart> cartList = cartService.findCartList(queryWrapper);
                
                if (cartList != null && !cartList.isEmpty()) {
                    Cart cart = cartList.get(0);
                    int goodsId = Integer.parseInt(cart.getGoodId());
                    
                    QueryWrapper<Goods> goodsQueryWrapper = new QueryWrapper<>();
                    goodsQueryWrapper.eq("id", goodsId);
                    List<Goods> goodsList = goodsService.findGoods(goodsQueryWrapper);
                    
                    if (goodsList != null && !goodsList.isEmpty()) {
                        Goods goods = goodsList.get(0);
                        if (goods.getStock() > 0) {
                            cart.setAmount(cart.getAmount() + 1);
                            cart.setTotal_price(cart.getPrice() * cart.getAmount());
                            cartService.updateCart(cart);
                            goodsService.decreaseStock(goodsId);
                        }
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        
        modelAndView.setViewName("forward:/cart/cartList?currentPage=" + currentPage);
        return modelAndView;
    }

    @RequestMapping("/decreaseAmount")
    public ModelAndView decreaseAmount(HttpServletRequest request) {
        ModelAndView modelAndView = new ModelAndView();
        
        String idStr = request.getParameter("id");
        String currentPageStr = request.getParameter("currentPage");
        int currentPage = 0;
        if (currentPageStr != null && !currentPageStr.isEmpty()) {
            currentPage = Integer.parseInt(currentPageStr);
        }
        
        if (idStr != null && !idStr.isEmpty()) {
            try {
                int id = Integer.parseInt(idStr);
                
                QueryWrapper<Cart> queryWrapper = new QueryWrapper<>();
                queryWrapper.eq("id", id);
                List<Cart> cartList = cartService.findCartList(queryWrapper);
                
                if (cartList != null && !cartList.isEmpty()) {
                    Cart cart = cartList.get(0);
                    if (cart.getAmount() > 1) {
                        int goodsId = Integer.parseInt(cart.getGoodId());
                        cart.setAmount(cart.getAmount() - 1);
                        cart.setTotal_price(cart.getPrice() * cart.getAmount());
                        cartService.updateCart(cart);
                        goodsService.increaseStock(goodsId, 1);
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        
        modelAndView.setViewName("forward:/cart/cartList?currentPage=" + currentPage);
        return modelAndView;
    }

    @RequestMapping("/delete")
    public ModelAndView deleteFromCart(HttpServletRequest request) {
        ModelAndView modelAndView = new ModelAndView();
        
        String idStr = request.getParameter("id");
        String currentPageStr = request.getParameter("currentPage");
        int currentPage = 0;
        if (currentPageStr != null && !currentPageStr.isEmpty()) {
            currentPage = Integer.parseInt(currentPageStr);
        }
        
        if (idStr != null && !idStr.isEmpty()) {
            try {
                int id = Integer.parseInt(idStr);
                
                QueryWrapper<Cart> queryWrapper = new QueryWrapper<>();
                queryWrapper.eq("id", id);
                List<Cart> cartList = cartService.findCartList(queryWrapper);
                String goodsName = "";
                if (cartList != null && !cartList.isEmpty()) {
                    Cart cart = cartList.get(0);
                    int goodsId = Integer.parseInt(cart.getGoodId());
                    int amount = cart.getAmount();
                    goodsName = cart.getIntro() != null ? cart.getIntro() : String.valueOf(goodsId);
                    goodsService.increaseStock(goodsId, amount);
                }
                
                cartService.deleteFromCart(id);
                // 记录用户删除购物车商品行为
                try {
                    HttpSession session = request.getSession();
                    User user = (User) session.getAttribute("user");
                    if (user != null) {
                        logService.addLog(user.getUsername(), "DELETE_FROM_CART", 
                            "购物车ID=" + id, "用户从购物车删除商品", 
                            request.getRemoteAddr());
                    }
                } catch (Exception logEx) {
                    System.out.println("[日志] 记录删除购物车商品失败: " + logEx.getMessage());
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        
        modelAndView.setViewName("forward:/cart/cartList?currentPage=" + currentPage);
        return modelAndView;
    }

    @RequestMapping("/pay")
    public ModelAndView pay(HttpServletRequest request) {
        ModelAndView modelAndView = new ModelAndView();
        HttpSession session = request.getSession();
        
        User user = (User) session.getAttribute("user");
        if (user == null) {
            modelAndView.addObject("msg", "请先登录！");
            modelAndView.setViewName("login");
            return modelAndView;
        }

        try {
            String username = request.getParameter("username");
            String phone = request.getParameter("phone");
            String address = request.getParameter("address");
            int paytype = Integer.parseInt(request.getParameter("paytype"));
            float total = Float.parseFloat(request.getParameter("total"));

            List<CartGoodsDTO> cartGoodsList = cartService.findCartGoodsList(user.getUsername());
            
            if (cartGoodsList == null || cartGoodsList.isEmpty()) {
                modelAndView.addObject("msg", "购物车为空！");
                modelAndView.setViewName("forward:/cart/cartList");
                return modelAndView;
            }

            String orderId = String.valueOf(System.currentTimeMillis());
            
            Order order = new Order();
            order.setId(orderId);
            order.setTotal(total);
            order.setAmount(cartGoodsList.size());
            order.setStatus(2);
            order.setPaytype(paytype);
            order.setName(username);
            order.setPhone(phone);
            order.setAddress(address);
            order.setDatetime(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()));
            order.setUserId(user.getId());
            
            orderService.addOrder(order);

            for (CartGoodsDTO cartGoods : cartGoodsList) {
                OrderItem orderItem = new OrderItem();
                orderItem.setPrice(cartGoods.getPrice());
                orderItem.setAmount(cartGoods.getAmount());
                orderItem.setGoodsId(Integer.parseInt(cartGoods.getGoodId()));
                orderItem.setOrderId(orderId);
                
                orderService.addOrderItem(orderItem);
            }

            cartService.deleteByUserName(user.getUsername());

            modelAndView.addObject("msg", "支付成功！订单号：" + orderId);
            modelAndView.setViewName("redirect:/goods/goodsList");
            // 记录用户支付/购买行为
            try {
                logService.addLog(user.getUsername(), "PAY_ORDER", 
                    "订单ID=" + orderId, "用户支付订单，金额=" + total + "，支付方式=" + (paytype == 0 ? "微信" : "支付宝"), 
                    request.getRemoteAddr());
            } catch (Exception logEx) {
                System.out.println("[日志] 记录支付失败: " + logEx.getMessage());
            }
            
        } catch (Exception e) {
            e.printStackTrace();
            modelAndView.addObject("msg", "支付失败！" + e.getMessage());
            modelAndView.setViewName("redirect:/cart/cartList");
        }
        
        return modelAndView;
    }
}
