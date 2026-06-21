package com.fr.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fr.javaBean.Rider;

import java.util.List;

/**
 * 骑手服务接口
 * 定义骑手相关的业务逻辑方法
 */
public interface RiderService {

    /**
     * 骑手登录验证
     * @param username 用户名
     * @param password 密码
     * @return 登录成功的骑手对象，失败返回 null
     */
    Rider login(String username, String password);

    /**
     * 新增骑手
     * @param rider 骑手对象
     * @return 影响的行数
     */
    int addRider(Rider rider);

    /**
     * 更新骑手信息
     * @param rider 骑手对象
     * @return 影响的行数
     */
    int updateRider(Rider rider);

    /**
     * 根据ID查询骑手
     * @param id 骑手ID
     * @return 骑手对象
     */
    Rider findById(Integer id);

    /**
     * 查询所有骑手
     * @return 骑手列表
     */
    List<Rider> findAll();

    /**
     * 分页查询骑手列表
     * @param page 分页对象
     * @param queryWrapper 查询条件
     * @return 分页结果
     */
    Page<Rider> findByPage(Page<Rider> page, QueryWrapper<Rider> queryWrapper);

    /**
     * 统计骑手数量
     * @param queryWrapper 查询条件
     * @return 骑手数量
     */
    int count(QueryWrapper<Rider> queryWrapper);

    /**
     * 更新骑手状态（禁用/启用）
     * @param id 骑手ID
     * @param status 状态值: 1=在职, 0=禁用
     * @return 影响的行数
     */
    int updateStatus(Integer id, int status);

    /**
     * 更新骑手上下线状态
     * @param id 骑手ID
     * @param online 在线状态: 1=在线, 0=离线
     * @return 影响的行数
     */
    int updateOnline(Integer id, int online);

    /**
     * 根据用户名查询骑手
     * @param username 用户名
     * @return 骑手对象
     */
    Rider findByUsername(String username);
}