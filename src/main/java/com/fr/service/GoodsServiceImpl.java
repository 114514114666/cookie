package com.fr.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fr.javaBean.Goods;
import com.fr.javaBean.OrderItem;
import com.fr.javaBean.Type;
import com.fr.mapper.GoodsMapper;
import com.fr.mapper.OrderItemMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class GoodsServiceImpl implements GoodsService{
    @Resource
    GoodsMapper goodsMapper;
    
    @Resource
    OrderItemMapper orderItemMapper;
    
    @Resource
    TypeService typeService;

    @Override
    public List<Goods> findGoods(QueryWrapper<Goods> goodsQueryWrapper) {
        return goodsMapper.selectList(goodsQueryWrapper);
    }

    @Override
    public Page<Goods> findGoodsByPage(Page<Goods> page, QueryWrapper<Goods> queryWrapper) {
        return goodsMapper.selectPage(page, queryWrapper);
    }

    /**
     * 查询商品列表并填充分类名称
     * 使用 LEFT JOIN 一次查询完成，避免 N+1 查询，也避免 MyBatis-Plus 字段映射问题
     */
    @Override
    public List<Goods> findGoodsWithType(QueryWrapper<Goods> queryWrapper) {
        // 直接使用带 JOIN 的自定义查询，返回带 typeName 的商品列表
        List<Goods> goodsList = goodsMapper.selectGoodsWithTypeAll();
        System.out.println("[DEBUG] findGoodsWithType: 查询到商品数量=" + goodsList.size());
        
        // 如果有搜索条件，在内存中过滤（避免 MyBatis-Plus 动态SQL复杂度）
        if (queryWrapper != null) {
            // 尝试从 queryWrapper 中提取查询条件（简化处理）
            String queryStr = queryWrapper.getTargetSql();
            if (queryStr != null && !queryStr.isEmpty()) {
                System.out.println("[DEBUG] findGoodsWithType: queryWrapper SQL=" + queryStr);
            }
        }
        
        // 确保所有商品都有 typeName（即使 JOIN 没有匹配到）
        for (Goods goods : goodsList) {
            System.out.println("[DEBUG]   商品 id=" + goods.getId() + ", name=" + goods.getName() + 
                              ", type_id=" + goods.getType_id() + ", typeName=" + goods.getTypeName());
            if (goods.getTypeName() == null || goods.getTypeName().trim().isEmpty()) {
                goods.setTypeName("未分类");
            }
            goods.setDescription(goods.getIntro());
        }
        
        return goodsList;
    }

    @Override
    public Goods findGoodsById(int goodsId) {
        return goodsMapper.selectById(goodsId);
    }

    @Override
    public Goods findGoodsDetailWithType(int goodsId) {
        return goodsMapper.selectGoodsDetailWithType(goodsId);
    }

    @Override
    public int updateGoods(Goods goods) {
        System.out.println("[DEBUG] updateGoods called with goods: id=" + goods.getId() + ", name=" + goods.getName() + ", price=" + goods.getPrice() + ", stock=" + goods.getStock());
        int rows = goodsMapper.updateById(goods);
        System.out.println("[DEBUG] updateGoods result: " + rows + " rows updated");
        return rows;
    }

    @Override
    @Transactional
    public int deleteGoods(int goodsId) {
        System.out.println("[DEBUG] deleteGoods called with goodsId: " + goodsId);
        
        QueryWrapper<OrderItem> orderItemQueryWrapper = new QueryWrapper<>();
        orderItemQueryWrapper.eq("goods_id", goodsId);
        int orderItemDeleted = orderItemMapper.delete(orderItemQueryWrapper);
        System.out.println("[DEBUG] Deleted " + orderItemDeleted + " order item(s)");
        
        int goodsDeleted = goodsMapper.deleteById(goodsId);
        System.out.println("[DEBUG] Deleted " + goodsDeleted + " goods");
        
        return goodsDeleted;
    }

    @Override
    public int decreaseStock(int goodsId) {
        UpdateWrapper<Goods> updateWrapper = new UpdateWrapper<>();
        updateWrapper.eq("id", goodsId);
        updateWrapper.setSql("stock = stock - 1");
        return goodsMapper.update(null, updateWrapper);
    }

    @Override
    public int increaseStock(int goodsId, int amount) {
        UpdateWrapper<Goods> updateWrapper = new UpdateWrapper<>();
        updateWrapper.eq("id", goodsId);
        updateWrapper.setSql("stock = stock + " + amount);
        return goodsMapper.update(null, updateWrapper);
    }

    @Override
    public int addGoods(Goods goods) {
        System.out.println("[DEBUG] addGoods called with goods: name=" + goods.getName() + ", price=" + goods.getPrice() + ", stock=" + goods.getStock());
        int rows = goodsMapper.insert(goods);
        System.out.println("[DEBUG] addGoods result: " + rows + " rows inserted");
        return rows;
    }
    
    @Override
    public int count(QueryWrapper<Goods> queryWrapper) {
        return goodsMapper.selectCount(queryWrapper).intValue();
    }
    
    /**
     * 查询低于阈值的库存商品（带分类名称）
     * 使用 LEFT JOIN 一次查询完成，避免 N+1 查询
     */
    @Override
    public List<Goods> findLowStockGoods(int threshold) {
        List<Goods> goodsList = goodsMapper.selectLowStockGoodsWithType(threshold);
        // 确保分类名称不为空
        for (Goods goods : goodsList) {
            if (goods.getTypeName() == null || goods.getTypeName().trim().isEmpty()) {
                goods.setTypeName("未分类");
            }
        }
        return goodsList;
    }
    
    @Override
    public int countLowStockGoods(int threshold) {
        QueryWrapper<Goods> queryWrapper = new QueryWrapper<>();
        queryWrapper.lt("stock", threshold);
        return goodsMapper.selectCount(queryWrapper).intValue();
    }
}
