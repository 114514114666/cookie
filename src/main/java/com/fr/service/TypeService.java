package com.fr.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.fr.javaBean.Type;

import java.util.List;

/**
 * 分类 Service 接口
 */
public interface TypeService {

    public List<Type> findTypes(QueryWrapper<Type> typeQueryWrapper);

    /**
     * 查询所有分类
     * @return 分类列表
     */
    public List<Type> findAll();

    /**
     * 根据ID查询分类
     * @param id 分类ID
     * @return 分类对象
     */
    public Type findTypeById(Integer id);

    public int addType(Type type);

    public int updateType(Type type);

    public int deleteType(Integer id);
}
