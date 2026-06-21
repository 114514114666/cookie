package com.fr.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.fr.javaBean.Goods;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface GoodsMapper extends BaseMapper<Goods> {
    
    @Select("SELECT g.*, t.name as typeName, g.intro as description FROM goods g LEFT JOIN `type` t ON g.type_id = t.id ORDER BY g.id DESC")
    List<Goods> selectGoodsWithTypeAll();
    
    @Select("SELECT g.*, t.name as typeName, g.intro as description FROM goods g LEFT JOIN `type` t ON g.type_id = t.id WHERE g.id = #{goodsId}")
    Goods selectGoodsDetailWithType(@Param("goodsId") Integer goodsId);
    
    @Select("SELECT g.*, t.name as typeName, g.intro as description FROM goods g LEFT JOIN `type` t ON g.type_id = t.id WHERE g.stock < #{threshold} ORDER BY g.stock ASC")
    List<Goods> selectLowStockGoodsWithType(@Param("threshold") int threshold);
}
