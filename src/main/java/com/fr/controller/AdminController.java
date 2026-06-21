package com.fr.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fr.javaBean.Goods;
import com.fr.javaBean.Order;
import com.fr.javaBean.OrderItem;
import com.fr.javaBean.Type;
import com.fr.javaBean.Log;
import com.fr.javaBean.User;
import com.fr.javaBean.Rider;
import com.fr.javaBean.Delivery;
import com.fr.service.GoodsService;
import com.fr.service.LogService;
import com.fr.service.OrderItemService;
import com.fr.service.OrderService;
import com.fr.service.TypeService;
import com.fr.service.UserService;
import com.fr.service.RiderService;
import com.fr.service.DeliveryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.DigestUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.multipart.MultipartHttpServletRequest;
import org.springframework.web.servlet.ModelAndView;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Controller
@RequestMapping("/admin")
public class AdminController {

    @Autowired
    private UserService userService;
    
    @Autowired
    private GoodsService goodsService;
    
    @Autowired
    private TypeService typeService;
    
    @Autowired
    private OrderService orderService;
    
    @Autowired
    private OrderItemService orderItemService;
    
    @Autowired
    private LogService logService;
    
    @Autowired
    private RiderService riderService;
    
    @Autowired
    private DeliveryService deliveryService;
    
    @Value("${upload.path}")
    private String uploadPath;

    @RequestMapping("/user/list")
    public ModelAndView userList(HttpServletRequest request) {
        ModelAndView modelAndView = new ModelAndView("admin/adminMain");

        int currentPage = 1;
        try {
            currentPage = Integer.parseInt(request.getParameter("page"));
        } catch (Exception e) {
            currentPage = 1;
        }

        boolean auditSuccess = Boolean.parseBoolean(request.getParameter("success"));
        boolean permissionSuccess = Boolean.parseBoolean(request.getParameter("permissionSuccess"));

        int pageSize = 5;

        Page<User> page = new Page<>(currentPage, pageSize);
        QueryWrapper<User> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("isvalidate", "0");
        queryWrapper.orderByDesc("id");

        Page<User> userPage = userService.findUsersByPage(page, queryWrapper);

        modelAndView.addObject("userList", userPage.getRecords());
        modelAndView.addObject("currentPage", currentPage);
        modelAndView.addObject("totalPages", userPage.getPages());
        modelAndView.addObject("totalCount", userPage.getTotal());
        modelAndView.addObject("pageSize", pageSize);
        modelAndView.addObject("activeMenu", "user");
        modelAndView.addObject("activeSubMenu", "userList");
        modelAndView.addObject("auditSuccess", auditSuccess);
        modelAndView.addObject("permissionSuccess", permissionSuccess);

        return modelAndView;
    }

    @RequestMapping("/user/audit")
    public ModelAndView auditUser(HttpServletRequest request) {
        ModelAndView modelAndView = new ModelAndView();

        String userId = request.getParameter("userId");
        boolean auditSuccess = false;
        if (userId != null && !"".equals(userId.trim())) {
            User user = new User();
            user.setId(Integer.parseInt(userId));
            user.setIsvalidate("1");
            userService.updateUser(user);
            auditSuccess = true;
            // 记录用户审核操作日志
            try {
                User currentUser = (User) request.getSession().getAttribute("user");
                String adminUser = (currentUser != null) ? currentUser.getUsername() : "admin";
                logService.addLog(adminUser, "EDIT_USER", 
                    "用户ID=" + userId, "审核通过用户", 
                    request.getRemoteAddr());
            } catch (Exception logEx) {
                System.out.println("[日志] 记录用户审核失败: " + logEx.getMessage());
            }
        }

        int currentPage = 1;
        try {
            currentPage = Integer.parseInt(request.getParameter("page"));
        } catch (Exception e) {
            currentPage = 1;
        }

        QueryWrapper<User> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("isvalidate", "0");
        long total = userService.findUsers(queryWrapper).size();
        int pageSize = 5;
        int totalPages = (int) Math.ceil((double) total / pageSize);
        
        if (currentPage > totalPages && totalPages > 0) {
            currentPage = totalPages;
        } else if (total == 0) {
            currentPage = 1;
        }

        modelAndView.setViewName("forward:/admin/user/list?page=" + currentPage + "&success=" + auditSuccess);
        return modelAndView;
    }

    @RequestMapping("/user/freeze")
    public ModelAndView freezeUser(HttpServletRequest request) {
        ModelAndView modelAndView = new ModelAndView();

        String userId = request.getParameter("userId");
        String status = request.getParameter("status");
        if (userId != null && !"".equals(userId.trim())) {
            User user = new User();
            user.setId(Integer.parseInt(userId));
            user.setIsadmin(status);
            userService.updateUser(user);
            // 记录用户状态变更操作日志
            try {
                User currentUser = (User) request.getSession().getAttribute("user");
                String adminUser = (currentUser != null) ? currentUser.getUsername() : "admin";
                String actionDesc = "1".equals(status) ? "恢复用户权限" : "冻结用户";
                logService.addLog(adminUser, "EDIT_USER", 
                    "用户ID=" + userId, actionDesc + "成功", 
                    request.getRemoteAddr());
            } catch (Exception logEx) {
                System.out.println("[日志] 记录用户状态变更失败: " + logEx.getMessage());
            }
        }

        int currentPage = 1;
        try {
            currentPage = Integer.parseInt(request.getParameter("page"));
        } catch (Exception e) {
            currentPage = 1;
        }

        modelAndView.setViewName("forward:/admin/user/list?page=" + currentPage);
        return modelAndView;
    }
    
    @RequestMapping("/user/updatePermission")
    public ModelAndView updatePermission(HttpServletRequest request) {
        ModelAndView modelAndView = new ModelAndView();

        String userId = request.getParameter("userId");
        String isadmin = request.getParameter("isadmin");
        boolean permissionSuccess = false;
        if (userId != null && !"".equals(userId.trim())) {
            User user = new User();
            user.setId(Integer.parseInt(userId));
            user.setIsadmin(isadmin);
            userService.updateUser(user);
            permissionSuccess = true;
            // 记录权限变更操作日志
            try {
                User currentUser = (User) request.getSession().getAttribute("user");
                String adminUser = (currentUser != null) ? currentUser.getUsername() : "admin";
                String roleDesc = "1".equals(isadmin) ? "设为管理员" : "设为普通用户";
                logService.addLog(adminUser, "EDIT_USER", 
                    "用户ID=" + userId, "修改用户权限（" + roleDesc + "）", 
                    request.getRemoteAddr());
            } catch (Exception logEx) {
                System.out.println("[日志] 记录权限变更失败: " + logEx.getMessage());
            }
        }

        int currentPage = 1;
        try {
            currentPage = Integer.parseInt(request.getParameter("page"));
        } catch (Exception e) {
            currentPage = 1;
        }

        modelAndView.setViewName("forward:/admin/user/list?page=" + currentPage + "&permissionSuccess=" + permissionSuccess);
        return modelAndView;
    }

    @RequestMapping("/goods/detail")
    @ResponseBody
    public Goods goodsDetail(HttpServletRequest request) {
        String goodsId = request.getParameter("goodsId");
        if (goodsId != null && !"".equals(goodsId.trim())) {
            Goods goods = goodsService.findGoodsDetailWithType(Integer.parseInt(goodsId));
            return goods;
        }
        return null;
    }
    
