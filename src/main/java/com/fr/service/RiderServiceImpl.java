package com.fr.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fr.javaBean.Rider;
import com.fr.mapper.RiderMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.DigestUtils;

import javax.annotation.Resource;
import java.util.List;

/**
 * 骑手服务实现类
 * 实现骑手相关的业务逻辑
 */
@Service
public class RiderServiceImpl implements RiderService {

    @Resource
    private RiderMapper riderMapper;

    @Override
    public Rider login(String username, String password) {
        // 对密码进行MD5加密后再查询
        String md5Password = DigestUtils.md5DigestAsHex(password.getBytes());
        QueryWrapper<Rider> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("username", username)
                    .eq("password", md5Password);
        return riderMapper.selectOne(queryWrapper);
    }

    @Override
    @Transactional
    public int addRider(Rider rider) {
        return riderMapper.insert(rider);
    }

    @Override
    @Transactional
    public int updateRider(Rider rider) {
        return riderMapper.updateById(rider);
    }

    @Override
    public Rider findById(Integer id) {
        return riderMapper.selectById(id);
    }

    @Override
    public List<Rider> findAll() {
        return riderMapper.selectList(null);
    }

    @Override
    public Page<Rider> findByPage(Page<Rider> page, QueryWrapper<Rider> queryWrapper) {
        return riderMapper.selectPage(page, queryWrapper);
    }

    @Override
    public int count(QueryWrapper<Rider> queryWrapper) {
        return riderMapper.selectCount(queryWrapper).intValue();
    }

    @Override
    @Transactional
    public int updateStatus(Integer id, int status) {
        // 只更新 status 字段（禁用/启用）
        Rider rider = new Rider();
        rider.setId(id);
        rider.setStatus(status);
        return riderMapper.updateById(rider);
    }

    @Override
    @Transactional
    public int updateOnline(Integer id, int online) {
        // 只更新 online 字段（上下线）
        Rider rider = new Rider();
        rider.setId(id);
        rider.setOnline(online);
        return riderMapper.updateById(rider);
    }

    @Override
    public Rider findByUsername(String username) {
        QueryWrapper<Rider> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("username", username);
        return riderMapper.selectOne(queryWrapper);
    }
}