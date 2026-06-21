package com.fr.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fr.javaBean.Type;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 分类 Mapper 接口
 * 注意：type 是 MySQL 保留关键字，所有自定义 SQL 必须使用反引号包裹表名
 */
@Mapper
public interface TypeMapper extends BaseMapper<Type> {

    /**
     * 查询所有分类
     * 使用显式SQL，避免type关键字问题
     */
    @Select("SELECT id, name FROM `type` ORDER BY id")
    List<Type> findAllTypes();

    /**
     * 根据ID查询分类
     * 使用显式SQL，避免type关键字问题
     */
    @Select("SELECT id, name FROM `type` WHERE id = #{id}")
    Type findTypeById(@Param("id") Integer id);

    /**
     * 新增分类
     * 使用显式SQL，避免type关键字问题
     */
    @Insert("INSERT INTO `type` (name) VALUES (#{name})")
    int insertType(@Param("name") String name);

    /**
     * 更新分类
     * 使用显式SQL，避免type关键字问题
     */
    @Update("UPDATE `type` SET name = #{name} WHERE id = #{id}")
    int updateType(@Param("id") Integer id, @Param("name") String name);

    /**
     * 删除分类
     * 使用显式SQL，避免type关键字问题
     */
    @Delete("DELETE FROM `type` WHERE id = #{id}")
    int deleteTypeById(@Param("id") Integer id);
}