    @RequestMapping(value = "/goods/update", method = {RequestMethod.GET, RequestMethod.POST})
    @ResponseBody
    public Map<String, Object> updateGoods(HttpServletRequest request) {
        System.out.println("[DEBUG] updateGoods called");
        Map<String, Object> result = new HashMap<>();
        
        try {
            String id = request.getParameter("id");
            String name = request.getParameter("name");
            String price = request.getParameter("price");
            String stock = request.getParameter("stock");
            String intro = request.getParameter("intro");
            String type_id = request.getParameter("type_id");
            
            // 从隐藏字段读取现有的图片路径
            String existingCover = request.getParameter("existingCover");
            String existingImage1 = request.getParameter("existingImage1");
            String existingImage2 = request.getParameter("existingImage2");
            
            System.out.println("[DEBUG] Parameters: id=" + id + ", name=" + name + ", price=" + price + ", stock=" + stock + ", type_id=" + type_id);
            System.out.println("[DEBUG] existing images: cover=" + existingCover + ", image1=" + existingImage1 + ", image2=" + existingImage2);
            
            if (id == null || "".equals(id.trim())) {
                result.put("success", false);
                result.put("message", "商品ID不能为空");
                return result;
            }
            
            Goods goods = new Goods();
            goods.setId(Integer.parseInt(id));
            goods.setName(name);
            goods.setPrice(price);
            // 安全处理stock和type_id，防止null值导致NumberFormatException
            goods.setStock(stock != null && !stock.isEmpty() ? Integer.parseInt(stock) : 0);
            goods.setIntro(intro);
            goods.setType_id(type_id != null && !type_id.isEmpty() ? Integer.parseInt(type_id) : null);
            
            // 默认使用现有图片路径
            String coverPath = existingCover != null && !existingCover.isEmpty() ? existingCover : "/picture/default.jpg";
            String image1Path = existingImage1 != null && !existingImage1.isEmpty() ? existingImage1 : "/picture/default.jpg";
            String image2Path = existingImage2 != null && !existingImage2.isEmpty() ? existingImage2 : "/picture/default.jpg";
            
            // 尝试处理文件上传（如果有新文件）
            if (request instanceof MultipartHttpServletRequest) {
                MultipartHttpServletRequest multipartRequest = (MultipartHttpServletRequest) request;
                
                MultipartFile coverFile = multipartRequest.getFile("cover");
                if (coverFile != null && !coverFile.isEmpty()) {
                    coverPath = saveImage(coverFile, request);
                    System.out.println("[DEBUG] 封面图片已更新: " + coverPath);
                }
                
                MultipartFile image1File = multipartRequest.getFile("image1");
                if (image1File != null && !image1File.isEmpty()) {
                    image1Path = saveImage(image1File, request);
                    System.out.println("[DEBUG] 图片1已更新: " + image1Path);
                }
                
                MultipartFile image2File = multipartRequest.getFile("image2");
                if (image2File != null && !image2File.isEmpty()) {
                    image2Path = saveImage(image2File, request);
                    System.out.println("[DEBUG] 图片2已更新: " + image2Path);
                }
            }
            
            goods.setCover(coverPath);
            goods.setImage1(image1Path);
            goods.setImage2(image2Path);
            
            int rows = goodsService.updateGoods(goods);
            System.out.println("[DEBUG] updateGoods result: " + rows + " rows updated");
            
            if (rows > 0) {
                result.put("success", true);
                result.put("message", "修改成功");
                // 记录修改商品操作日志
                try {
                    User currentUser = (User) request.getSession().getAttribute("user");
                    String adminUser = (currentUser != null) ? currentUser.getUsername() : "admin";
                    logService.addLog(adminUser, "EDIT_GOODS", 
                        "商品ID=" + id, "修改商品信息", 
                        request.getRemoteAddr());
                } catch (Exception logEx) {
                    System.out.println("[日志] 记录修改商品失败: " + logEx.getMessage());
                }
            } else {
                result.put("success", false);
                result.put("message", "修改失败，商品不存在");
            }
        } catch (Exception e) {
            System.out.println("[DEBUG] updateGoods exception: " + e.getMessage());
            e.printStackTrace();
            result.put("success", false);
            result.put("message", "修改失败: " + e.getMessage());
        }
        
        System.out.println("[DEBUG] updateGoods returning: " + result);
        return result;
    }
    
    @RequestMapping("/goods/add")
    public ModelAndView addGoods() {
        ModelAndView modelAndView = new ModelAndView("admin/adminMain");
        List<Type> types = typeService.findAll();
        modelAndView.addObject("types", types);
        modelAndView.addObject("activeSubMenu", "goodsAdd");
        return modelAndView;
    }
    
    @RequestMapping(value = "/goods/save", method = {RequestMethod.GET, RequestMethod.POST})
    @ResponseBody
    public Map<String, Object> saveGoods(HttpServletRequest request) {
        System.out.println("[DEBUG] saveGoods called");
        Map<String, Object> result = new HashMap<>();
        String name = request.getParameter("name");
        String price = request.getParameter("price");
        String stock = request.getParameter("stock");
        String intro = request.getParameter("intro");
        String type_id = request.getParameter("type_id");
        
        System.out.println("[DEBUG] saveGoods Parameters: name=" + name + ", price=" + price + ", stock=" + stock + ", intro=" + intro + ", type_id=" + type_id);
        
        try {
            Goods goods = new Goods();
            goods.setName(name);
            goods.setPrice(price);
            // 安全处理stock和type_id，防止null值导致NumberFormatException
            goods.setStock(stock != null && !stock.isEmpty() ? Integer.parseInt(stock) : 0);
            goods.setIntro(intro);
            goods.setType_id(type_id != null && !type_id.isEmpty() ? Integer.parseInt(type_id) : null);
            // 设置当前时间到daytime字段
            goods.setDaytime(new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new java.util.Date()));
            
            String coverPath = "/picture/default.jpg";
            String image1Path = "/picture/default.jpg";
            String image2Path = "/picture/default.jpg";
            
            if (request instanceof MultipartHttpServletRequest) {
                MultipartHttpServletRequest multipartRequest = (MultipartHttpServletRequest) request;
                
                MultipartFile coverFile = multipartRequest.getFile("cover");
                if (coverFile != null && !coverFile.isEmpty()) {
                    coverPath = saveImage(coverFile, request);
                    System.out.println("[DEBUG] Cover saved to: " + coverPath);
                }
                
                MultipartFile image1File = multipartRequest.getFile("image1");
                if (image1File != null && !image1File.isEmpty()) {
                    image1Path = saveImage(image1File, request);
                    System.out.println("[DEBUG] Image1 saved to: " + image1Path);
                }
                
                MultipartFile image2File = multipartRequest.getFile("image2");
                if (image2File != null && !image2File.isEmpty()) {
                    image2Path = saveImage(image2File, request);
                    System.out.println("[DEBUG] Image2 saved to: " + image2Path);
                }
            }
            
            goods.setCover(coverPath);
            goods.setImage1(image1Path);
            goods.setImage2(image2Path);
            
            int rows = goodsService.addGoods(goods);
            System.out.println("[DEBUG] saveGoods result: " + rows + " rows inserted");
            if (rows > 0) {
                result.put("success", true);
                result.put("message", "新增成功");
                // 记录新增商品操作日志
                try {
                    User currentUser = (User) request.getSession().getAttribute("user");
                    String adminUser = (currentUser != null) ? currentUser.getUsername() : "admin";
                    logService.addLog(adminUser, "ADD_GOODS", 
                        "商品名称=" + name, "新增商品", 
                        request.getRemoteAddr());
                } catch (Exception logEx) {
                    System.out.println("[日志] 记录新增商品失败: " + logEx.getMessage());
                }
            } else {
                result.put("success", false);
                result.put("message", "新增失败");
            }
        } catch (Exception e) {
            System.out.println("[DEBUG] saveGoods exception: " + e.getMessage());
            e.printStackTrace();
            result.put("success", false);
            result.put("message", "新增失败: " + e.getMessage());
        }
        
