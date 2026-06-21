package com.fr.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fr.javaBean.Rider;

/**
 * 骑手数据访问层，继承 MyBatis-Plus 的 BaseMapper
 * 提供骑手表的基础 CRUD 操作
 */
public interface RiderMapper extends BaseMapper<Rider> {
}