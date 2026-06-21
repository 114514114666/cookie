package com.fr.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.fr.javaBean.Type;
import com.fr.mapper.TypeMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 分类 Service 实现类
 * 关键修复：type 是 MySQL 保留关键字，必须使用 TypeMapper 中自定义的 @Select/@Insert/@Update/@Delete SQL
 * （带反引号包裹表名），不能使用 MyBatis-Plus 自动生成的方法（如 selectById、selectList、insert、updateById、deleteById）
 */
@Service
public class TypeServiceImpl implements TypeService {

    @Autowired
    TypeMapper typeMapper;

    @Override
    public List<Type> findTypes(QueryWrapper<Type> typeQueryWrapper) {
        // 不使用 typeMapper.selectList(queryWrapper)，因为可能生成不带反引号的SQL
        return typeMapper.findAllTypes();
    }

    @Override
    public List<Type> findAll() {
        List<Type> types = typeMapper.findAllTypes();
        System.out.println("[DEBUG] TypeService.findAll: 返回分类数量=" + types.size());
        for (Type t : types) {
            System.out.println("[DEBUG]   Type: id=" + t.getId() + ", name=" + t.getName());
        }
        return types;
    }

    @Override
    public Type findTypeById(Integer id) {
        if (id == null || id <= 0) {
            return null;
        }
        // 使用自定义SQL：SELECT id, name FROM `type` WHERE id = ?
        return typeMapper.findTypeById(id);
    }

    @Override
    public int addType(Type type) {
        if (type == null || type.getName() == null) {
            return 0;
        }
        // 使用自定义SQL，避免type保留关键字问题
        return typeMapper.insertType(type.getName());
    }

    @Override
    public int updateType(Type type) {
        if (type == null || type.getId() == null || type.getName() == null) {
            return 0;
        }
        // 使用自定义SQL，避免type保留关键字问题
        return typeMapper.updateType(type.getId(), type.getName());
    }

    @Override
    public int deleteType(Integer id) {
        if (id == null) {
            return 0;
        }
        // 使用自定义SQL，避免type保留关键字问题
        return typeMapper.deleteTypeById(id);
    }
}
