package com.fr.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.fr.javaBean.Cart;
import com.fr.javaBean.Goods;
import com.fr.javaBean.Type;
import com.fr.javaBean.User;
import com.fr.service.CartService;
import com.fr.service.GoodsService;
import com.fr.service.LogService;
import com.fr.service.OrderItemService;
import com.fr.service.TypeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.ModelAndView;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/goods")
public class GoodsController {

    @Autowired
    GoodsService goodsService;
    @Autowired
    TypeService typeService;
    @Autowired
    CartService cartService;
    @Autowired
    OrderItemService orderItemService;
    @Autowired
    LogService logService;

    @RequestMapping("/goodsList")
    public ModelAndView findGoods(HttpServletRequest request){
        //获取所有的商品
        ModelAndView modelAndView = new ModelAndView();
        //根据名字搜索
        String name = request.getParameter("name");
        //查看商品详情 通过ID搜索
        String id = request.getParameter("id");
        //根据类别查找
        String typeid = request.getParameter("typeid");// 1 2 4
        QueryWrapper<Goods> goodsQueryWrapper = new QueryWrapper<>();

        //根据商品类别查询
        if (typeid!=null&&!"".equals(typeid.trim())){
            goodsQueryWrapper.eq("type_id",typeid);
        }
        //根据商品名称查询
        if (name!=null&&!"".equals(name.trim())){
            goodsQueryWrapper.like("name",name);
        }

        if (id!=null){
            goodsQueryWrapper.eq("id",id);
        }

       List<Goods> goodsList = goodsService.findGoods(goodsQueryWrapper);

       List<Type> types =  typeService.findTypes(null);
       
       // 创建type_id到type_name的映射
       Map<Integer, String> typeMap = new HashMap<>();
       if (types != null) {
           for (Type type : types) {
               typeMap.put(type.getId(), type.getName());
           }
       }
       
       // 获取购物车数量
       long cartCount = 0;
       HttpSession session = request.getSession();
       User user = (User) session.getAttribute("user");
       if (user != null) {
           QueryWrapper<Cart> cartQueryWrapper = new QueryWrapper<>();
           cartQueryWrapper.eq("user_name", user.getUsername());
           cartCount = cartService.findCartCount(cartQueryWrapper);
       }
       
       modelAndView.addObject("goodsList",goodsList);
       modelAndView.addObject("types",types);
       modelAndView.addObject("typeMap", typeMap);
       modelAndView.addObject("count", cartCount);

       if (id!=null){//查看详情
           modelAndView.setViewName("admin/goodsDetail");
           // 记录用户查看商品详情行为
           try {
               if (user != null) {
                   String goodsName = goodsList.isEmpty() ? String.valueOf(id) : goodsList.get(0).getName();
                   logService.addLog(user.getUsername(), "VIEW_GOODS",
                       "商品ID=" + id, "浏览商品详情：" + goodsName,
                       request.getRemoteAddr());
               }
           } catch (Exception logEx) {
               System.out.println("[日志] 记录浏览商品失败: " + logEx.getMessage());
           }
       }else {
           modelAndView.setViewName("index");
       }
       return  modelAndView;

    }

    @RequestMapping("/topSell")
    public ModelAndView topSell(HttpServletRequest request) {
        ModelAndView modelAndView = new ModelAndView();
        HttpSession session = request.getSession();
        
        String name = request.getParameter("name");
        
        List<Map<String, Object>> topGoodsList = orderItemService.getTopSellingGoodsWithInfo();
        
        if (name != null && !name.trim().isEmpty()) {
            topGoodsList = topGoodsList.stream()
                .filter(item -> {
                    String goodsName = (String) item.get("name");
                    return goodsName != null && goodsName.toLowerCase().contains(name.toLowerCase());
                })
                .collect(java.util.stream.Collectors.toList());
        }
        
        List<Type> types = typeService.findTypes(null);
        
        long cartCount = 0;
        User user = (User) session.getAttribute("user");
        if (user != null) {
            QueryWrapper<Cart> cartQueryWrapper = new QueryWrapper<>();
            cartQueryWrapper.eq("user_name", user.getUsername());
            cartCount = cartService.findCartCount(cartQueryWrapper);
        }
        
        modelAndView.addObject("topGoodsList", topGoodsList);
        modelAndView.addObject("types", types);
        modelAndView.addObject("count", cartCount);
        modelAndView.setViewName("topSell");
        
        return modelAndView;
    }

    @RequestMapping("/newProducts")
    public ModelAndView newProducts(HttpServletRequest request) {
        ModelAndView modelAndView = new ModelAndView();
        HttpSession session = request.getSession();
        
        QueryWrapper<Goods> goodsQueryWrapper = new QueryWrapper<>();
        goodsQueryWrapper.orderByDesc("daytime");
        goodsQueryWrapper.last("LIMIT 6");
        
        List<Goods> newGoodsList = goodsService.findGoods(goodsQueryWrapper);
        
        List<Type> types = typeService.findTypes(null);
        
        long cartCount = 0;
        User user = (User) session.getAttribute("user");
        if (user != null) {
            QueryWrapper<Cart> cartQueryWrapper = new QueryWrapper<>();
            cartQueryWrapper.eq("user_name", user.getUsername());
            cartCount = cartService.findCartCount(cartQueryWrapper);
        }
        
        modelAndView.addObject("newGoodsList", newGoodsList);
        modelAndView.addObject("types", types);
        modelAndView.addObject("count", cartCount);
        modelAndView.setViewName("newProducts");
        
        return modelAndView;
    }
}