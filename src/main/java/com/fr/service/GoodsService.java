package com.fr.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fr.javaBean.Goods;

import java.util.List;

public interface GoodsService {

    public List<Goods> findGoods(QueryWrapper<Goods> goodsQueryWrapper);
    
    Page<Goods> findGoodsByPage(Page<Goods> page, QueryWrapper<Goods> queryWrapper);
    
    List<Goods> findGoodsWithType(QueryWrapper<Goods> queryWrapper);
    
    Goods findGoodsById(int goodsId);
    
    Goods findGoodsDetailWithType(int goodsId);
    
    int updateGoods(Goods goods);
    
    int deleteGoods(int goodsId);
    
    int decreaseStock(int goodsId);
    
    int increaseStock(int goodsId, int amount);
    
    int addGoods(Goods goods);
    
    /**
     * 获取指定条件的商品数量
     * @param queryWrapper 查询条件
     * @return 商品数量
     */
    int count(QueryWrapper<Goods> queryWrapper);
    
    /**
     * 查询库存预警商品（库存低于阈值）
     * @param threshold 库存阈值，默认10
     * @return 库存预警商品列表
     */
    List<Goods> findLowStockGoods(int threshold);
    
    /**
     * 获取库存预警商品数量
     * @param threshold 库存阈值，默认10
     * @return 库存预警商品数量
     */
    int countLowStockGoods(int threshold);
}