        return result;
    }
    
    private String saveImage(MultipartFile file, HttpServletRequest request) throws IOException {
        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null || originalFilename.isEmpty()) {
            return "/picture/default.jpg";
        }
        String extension = originalFilename.substring(originalFilename.lastIndexOf("."));
        if (extension.isEmpty()) {
            extension = ".jpg";
        }
        String newFilename = System.currentTimeMillis() + extension;
        String filePath = "/picture/" + newFilename;
        
        // 使用配置的上传目录，确保服务器重启后文件不会丢失
        File uploadDir = new File(uploadPath);
        if (!uploadDir.exists()) {
            uploadDir.mkdirs();
        }
        String absolutePath = uploadPath + newFilename;
        
        File dest = new File(absolutePath);
        file.transferTo(dest);
        
        return filePath;
    }
    
    @RequestMapping(value = "/goods/delete", method = {RequestMethod.GET, RequestMethod.POST})
    @ResponseBody
    public Map<String, Object> deleteGoods(HttpServletRequest request) {
        Map<String, Object> result = new HashMap<>();
        String goodsId = request.getParameter("goodsId");
        try {
            if (goodsId != null && !"".equals(goodsId.trim())) {
                int rows = goodsService.deleteGoods(Integer.parseInt(goodsId));
                if (rows > 0) {
                    result.put("success", true);
                    result.put("message", "删除成功");
                    // 记录删除商品操作日志
                    try {
                        User currentUser = (User) request.getSession().getAttribute("user");
                        String adminUser = (currentUser != null) ? currentUser.getUsername() : "admin";
                        logService.addLog(adminUser, "DELETE_GOODS", 
                            "商品ID=" + goodsId, "删除商品成功", 
                            request.getRemoteAddr());
                    } catch (Exception logEx) {
                        System.out.println("[日志] 记录删除商品日志失败: " + logEx.getMessage());
                    }
                } else {
                    result.put("success", false);
                    result.put("message", "删除失败，商品不存在");
                }
            } else {
                result.put("success", false);
                result.put("message", "商品ID不能为空");
            }
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "删除失败: " + e.getMessage());
        }
        return result;
    }
    
    @RequestMapping("/goods/list")
    public ModelAndView goodsList(HttpServletRequest request) {
        ModelAndView modelAndView = new ModelAndView("admin/adminMain");

        int currentPage = 1;
        try {
            currentPage = Integer.parseInt(request.getParameter("page"));
        } catch (Exception e) {
            currentPage = 1;
        }

        String goodsName = request.getParameter("goodsName");
        String typeId = request.getParameter("typeId");

        int pageSize = 10;

        QueryWrapper<Goods> queryWrapper = new QueryWrapper<>();
        
        if (goodsName != null && !"".equals(goodsName.trim())) {
            queryWrapper.like("name", goodsName.trim());
        }
        
        if (typeId != null && !"".equals(typeId.trim()) && !"0".equals(typeId.trim())) {
            queryWrapper.eq("type_id", typeId.trim());
        }
        
        queryWrapper.orderByDesc("id");

        List<Goods> goodsList = goodsService.findGoodsWithType(queryWrapper);
        
        long totalCount = goodsList.size();
        int totalPages = (int) Math.ceil((double) totalCount / pageSize);
        
        if (currentPage > totalPages && totalPages > 0) {
            currentPage = totalPages;
        } else if (totalCount == 0) {
            currentPage = 1;
        }
        
        int start = (currentPage - 1) * pageSize;
        int end = Math.min(start + pageSize, (int) totalCount);
        List<Goods> currentPageList = (start < end) ? goodsList.subList(start, end) : java.util.Collections.emptyList();

        modelAndView.addObject("goodsList", currentPageList);
        modelAndView.addObject("currentPage", currentPage);
        modelAndView.addObject("totalPages", totalPages);
        modelAndView.addObject("totalCount", totalCount);
        modelAndView.addObject("pageSize", pageSize);
        modelAndView.addObject("activeMenu", "goods");
        modelAndView.addObject("activeSubMenu", "goodsList");
        modelAndView.addObject("goodsName", goodsName);
        modelAndView.addObject("typeId", typeId);
        modelAndView.addObject("types", typeService.findAll());

        return modelAndView;
    }
    
    // ==================== 订单管理 ====================
    
    /**
     * 订单列表 - 分页展示，每页10条，支持搜索
     */
    @RequestMapping("/order/list")
    public ModelAndView orderList(HttpServletRequest request) {
        ModelAndView modelAndView = new ModelAndView("admin/adminMain");
        
        int currentPage = 1;
        try {
            currentPage = Integer.parseInt(request.getParameter("page"));
        } catch (Exception e) {
            currentPage = 1;
        }
        
        // 获取搜索参数
        String receiverName = request.getParameter("receiverName");
        String orderId = request.getParameter("orderId");
        String phone = request.getParameter("phone");
        
        int pageSize = 10; // 每页10条
        
        Page<Order> page = new Page<>(currentPage, pageSize);
        QueryWrapper<Order> queryWrapper = new QueryWrapper<>();
        
        // 收货人精准查询
        if (receiverName != null && !receiverName.trim().isEmpty()) {
            queryWrapper.eq("name", receiverName.trim());
        }
        
        // 订单号模糊查询
        if (orderId != null && !orderId.trim().isEmpty()) {
            queryWrapper.like("id", orderId.trim());
        }
        
        // 手机号模糊查询
        if (phone != null && !phone.trim().isEmpty()) {
            queryWrapper.like("phone", phone.trim());
        }
        
        queryWrapper.orderByDesc("datetime"); // 按时间倒序
        
        Page<Order> orderPage = orderService.findOrdersByPage(page, queryWrapper);
        
        modelAndView.addObject("orderList", orderPage.getRecords());
        modelAndView.addObject("currentPage", currentPage);
        modelAndView.addObject("totalPages", orderPage.getPages());
        modelAndView.addObject("totalCount", orderPage.getTotal());
        modelAndView.addObject("pageSize", pageSize);
        modelAndView.addObject("activeMenu", "order");
        modelAndView.addObject("activeSubMenu", "orderList");
        
        // 回显搜索参数
        modelAndView.addObject("receiverName", receiverName);
        modelAndView.addObject("orderId", orderId);
        modelAndView.addObject("phone", phone);
        
        return modelAndView;
    }
    
    /**
     * 订单列表片段 - 用于AJAX异步加载
     */
    @RequestMapping("/order/list/fragment")
    public ModelAndView orderListFragment(HttpServletRequest request) {
        ModelAndView modelAndView = new ModelAndView("admin/fragments/orderList");
        
        int currentPage = 1;
        try {
            currentPage = Integer.parseInt(request.getParameter("page"));
        } catch (Exception e) {
            currentPage = 1;
        }
        
        String receiverName = request.getParameter("receiverName");
        String orderId = request.getParameter("orderId");
        String phone = request.getParameter("phone");
        
        int pageSize = 10;
        
        Page<Order> page = new Page<>(currentPage, pageSize);
        QueryWrapper<Order> queryWrapper = new QueryWrapper<>();
        
        if (receiverName != null && !receiverName.trim().isEmpty()) {
            queryWrapper.eq("name", receiverName.trim());
        }
        
        if (orderId != null && !orderId.trim().isEmpty()) {
            queryWrapper.like("id", orderId.trim());
        }
        
        if (phone != null && !phone.trim().isEmpty()) {
            queryWrapper.like("phone", phone.trim());
        }
        
        queryWrapper.orderByDesc("datetime");
        
        Page<Order> orderPage = orderService.findOrdersByPage(page, queryWrapper);
        
        modelAndView.addObject("orderList", orderPage.getRecords());
        modelAndView.addObject("currentPage", currentPage);
        modelAndView.addObject("totalPages", orderPage.getPages());
        modelAndView.addObject("totalCount", orderPage.getTotal());
        modelAndView.addObject("pageSize", pageSize);
        modelAndView.addObject("receiverName", receiverName);
        modelAndView.addObject("orderId", orderId);
        modelAndView.addObject("phone", phone);
        
        return modelAndView;
    }
    
    /**
     * 发货 - 将订单状态从"已付款(2)"改为"已发货(3)"
     */
    @RequestMapping("/order/ship")
    @ResponseBody
    public Map<String, Object> shipOrder(HttpServletRequest request) {
        Map<String, Object> result = new HashMap<>();
        
        String orderId = request.getParameter("orderId");
        if (orderId == null || orderId.trim().isEmpty()) {
            result.put("success", false);
            result.put("message", "订单ID不能为空");
            return result;
        }
        
        try {
            orderService.updateOrderStatus(orderId, 3); // 状态3：已发货
            result.put("success", true);
            result.put("message", "发货成功");
            // 记录订单发货操作日志
            try {
                User currentUser = (User) request.getSession().getAttribute("user");
                String adminUser = (currentUser != null) ? currentUser.getUsername() : "admin";
                logService.addLog(adminUser, "EDIT_ORDER", 
                    "订单ID=" + orderId, "订单发货成功", 
                    request.getRemoteAddr());
            } catch (Exception logEx) {
                System.out.println("[日志] 记录订单发货失败: " + logEx.getMessage());
            }
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "发货失败: " + e.getMessage());
        }
        
        return result;
    }
    
    /**
     * 完成订单 - 将订单状态从"已发货(3)"改为"已完成(4)"
     */
    @RequestMapping("/order/complete")
    @ResponseBody
    public Map<String, Object> completeOrder(HttpServletRequest request) {
        Map<String, Object> result = new HashMap<>();
        
        String orderId = request.getParameter("orderId");
        if (orderId == null || orderId.trim().isEmpty()) {
            result.put("success", false);
            result.put("message", "订单ID不能为空");
            return result;
        }
        
        try {
            orderService.updateOrderStatus(orderId, 4); // 状态4：已完成
            result.put("success", true);
            result.put("message", "订单已完成");
            // 记录订单完成操作日志
            try {
                User currentUser = (User) request.getSession().getAttribute("user");
                String adminUser = (currentUser != null) ? currentUser.getUsername() : "admin";
                logService.addLog(adminUser, "EDIT_ORDER", 
                    "订单ID=" + orderId, "订单已完成", 
                    request.getRemoteAddr());
            } catch (Exception logEx) {
                System.out.println("[日志] 记录订单完成失败: " + logEx.getMessage());
            }
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "操作失败: " + e.getMessage());
        }
        
        return result;
    }
    
    /**
     * 订单详情 - 返回订单信息、收件信息、商品列表
     */
    @RequestMapping("/order/detail")
    @ResponseBody
    public Map<String, Object> orderDetail(HttpServletRequest request) {
        Map<String, Object> result = new HashMap<>();
        
        String orderId = request.getParameter("orderId");
        if (orderId == null || orderId.trim().isEmpty()) {
            result.put("success", false);
            result.put("message", "订单ID不能为空");
            return result;
        }
        
        try {
            Map<String, Object> detail = orderService.findOrderDetail(orderId);
            if (detail == null) {
                result.put("success", false);
                result.put("message", "订单不存在");
            } else {
                result.put("success", true);
                result.put("data", detail);
            }
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "查询失败: " + e.getMessage());
        }
        
        return result;
    }
    
    // 用户列表片段
    @RequestMapping("/user/list/fragment")
    public ModelAndView userListFragment(HttpServletRequest request) {
        ModelAndView modelAndView = new ModelAndView("admin/fragments/userList");

        int currentPage = 1;
        try {
            currentPage = Integer.parseInt(request.getParameter("page"));
        } catch (Exception e) {
            currentPage = 1;
        }

        boolean auditSuccess = Boolean.parseBoolean(request.getParameter("success"));
        boolean permissionSuccess = Boolean.parseBoolean(request.getParameter("permissionSuccess"));

        int pageSize = 5;

        Page<User> page = new Page<>(currentPage, pageSize);
        QueryWrapper<User> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("isvalidate", "0");
        queryWrapper.orderByDesc("id");

        Page<User> userPage = userService.findUsersByPage(page, queryWrapper);

        modelAndView.addObject("userList", userPage.getRecords());
        modelAndView.addObject("currentPage", currentPage);
        modelAndView.addObject("totalPages", userPage.getPages());
        modelAndView.addObject("totalCount", userPage.getTotal());
        modelAndView.addObject("pageSize", pageSize);
        modelAndView.addObject("auditSuccess", auditSuccess);
        modelAndView.addObject("permissionSuccess", permissionSuccess);

        return modelAndView;
    }
    
    // 商品列表片段
    @RequestMapping("/goods/list/fragment")
    public ModelAndView goodsListFragment(HttpServletRequest request) {
        ModelAndView modelAndView = new ModelAndView("admin/fragments/goodsList");

        int currentPage = 1;
        try {
            currentPage = Integer.parseInt(request.getParameter("page"));
        } catch (Exception e) {
            currentPage = 1;
        }

        String goodsName = request.getParameter("goodsName");
        String typeId = request.getParameter("typeId");

        int pageSize = 10;

        QueryWrapper<Goods> queryWrapper = new QueryWrapper<>();
        
        if (goodsName != null && !"".equals(goodsName.trim())) {
            queryWrapper.like("name", goodsName.trim());
        }
        
        if (typeId != null && !"0".equals(typeId.trim()) && !"".equals(typeId.trim())) {
            queryWrapper.eq("type_id", typeId.trim());
        }
        
        queryWrapper.orderByDesc("id");

        List<Goods> goodsList = goodsService.findGoodsWithType(queryWrapper);
        
        long totalCount = goodsList.size();
        int totalPages = (int) Math.ceil((double) totalCount / pageSize);
        
        if (currentPage > totalPages && totalPages > 0) {
            currentPage = totalPages;
        } else if (totalCount == 0) {
            currentPage = 1;
        }
        
        int start = (currentPage - 1) * pageSize;
        int end = Math.min(start + pageSize, (int) totalCount);
        List<Goods> currentPageList = (start < end) ? goodsList.subList(start, end) : java.util.Collections.emptyList();

        modelAndView.addObject("goodsList", currentPageList);
        modelAndView.addObject("currentPage", currentPage);
        modelAndView.addObject("totalPages", totalPages);
        modelAndView.addObject("totalCount", totalCount);
        modelAndView.addObject("pageSize", pageSize);
        modelAndView.addObject("goodsName", goodsName);
        modelAndView.addObject("typeId", typeId);
        modelAndView.addObject("types", typeService.findAll());

        return modelAndView;
    }
    
    // 新增商品片段
    @RequestMapping("/goods/add/fragment")
    public ModelAndView addGoodsFragment() {
        ModelAndView modelAndView = new ModelAndView("admin/fragments/goodsAdd");
        List<Type> types = typeService.findAll();
        modelAndView.addObject("types", types);
        return modelAndView;
    }
    
    // 其他功能占位符片段
    @RequestMapping({"/user/audit/fragment", 
                     "/statistics/users/fragment", "/statistics/sales/fragment",
                     "/statistics/goods/fragment", "/statistics/monthly/fragment",
                     "/settings/password/fragment", "/settings/params/fragment",
                     "/settings/logs/fragment"})
    public ModelAndView placeholderFragment(HttpServletRequest request) {
        ModelAndView modelAndView = new ModelAndView("admin/fragments/orderList");
        return modelAndView;
    }
    
    // 获取商品类型列表
    @RequestMapping("/types")
    @ResponseBody
    public List<Type> getTypes() {
        return typeService.findAll();
    }
    
    // 分类列表片段
    @RequestMapping("/type/list/fragment")
    public ModelAndView typeListFragment(HttpServletRequest request) {
        ModelAndView modelAndView = new ModelAndView("admin/fragments/typeList");
        try {
            List<Type> typeList = typeService.findAll();
            System.out.println("[DEBUG] typeList size: " + (typeList != null ? typeList.size() : "null"));
            modelAndView.addObject("typeList", typeList);
        } catch (Exception e) {
            System.out.println("[ERROR] typeListFragment error: " + e.getMessage());
            e.printStackTrace();
            modelAndView.addObject("typeList", java.util.Collections.emptyList());
        }
        return modelAndView;
    }
    
    // 添加分类
    @RequestMapping("/type/add")
    @ResponseBody
    public Map<String, Object> addType(HttpServletRequest request) {
        Map<String, Object> result = new HashMap<>();
        String name = request.getParameter("name");
        if (name == null || name.trim().isEmpty()) {
            result.put("success", false);
            result.put("message", "分类名称不能为空");
            return result;
        }
        
        try {
            Type type = new Type();
            type.setName(name.trim());
            int rows = typeService.addType(type);
            if (rows > 0) {
                result.put("success", true);
                result.put("message", "添加成功");
                result.put("typeId", type.getId());
                // 记录添加分类操作日志
                try {
                    User currentUser = (User) request.getSession().getAttribute("user");
                    String adminUser = (currentUser != null) ? currentUser.getUsername() : "admin";
                    logService.addLog(adminUser, "ADD_TYPE", 
                        "分类名称=" + name.trim(), "添加商品分类", 
                        request.getRemoteAddr());
                } catch (Exception logEx) {
                    System.out.println("[日志] 记录添加分类失败: " + logEx.getMessage());
                }
            } else {
                result.put("success", false);
                result.put("message", "添加失败");
            }
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "添加失败: " + e.getMessage());
        }
        return result;
    }
    
    // 修改分类
    @RequestMapping("/type/update")
    @ResponseBody
    public Map<String, Object> updateType(HttpServletRequest request) {
        Map<String, Object> result = new HashMap<>();
        String id = request.getParameter("id");
        String name = request.getParameter("name");
        
        if (id == null || id.trim().isEmpty()) {
            result.put("success", false);
            result.put("message", "分类ID不能为空");
            return result;
        }
        if (name == null || name.trim().isEmpty()) {
            result.put("success", false);
            result.put("message", "分类名称不能为空");
            return result;
        }
        
        try {
            Type type = new Type();
            type.setId(Integer.parseInt(id));
            type.setName(name.trim());
            int rows = typeService.updateType(type);
            if (rows > 0) {
                result.put("success", true);
                result.put("message", "修改成功");
                // 记录修改分类操作日志
                try {
                    User currentUser = (User) request.getSession().getAttribute("user");
                    String adminUser = (currentUser != null) ? currentUser.getUsername() : "admin";
                    logService.addLog(adminUser, "EDIT_TYPE", 
                        "分类ID=" + id, "修改分类名称=" + name.trim(), 
                        request.getRemoteAddr());
                } catch (Exception logEx) {
                    System.out.println("[日志] 记录修改分类失败: " + logEx.getMessage());
                }
            } else {
                result.put("success", false);
                result.put("message", "修改失败");
            }
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "修改失败: " + e.getMessage());
        }
        return result;
    }
    
    // 删除分类
    @RequestMapping("/type/delete")
    @ResponseBody
    public Map<String, Object> deleteType(HttpServletRequest request) {
        Map<String, Object> result = new HashMap<>();
        String id = request.getParameter("id");
        
        if (id == null || id.trim().isEmpty()) {
            result.put("success", false);
            result.put("message", "分类ID不能为空");
            return result;
        }
        
        try {
            QueryWrapper<Goods> goodsQueryWrapper = new QueryWrapper<>();
            goodsQueryWrapper.eq("type_id", id);
            List<Goods> goodsList = goodsService.findGoods(goodsQueryWrapper);
            if (!goodsList.isEmpty()) {
                result.put("success", false);
                result.put("message", "该分类下存在商品，无法删除");
                return result;
            }
            
            int rows = typeService.deleteType(Integer.parseInt(id));
            if (rows > 0) {
                result.put("success", true);
                result.put("message", "删除成功");
                // 记录删除分类操作日志
                try {
                    User currentUser = (User) request.getSession().getAttribute("user");
                    String adminUser = (currentUser != null) ? currentUser.getUsername() : "admin";
                    logService.addLog(adminUser, "DELETE_TYPE", 
                        "分类ID=" + id, "删除商品分类成功", 
                        request.getRemoteAddr());
                } catch (Exception logEx) {
                    System.out.println("[日志] 记录删除分类失败: " + logEx.getMessage());
                }
            } else {
                result.put("success", false);
                result.put("message", "删除失败");
            }
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "删除失败: " + e.getMessage());
        }
        return result;
    }
    
    // 获取用户详情
    @RequestMapping("/user/detail")
    @ResponseBody
    public User getUserDetail(HttpServletRequest request) {
        String userId = request.getParameter("userId");
        if (userId != null && !"".equals(userId.trim())) {
            return userService.findUserById(Integer.parseInt(userId));
        }
        return null;
    }
    
    // 修改用户信息
    @RequestMapping("/user/update")
    @ResponseBody
    public Map<String, Object> updateUser(HttpServletRequest request) {
        Map<String, Object> result = new HashMap<>();
        try {
            String userId = request.getParameter("id");
            String email = request.getParameter("email");
            String name = request.getParameter("name");
            String phone = request.getParameter("phone");
            String address = request.getParameter("address");
            
            if (userId != null && !"".equals(userId.trim())) {
                User user = new User();
                user.setId(Integer.parseInt(userId));
                user.setEmail(email);
                user.setName(name);
                user.setPhone(phone);
                user.setAddress(address);
                userService.updateUser(user);
                result.put("success", true);
                result.put("message", "修改成功");
                // 记录修改用户操作日志
                try {
                    User currentUser = (User) request.getSession().getAttribute("user");
                    String adminUser = (currentUser != null) ? currentUser.getUsername() : "admin";
                    logService.addLog(adminUser, "EDIT_USER", 
                        "用户ID=" + userId, "修改用户信息（姓名=" + name + "）", 
                        request.getRemoteAddr());
                } catch (Exception logEx) {
                    System.out.println("[日志] 记录修改用户失败: " + logEx.getMessage());
                }
            } else {
                result.put("success", false);
                result.put("message", "用户ID不能为空");
            }
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "修改失败: " + e.getMessage());
        }
        return result;
    }
    
    // 统计数据接口 - 获取概览数据
    @RequestMapping("/statistics/overview")
    @ResponseBody
    public Map<String, Object> getStatisticsOverview(HttpServletRequest request) {
        Map<String, Object> result = new HashMap<>();
        try {
            // 从Session获取库存预警阈值
            HttpSession session = request.getSession();
            Integer stockThreshold = (Integer) session.getAttribute("stockThreshold");
            if (stockThreshold == null) {
                stockThreshold = 10; // 默认阈值
            }
            // 用户总数
            QueryWrapper<User> userQuery = new QueryWrapper<>();
            int userCount = (int) userService.count(userQuery);
            result.put("userCount", userCount);
            
            // 商品总数
            QueryWrapper<Goods> goodsQuery = new QueryWrapper<>();
            int goodsCount = (int) goodsService.count(goodsQuery);
            result.put("goodsCount", goodsCount);
            
            // 订单总数
            QueryWrapper<Order> orderQuery = new QueryWrapper<>();
            int orderCount = (int) orderService.count(orderQuery);
            result.put("orderCount", orderCount);
            
            // 分类数量
            int typeCount = typeService.findAll().size();
            result.put("typeCount", typeCount);
            
            // 已完成订单数 (status=2 表示已完成)
            QueryWrapper<Order> completedQuery = new QueryWrapper<>();
            completedQuery.eq("status", 2);
            int completedCount = (int) orderService.count(completedQuery);
            result.put("completedCount", completedCount);
            
            // 总销售额
            double totalSales = orderService.getTotalSales();
            result.put("totalSales", totalSales);
            
            // 平均客单价
            if (orderCount > 0) {
                result.put("avgOrderAmount", String.format("%.2f", totalSales / orderCount));
            } else {
                result.put("avgOrderAmount", "0.00");
            }
            
            // 待发货订单数 (status=0 表示待发货)
            QueryWrapper<Order> pendingQuery = new QueryWrapper<>();
            pendingQuery.eq("status", 0);
            int pendingCount = (int) orderService.count(pendingQuery);
            result.put("pendingCount", pendingCount);
            
            // 库存预警商品数（使用Session中的阈值）
            int lowStockCount = goodsService.countLowStockGoods(stockThreshold);
            result.put("lowStockCount", lowStockCount);
            result.put("stockThreshold", stockThreshold);
            
            result.put("success", true);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "获取统计数据失败: " + e.getMessage());
        }
        return result;
    }
    
    // 统计数据接口 - 获取月度销售趋势
    @RequestMapping("/statistics/monthly")
    @ResponseBody
    public Map<String, Object> getMonthlyStatistics() {
        Map<String, Object> result = new HashMap<>();
        try {
            List<String> months = new ArrayList<>();
            List<Integer> orderCounts = new ArrayList<>();
            List<Double> salesAmounts = new ArrayList<>();
            List<Integer> completedCounts = new ArrayList<>();
            
            // 获取最近12个月的数据
            Calendar calendar = Calendar.getInstance();
            for (int i = 11; i >= 0; i--) {
                Calendar temp = Calendar.getInstance();
                temp.add(Calendar.MONTH, -i);
                int year = temp.get(Calendar.YEAR);
                int month = temp.get(Calendar.MONTH) + 1;
                months.add(year + "-" + String.format("%02d", month));
                
                // 查询当月订单数
                QueryWrapper<Order> query = new QueryWrapper<>();
                query.apply("DATE_FORMAT(datetime, '%Y-%m') = '" + year + "-" + String.format("%02d", month) + "'");
                int count = (int) orderService.count(query);
                orderCounts.add(count);
                
                // 查询当月销售额
                double sales = orderService.getSalesByMonth(year, month);
                salesAmounts.add(sales);
                
                // 查询当月已完成订单数
                QueryWrapper<Order> completedQuery = new QueryWrapper<>();
                completedQuery.apply("DATE_FORMAT(datetime, '%Y-%m') = '" + year + "-" + String.format("%02d", month) + "'");
                completedQuery.eq("status", 2);
                int completed = (int) orderService.count(completedQuery);
                completedCounts.add(completed);
            }
            
            result.put("months", months);
            result.put("orderCounts", orderCounts);
            result.put("salesAmounts", salesAmounts);
            result.put("completedCounts", completedCounts);
            result.put("success", true);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "获取月度统计失败: " + e.getMessage());
        }
        return result;
    }
    
    // 统计数据接口 - 获取订单状态分布
    @RequestMapping("/statistics/orderStatus")
    @ResponseBody
    public Map<String, Object> getOrderStatusStatistics() {
        Map<String, Object> result = new HashMap<>();
        try {
            List<String> statuses = Arrays.asList("待发货", "已发货", "已完成");
            List<Integer> counts = new ArrayList<>();
            
            // status=0: 待发货, status=1: 已发货, status=2: 已完成
            int[] statusCodes = {0, 1, 2};
            for (int code : statusCodes) {
                QueryWrapper<Order> query = new QueryWrapper<>();
                query.eq("status", code);
                counts.add((int) orderService.count(query));
            }
            
            result.put("statuses", statuses);
            result.put("counts", counts);
            result.put("success", true);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "获取订单状态统计失败: " + e.getMessage());
        }
        return result;
    }
    
    // 统计数据接口 - 获取商品分类统计
    @RequestMapping("/statistics/goodsCategory")
    @ResponseBody
    public Map<String, Object> getGoodsCategoryStatistics() {
        Map<String, Object> result = new HashMap<>();
        try {
            List<Type> types = typeService.findAll();
            List<String> categoryNames = new ArrayList<>();
            List<Integer> goodsCounts = new ArrayList<>();
            
            for (Type type : types) {
                categoryNames.add(type.getName());
                QueryWrapper<Goods> query = new QueryWrapper<>();
                query.eq("type_id", type.getId());
                goodsCounts.add((int) goodsService.count(query));
            }
            
            result.put("categoryNames", categoryNames);
            result.put("goodsCounts", goodsCounts);
            result.put("success", true);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "获取商品分类统计失败: " + e.getMessage());
        }
        return result;
    }
    
    // 统计数据接口 - 获取支付方式分布
    @RequestMapping("/statistics/payment")
    @ResponseBody
    public Map<String, Object> getPaymentStatistics() {
        Map<String, Object> result = new HashMap<>();
        try {
            List<String> payments = Arrays.asList("微信", "支付宝");
            List<Integer> counts = new ArrayList<>();
            
            // paytype=0: 微信, paytype=1: 支付宝
            int[] paymentCodes = {0, 1};
            for (int code : paymentCodes) {
                QueryWrapper<Order> query = new QueryWrapper<>();
                query.eq("paytype", code);
                counts.add((int) orderService.count(query));
            }
            
            result.put("payments", payments);
            result.put("counts", counts);
            result.put("success", true);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "获取支付方式统计失败: " + e.getMessage());
        }
        return result;
    }
    
    // 统计数据接口 - 获取TOP商品销售排行
    @RequestMapping("/statistics/topGoods")
    @ResponseBody
    public Map<String, Object> getTopGoodsStatistics() {
        Map<String, Object> result = new HashMap<>();
        try {
            // 使用已有的getTopSellingGoodsWithInfo方法查询销量最高的商品
            List<Map<String, Object>> topGoods = orderItemService.getTopSellingGoodsWithInfo();
            
            List<String> goodsNames = new ArrayList<>();
            List<Integer> salesCounts = new ArrayList<>();
            List<Double> salesAmounts = new ArrayList<>();
            
            for (Map<String, Object> item : topGoods) {
                String name = (String) item.get("name");
                goodsNames.add(name != null ? name : "未知商品");
                // total_amount 是总销售量
                Object totalAmount = item.get("total_amount");
                salesCounts.add(totalAmount != null ? ((Number) totalAmount).intValue() : 0);
                // 销售额 = 单价 * 销售量 估算
                Object price = item.get("price");
                double priceVal = price != null ? ((Number) price).doubleValue() : 0;
                double salesAmount = totalAmount != null ? priceVal * ((Number) totalAmount).intValue() : 0;
                salesAmounts.add(salesAmount);
            }
            
            result.put("goodsNames", goodsNames);
            result.put("salesCounts", salesCounts);
            result.put("salesAmounts", salesAmounts);
            result.put("success", true);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "获取TOP商品统计失败: " + e.getMessage());
        }
        return result;
    }
    
    // 统计数据接口 - 获取库存预警商品列表
    @RequestMapping("/statistics/lowStock")
    @ResponseBody
    public Map<String, Object> getLowStockGoods(HttpServletRequest request) {
        Map<String, Object> result = new HashMap<>();
        try {
            // 从请求参数获取阈值，如果没有则从Session获取，默认为10
            int threshold = 10;
            String thresholdParam = request.getParameter("threshold");
            if (thresholdParam != null && !thresholdParam.trim().isEmpty()) {
                try {
                    threshold = Integer.parseInt(thresholdParam.trim());
                } catch (NumberFormatException e) {
                    threshold = 10;
                }
            } else {
                // 从Session获取已保存的阈值
                HttpSession session = request.getSession();
                if (session.getAttribute("stockThreshold") != null) {
                    threshold = (int) session.getAttribute("stockThreshold");
                }
            }
            
            // 查询库存低于阈值的商品
            List<Goods> lowStockGoods = goodsService.findLowStockGoods(threshold);
            
            // 为每个商品添加分类名称
            for (Goods goods : lowStockGoods) {
                if (goods.getType_id() != null) {
                    Type type = typeService.findTypeById(goods.getType_id());
                    if (type != null) {
                        goods.setTypeName(type.getName());
                    }
                }
            }
            
            result.put("goodsList", lowStockGoods);
            result.put("threshold", threshold);
            result.put("success", true);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "获取库存预警数据失败: " + e.getMessage());
        }
        return result;
    }
    
    /**
     * 设置库存预警阈值（保存到Session）
     */
    @RequestMapping("/stock/setThreshold")
    @ResponseBody
    public Map<String, Object> setStockThreshold(HttpServletRequest request) {
        Map<String, Object> result = new HashMap<>();
        try {
            String thresholdParam = request.getParameter("threshold");
            if (thresholdParam == null || thresholdParam.trim().isEmpty()) {
                result.put("success", false);
                result.put("message", "阈值不能为空");
                return result;
            }
            
            int threshold = Integer.parseInt(thresholdParam.trim());
            if (threshold < 1) {
                result.put("success", false);
                result.put("message", "阈值必须大于0");
                return result;
            }
            
            // 保存阈值到Session
            HttpSession session = request.getSession();
            session.setAttribute("stockThreshold", threshold);
            
            // 查询当前低于阈值的商品数量
            int lowStockCount = goodsService.countLowStockGoods(threshold);
            
            result.put("success", true);
            result.put("message", "阈值已设置为：" + threshold);
            result.put("threshold", threshold);
            result.put("lowStockCount", lowStockCount);
        } catch (NumberFormatException e) {
            result.put("success", false);
            result.put("message", "请输入有效的数字");
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "设置阈值失败: " + e.getMessage());
        }
        return result;
    }
    
    /**
     * 获取当前库存预警阈值（从Session）
     */
    @RequestMapping("/stock/getThreshold")
    @ResponseBody
    public Map<String, Object> getStockThreshold(HttpServletRequest request) {
        Map<String, Object> result = new HashMap<>();
        try {
            HttpSession session = request.getSession();
            Integer threshold = (Integer) session.getAttribute("stockThreshold");
            if (threshold == null) {
                threshold = 10; // 默认阈值
            }
            result.put("success", true);
            result.put("threshold", threshold);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "获取阈值失败: " + e.getMessage());
        }
        return result;
    }
    
    /**
     * 管理员登录后检查库存预警（用于弹窗提示）
     */
    @RequestMapping("/stock/checkAlert")
    @ResponseBody
    public Map<String, Object> checkStockAlert(HttpServletRequest request) {
        Map<String, Object> result = new HashMap<>();
        try {
            // 从Session获取阈值
            HttpSession session = request.getSession();
            Integer threshold = (Integer) session.getAttribute("stockThreshold");
            if (threshold == null) {
                threshold = 10;
            }
            
            // 查询库存低于阈值的商品
            List<Goods> lowStockGoods = goodsService.findLowStockGoods(threshold);
            
            // 为每个商品添加分类名称
            for (Goods goods : lowStockGoods) {
                if (goods.getType_id() != null) {
                    Type type = typeService.findTypeById(goods.getType_id());
                    if (type != null) {
                        goods.setTypeName(type.getName());
                    }
                }
            }
            
            result.put("goodsList", lowStockGoods);
            result.put("count", lowStockGoods.size());
            result.put("threshold", threshold);
            result.put("success", true);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "检查库存预警失败: " + e.getMessage());
        }
        return result;
    }
    
    @RequestMapping("/statistics/userLocation")
    @ResponseBody
    public Map<String, Object> getUserLocationStatistics() {
        Map<String, Object> result = new HashMap<>();
        try {
            // 模拟地域数据
            List<String> provinces = Arrays.asList("北京", "上海", "广州", "深圳", "杭州", "成都", "武汉", "南京", "西安", "重庆");
            List<Integer> userCounts = Arrays.asList(156, 234, 189, 210, 145, 98, 87, 112, 76, 89);
            List<double[]> coordinates = Arrays.asList(
                new double[]{116.4074, 39.9042},   // 北京
                new double[]{121.4737, 31.2304},   // 上海
                new double[]{113.2644, 23.1291},   // 广州
                new double[]{114.0579, 22.5431},   // 深圳
                new double[]{120.1936, 30.2741},   // 杭州
                new double[]{104.0668, 30.5728},   // 成都
                new double[]{114.2879, 30.5928},   // 武汉
                new double[]{118.7969, 32.0603},   // 南京
                new double[]{108.9480, 34.2619},   // 西安
                new double[]{106.5516, 29.5630}    // 重庆
            );
            
            result.put("provinces", provinces);
            result.put("userCounts", userCounts);
            result.put("coordinates", coordinates);
            result.put("success", true);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "获取用户地域分布失败: " + e.getMessage());
        }
        return result;
    }
    
    // 统计页面片段
    @RequestMapping("/statistics/fragment")
    public ModelAndView statisticsFragment() {
        return new ModelAndView("admin/fragments/statistics");
    }
    
    // 库存预警页面片段
    @RequestMapping("/stock/warning")
    public ModelAndView stockWarningFragment() {
        return new ModelAndView("admin/fragments/stockWarning");
    }
    
    // 库存预警页面片段（AJAX加载用）
    @RequestMapping("/stock/warning/fragment")
    public ModelAndView stockWarningFragment2() {
        return new ModelAndView("admin/fragments/stockWarning");
    }
    
    // ==================== 诊断测试接口 ====================
    
    @RequestMapping("/debug/type-data")
    @ResponseBody
    public Map<String, Object> debugTypeData() {
        Map<String, Object> result = new HashMap<>();
        try {
            List<Type> types = typeService.findAll();
            result.put("types", types);
            result.put("typeCount", types.size());
            
            QueryWrapper<Goods> queryWrapper = new QueryWrapper<>();
            List<Goods> goodsList = goodsService.findGoodsWithType(queryWrapper);
            
            List<Map<String, Object>> debugGoods = new ArrayList<>();
            for (Goods g : goodsList) {
                Map<String, Object> item = new HashMap<>();
                item.put("id", g.getId());
                item.put("name", g.getName());
                item.put("type_id", g.getType_id());
                item.put("typeName", g.getTypeName());
                debugGoods.add(item);
            }
            result.put("goodsList", debugGoods);
            result.put("goodsCount", goodsList.size());
            result.put("success", true);
        } catch (Exception e) {
            result.put("success", false);
            result.put("error", e.getMessage());
        }
        return result;
    }
    
    // ==================== 系统管理模块 ====================
    
    /**
     * 管理员设置页面 - 语言切换、夜间模式、修改密码、操作日志
     */
    @RequestMapping("/admin/settings/fragment")
    public ModelAndView adminSettingsFragment(HttpServletRequest request) {
        ModelAndView modelAndView = new ModelAndView("admin/fragments/adminSettings");
        
        // 从Session获取当前语言和夜间模式设置
        HttpSession session = request.getSession();
        String currentLang = (String) session.getAttribute("language");
        Boolean darkMode = (Boolean) session.getAttribute("darkMode");
        
        if (currentLang == null) currentLang = "zh";
        if (darkMode == null) darkMode = false;
        
        modelAndView.addObject("currentLang", currentLang);
        modelAndView.addObject("darkMode", darkMode);
        
        return modelAndView;
    }
    
    /**
     * 操作日志列表页面 - 分页展示
     */
    @RequestMapping("/log/list")
    public ModelAndView logList(HttpServletRequest request) {
        ModelAndView modelAndView = new ModelAndView("admin/adminMain");
        modelAndView.addObject("activeMenu", "system");
        modelAndView.addObject("activeSubMenu", "logList");
        return modelAndView;
    }
    
    /**
     * 操作日志列表片段 - AJAX加载
     */
    @RequestMapping("/log/list/fragment")
    public ModelAndView logListFragment(HttpServletRequest request) {
        ModelAndView modelAndView = new ModelAndView("admin/fragments/logList");
        
        int currentPage = 1;
        try {
            currentPage = Integer.parseInt(request.getParameter("page"));
        } catch (Exception e) {
            currentPage = 1;
        }
        
        String searchAction = request.getParameter("action");
        String searchUsername = request.getParameter("username");
        
        int pageSize = 10;
        Page<Log> page = new Page<>(currentPage, pageSize);
        QueryWrapper<Log> queryWrapper = new QueryWrapper<>();
        
        if (searchAction != null && !searchAction.trim().isEmpty()) {
            queryWrapper.like("action", searchAction.trim());
        }
        if (searchUsername != null && !searchUsername.trim().isEmpty()) {
            queryWrapper.like("username", searchUsername.trim());
        }
        queryWrapper.orderByDesc("create_time");
        
        Page<Log> logPage = logService.findLogsByPage(page, queryWrapper);
        
        modelAndView.addObject("logList", logPage.getRecords());
        modelAndView.addObject("currentPage", currentPage);
        modelAndView.addObject("totalPages", logPage.getPages());
        modelAndView.addObject("totalCount", logPage.getTotal());
        modelAndView.addObject("pageSize", pageSize);
        modelAndView.addObject("searchAction", searchAction);
        modelAndView.addObject("searchUsername", searchUsername);
        
        return modelAndView;
    }
    
    /**
     * 修改密码接口
     */
    @RequestMapping("/password/change")
    @ResponseBody
    public Map<String, Object> changePassword(HttpServletRequest request) {
        Map<String, Object> result = new HashMap<>();
        try {
            String oldPassword = request.getParameter("oldPassword");
            String newPassword = request.getParameter("newPassword");
            
            if (oldPassword == null || oldPassword.trim().isEmpty()) {
                result.put("success", false);
                result.put("message", "请输入原密码");
                return result;
            }
            if (newPassword == null || newPassword.trim().isEmpty()) {
                result.put("success", false);
                result.put("message", "请输入新密码");
                return result;
            }
            
            // 从Session获取当前登录的管理员
            HttpSession session = request.getSession();
            User currentUser = (User) session.getAttribute("user");
            
            if (currentUser == null) {
                result.put("success", false);
                result.put("message", "未登录或登录已过期");
                return result;
            }
            
            // 验证原密码
            if (!currentUser.getPassword().equals(oldPassword)) {
                result.put("success", false);
                result.put("message", "原密码错误");
                
                // 记录操作日志（失败）
                logService.addLog(currentUser.getUsername(), "CHANGE_PASSWORD", 
                    "password change", "修改密码失败：原密码错误", request.getRemoteAddr());
                return result;
            }
            
            // 更新密码
            User updateUser = new User();
            updateUser.setId(currentUser.getId());
            updateUser.setPassword(newPassword);
            int rows = userService.updateUser(updateUser);
            
            if (rows > 0) {
                // 更新Session中的用户信息
                currentUser.setPassword(newPassword);
                session.setAttribute("user", currentUser);
                
                result.put("success", true);
                result.put("message", "密码修改成功");
                
                // 记录操作日志（成功）
                logService.addLog(currentUser.getUsername(), "CHANGE_PASSWORD", 
                    "password change", "修改密码成功", request.getRemoteAddr());
            } else {
                result.put("success", false);
                result.put("message", "密码修改失败");
            }
            
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "操作失败: " + e.getMessage());
        }
        return result;
    }
    
    /**
     * 切换语言接口
     */
    @RequestMapping("/language/switch")
    @ResponseBody
    public Map<String, Object> switchLanguage(HttpServletRequest request) {
        Map<String, Object> result = new HashMap<>();
        try {
            String lang = request.getParameter("lang");
            if (lang == null || (!"zh".equals(lang) && !"en".equals(lang))) {
                lang = "zh";
            }
            
            HttpSession session = request.getSession();
            session.setAttribute("language", lang);
            
            result.put("success", true);
            result.put("message", "语言已切换为" + ("zh".equals(lang) ? "中文" : "English"));
            result.put("lang", lang);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "切换语言失败: " + e.getMessage());
        }
        return result;
    }
    
    /**
     * 切换夜间模式接口
     */
    @RequestMapping("/darkmode/switch")
    @ResponseBody
    public Map<String, Object> switchDarkMode(HttpServletRequest request) {
        Map<String, Object> result = new HashMap<>();
        try {
            String enabled = request.getParameter("enabled");
            boolean isEnabled = "true".equalsIgnoreCase(enabled);
            
            HttpSession session = request.getSession();
            session.setAttribute("darkMode", isEnabled);
            
            result.put("success", true);
            result.put("message", isEnabled ? "已开启夜间模式" : "已关闭夜间模式");
            result.put("enabled", isEnabled);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "切换夜间模式失败: " + e.getMessage());
        }
        return result;
    }
    
    /**
     * 管理员首次登录时添加登录日志
     */
    private void logAdminLogin(String username, String ip, HttpSession session) {
        // 检查是否已经记录过本次登录
        Boolean loginLogged = (Boolean) session.getAttribute("loginLogged");
        if (loginLogged == null || !loginLogged) {
            logService.addLog(username, "LOGIN", "admin login", "管理员登录系统", ip);
            session.setAttribute("loginLogged", true);
        }
    }
    
    // ==================== 骑手管理 ====================
    
    /**
     * 骑手列表页面 - 返回adminMain主框架
     */
    @RequestMapping("/rider/list")
    public ModelAndView riderList(HttpServletRequest request) {
        ModelAndView modelAndView = new ModelAndView("admin/adminMain");
        
        int currentPage = 1;
        try {
            currentPage = Integer.parseInt(request.getParameter("page"));
        } catch (Exception e) {
            currentPage = 1;
        }
        
        int pageSize = 10;
        Page<Rider> page = new Page<>(currentPage, pageSize);
        QueryWrapper<Rider> queryWrapper = new QueryWrapper<>();
        queryWrapper.orderByDesc("id");
        
        Page<Rider> riderPage = riderService.findByPage(page, queryWrapper);
        
        modelAndView.addObject("riderList", riderPage.getRecords());
        modelAndView.addObject("currentPage", currentPage);
        modelAndView.addObject("totalPages", riderPage.getPages());
        modelAndView.addObject("totalCount", riderPage.getTotal());
        modelAndView.addObject("pageSize", pageSize);
        modelAndView.addObject("activeMenu", "rider");
        modelAndView.addObject("activeSubMenu", "riderList");
        
        return modelAndView;
    }
    
    /**
     * 骑手列表片段 - 用于AJAX异步加载
     */
    @RequestMapping("/rider/list/fragment")
    public ModelAndView riderListFragment(HttpServletRequest request) {
        ModelAndView modelAndView = new ModelAndView("admin/fragments/riderList");
        
        int currentPage = 1;
        try {
            currentPage = Integer.parseInt(request.getParameter("page"));
        } catch (Exception e) {
            currentPage = 1;
        }
        
        int pageSize = 10;
        Page<Rider> page = new Page<>(currentPage, pageSize);
        QueryWrapper<Rider> queryWrapper = new QueryWrapper<>();
        queryWrapper.orderByDesc("id");
        
        Page<Rider> riderPage = riderService.findByPage(page, queryWrapper);
        
        modelAndView.addObject("riderList", riderPage.getRecords());
        modelAndView.addObject("currentPage", currentPage);
        modelAndView.addObject("totalPages", riderPage.getPages());
        modelAndView.addObject("totalCount", riderPage.getTotal());
        modelAndView.addObject("pageSize", pageSize);
        
        return modelAndView;
    }
    
    /**
     * 新增骑手页面片段
     */
    @RequestMapping("/rider/add")
    public ModelAndView addRiderFragment() {
        return new ModelAndView("admin/fragments/riderAdd");
    }
    
    /**
     * 保存骑手 - 新增骑手账号
     */
    @RequestMapping("/rider/save")
    @ResponseBody
    public Map<String, Object> saveRider(HttpServletRequest request) {
        Map<String, Object> result = new HashMap<>();
        
        String username = request.getParameter("username");
        String password = request.getParameter("password");
        String name = request.getParameter("name");
        String phone = request.getParameter("phone");
        String idCard = request.getParameter("idCard");
        String plateNo = request.getParameter("plateNo");
        
        // 校验必填字段
        if (username == null || username.trim().isEmpty()) {
            result.put("success", false);
            result.put("message", "登录账号不能为空");
            return result;
        }
        if (password == null || password.trim().isEmpty()) {
            result.put("success", false);
            result.put("message", "登录密码不能为空");
            return result;
        }
        if (name == null || name.trim().isEmpty()) {
            result.put("success", false);
            result.put("message", "骑手姓名不能为空");
            return result;
        }
        if (phone == null || phone.trim().isEmpty()) {
            result.put("success", false);
            result.put("message", "手机号不能为空");
            return result;
        }
        
        // 检查用户名是否已存在
        Rider existing = riderService.findByUsername(username.trim());
        if (existing != null) {
            result.put("success", false);
            result.put("message", "该账号名已被占用");
            return result;
        }
        
        try {
            Rider rider = new Rider();
            rider.setUsername(username.trim());
            // 密码MD5加密后存储
            rider.setPassword(DigestUtils.md5DigestAsHex(password.trim().getBytes()));
            rider.setName(name.trim());
            rider.setPhone(phone.trim());
            rider.setIdCard(idCard != null && !idCard.trim().isEmpty() ? idCard.trim() : null);
            rider.setPlateNo(plateNo != null && !plateNo.trim().isEmpty() ? plateNo.trim() : null);
            rider.setStatus(1); // 默认在职
            rider.setOnline(0); // 默认离线
            
            int rows = riderService.addRider(rider);
            if (rows > 0) {
                result.put("success", true);
                result.put("message", "新增骑手成功");
                // 记录操作日志
                try {
                    User currentUser = (User) request.getSession().getAttribute("user");
                    String adminUser = (currentUser != null) ? currentUser.getUsername() : "admin";
                    logService.addLog(adminUser, "ADD_RIDER", 
                        "骑手账号=" + username, "新增骑手", 
                        request.getRemoteAddr());
                } catch (Exception logEx) {
                    System.out.println("[日志] 记录新增骑手失败: " + logEx.getMessage());
                }
            } else {
                result.put("success", false);
                result.put("message", "新增骑手失败");
            }
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "新增骑手失败: " + e.getMessage());
        }
        
        return result;
    }
    
    /**
     * 编辑骑手页面片段
     */
    @RequestMapping("/rider/edit")
    public ModelAndView editRiderFragment(HttpServletRequest request) {
        ModelAndView modelAndView = new ModelAndView("admin/fragments/riderAdd");
        
        String riderId = request.getParameter("id");
        if (riderId != null && !riderId.trim().isEmpty()) {
            Rider rider = riderService.findById(Integer.parseInt(riderId));
            modelAndView.addObject("rider", rider);
            modelAndView.addObject("editMode", true);
        }
        
        return modelAndView;
    }
    
    /**
     * 更新骑手信息
     */
    @RequestMapping("/rider/update")
    @ResponseBody
    public Map<String, Object> updateRider(HttpServletRequest request) {
        Map<String, Object> result = new HashMap<>();
        
        String id = request.getParameter("id");
        String password = request.getParameter("password");
        String name = request.getParameter("name");
        String phone = request.getParameter("phone");
        String idCard = request.getParameter("idCard");
        String plateNo = request.getParameter("plateNo");
        
        if (id == null || id.trim().isEmpty()) {
            result.put("success", false);
            result.put("message", "骑手ID不能为空");
            return result;
        }
        
        try {
            Rider rider = riderService.findById(Integer.parseInt(id));
            if (rider == null) {
                result.put("success", false);
                result.put("message", "骑手不存在");
                return result;
            }
            
            if (password != null && !password.trim().isEmpty()) {
                rider.setPassword(DigestUtils.md5DigestAsHex(password.trim().getBytes()));
            }
            if (name != null && !name.trim().isEmpty()) {
                rider.setName(name.trim());
            }
            if (phone != null && !phone.trim().isEmpty()) {
                rider.setPhone(phone.trim());
            }
            rider.setIdCard(idCard != null && !idCard.trim().isEmpty() ? idCard.trim() : null);
            rider.setPlateNo(plateNo != null && !plateNo.trim().isEmpty() ? plateNo.trim() : null);
            
            int rows = riderService.updateRider(rider);
            if (rows > 0) {
                result.put("success", true);
                result.put("message", "修改骑手信息成功");
                // 记录操作日志
                try {
                    User currentUser = (User) request.getSession().getAttribute("user");
                    String adminUser = (currentUser != null) ? currentUser.getUsername() : "admin";
                    logService.addLog(adminUser, "EDIT_RIDER", 
                        "骑手ID=" + id, "修改骑手信息", 
                        request.getRemoteAddr());
                } catch (Exception logEx) {
                    System.out.println("[日志] 记录修改骑手失败: " + logEx.getMessage());
                }
            } else {
                result.put("success", false);
                result.put("message", "修改骑手信息失败");
            }
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "修改骑手信息失败: " + e.getMessage());
        }
        
        return result;
    }
    
    /**
     * 禁用/启用骑手
     */
    @RequestMapping("/rider/status")
    @ResponseBody
    public Map<String, Object> changeRiderStatus(HttpServletRequest request) {
        Map<String, Object> result = new HashMap<>();
        
        String id = request.getParameter("id");
        String status = request.getParameter("status");
        
        if (id == null || id.trim().isEmpty()) {
            result.put("success", false);
            result.put("message", "骑手ID不能为空");
            return result;
        }
        
        try {
            int statusVal = (status != null && "1".equals(status)) ? 1 : 0;
            int rows = riderService.updateStatus(Integer.parseInt(id), statusVal);
            if (rows > 0) {
                result.put("success", true);
                result.put("message", statusVal == 1 ? "已启用骑手" : "已禁用骑手");
                // 记录操作日志
                try {
                    User currentUser = (User) request.getSession().getAttribute("user");
                    String adminUser = (currentUser != null) ? currentUser.getUsername() : "admin";
                    logService.addLog(adminUser, "EDIT_RIDER", 
                        "骑手ID=" + id, statusVal == 1 ? "启用骑手" : "禁用骑手", 
                        request.getRemoteAddr());
                } catch (Exception logEx) {
                    System.out.println("[日志] 记录骑手状态变更失败: " + logEx.getMessage());
                }
            } else {
                result.put("success", false);
                result.put("message", "操作失败");
            }
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "操作失败: " + e.getMessage());
        }
        
        return result;
    }
    
    // ==================== 配送管理 ====================
    
    /**
     * 分配配送页面片段 - 列出可分配订单（status=2 已付款未发货）
     */
    @RequestMapping("/delivery/assign")
    public ModelAndView deliveryAssignFragment() {
        ModelAndView modelAndView = new ModelAndView("admin/fragments/deliveryAssign");
        
        // 查询已付款（status=2）的订单，这些订单可以分配给骑手
        QueryWrapper<Order> orderQuery = new QueryWrapper<>();
        orderQuery.eq("status", 2);
        orderQuery.orderByDesc("datetime");
        List<Order> pendingOrders = orderService.findOrderList(orderQuery);
        modelAndView.addObject("pendingOrders", pendingOrders);
        
        // 查询所有在职骑手（status=1）
        QueryWrapper<Rider> riderQuery = new QueryWrapper<>();
        riderQuery.eq("status", 1);
        List<Rider> riders = riderService.findAll();
        modelAndView.addObject("riders", riders);
        
        return modelAndView;
    }
    
    /**
     * 保存配送分配 - 创建配送单并更新订单状态为已发货
     */
    @RequestMapping("/delivery/assign/save")
    @ResponseBody
    public Map<String, Object> saveDeliveryAssign(HttpServletRequest request) {
        Map<String, Object> result = new HashMap<>();
        
        String orderId = request.getParameter("orderId");
        String riderId = request.getParameter("riderId");
        
        if (orderId == null || orderId.trim().isEmpty()) {
            result.put("success", false);
            result.put("message", "订单ID不能为空");
            return result;
        }
        if (riderId == null || riderId.trim().isEmpty()) {
            result.put("success", false);
            result.put("message", "请选择骑手");
            return result;
        }
        
        try {
            // 检查订单是否存在且状态为已付款(2)
            Order order = orderService.findOrderList(new QueryWrapper<Order>().eq("id", orderId)).stream().findFirst().orElse(null);
            if (order == null) {
                result.put("success", false);
                result.put("message", "订单不存在");
                return result;
            }
            if (order.getStatus() != 2) {
                result.put("success", false);
                result.put("message", "只有已付款订单才能分配配送");
                return result;
            }
            
            // 创建配送单
            Delivery delivery = new Delivery();
            delivery.setOrderId(orderId);
            delivery.setRiderId(Integer.parseInt(riderId));
            delivery.setStatus(0); // 0=待接单
            delivery.setAssignTime(new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new java.util.Date()));
            
            int deliveryRows = deliveryService.addDelivery(delivery);
            
            // 更新订单状态为已发货(3)
            orderService.updateOrderStatus(orderId, 3);
            
            if (deliveryRows > 0) {
                result.put("success", true);
                result.put("message", "配送分配成功");
                // 记录操作日志
                try {
                    User currentUser = (User) request.getSession().getAttribute("user");
                    String adminUser = (currentUser != null) ? currentUser.getUsername() : "admin";
                    logService.addLog(adminUser, "ASSIGN_DELIVERY", 
                        "订单ID=" + orderId + ", 骑手ID=" + riderId, 
                        "分配配送给骑手", request.getRemoteAddr());
                } catch (Exception logEx) {
                    System.out.println("[日志] 记录配送分配失败: " + logEx.getMessage());
                }
            } else {
                result.put("success", false);
                result.put("message", "配送分配失败");
            }
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "配送分配失败: " + e.getMessage());
        }
        
        return result;
    }
    
    // ==================== 订单佣金设置 ====================
    
    /**
     * 设置订单佣金 - 管理员可为订单设置佣金金额
     */
    @RequestMapping("/order/commission")
    @ResponseBody
    public Map<String, Object> setOrderCommission(HttpServletRequest request) {
        Map<String, Object> result = new HashMap<>();
        
        String orderId = request.getParameter("orderId");
        String commission = request.getParameter("commission");
        
        if (orderId == null || orderId.trim().isEmpty()) {
            result.put("success", false);
            result.put("message", "订单ID不能为空");
            return result;
        }
        if (commission == null || commission.trim().isEmpty()) {
            result.put("success", false);
            result.put("message", "佣金金额不能为空");
            return result;
        }
        
        try {
            float commissionVal = Float.parseFloat(commission.trim());
            if (commissionVal < 0) {
                result.put("success", false);
                result.put("message", "佣金金额不能为负数");
                return result;
            }
            
            // 创建Order对象，仅更新commission字段
            Order order = new Order();
            order.setId(orderId);
            order.setCommission(commissionVal);
            int rows = orderService.updateOrder(order);
            
            if (rows > 0) {
                result.put("success", true);
                result.put("message", "佣金设置成功");
                // 记录操作日志
                try {
                    User currentUser = (User) request.getSession().getAttribute("user");
                    String adminUser = (currentUser != null) ? currentUser.getUsername() : "admin";
                    logService.addLog(adminUser, "SET_COMMISSION", 
                        "订单ID=" + orderId, "设置佣金=" + commissionVal, 
                        request.getRemoteAddr());
                } catch (Exception logEx) {
                    System.out.println("[日志] 记录佣金设置失败: " + logEx.getMessage());
                }
            } else {
                result.put("success", false);
                result.put("message", "佣金设置失败，订单不存在");
            }
        } catch (NumberFormatException e) {
            result.put("success", false);
            result.put("message", "佣金金额格式不正确");
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "佣金设置失败: " + e.getMessage());
        }
        
        return result;
    }
}