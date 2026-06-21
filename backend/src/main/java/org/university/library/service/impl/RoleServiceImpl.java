package org.university.library.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.university.library.common.BizException;
import org.university.library.entity.Role;
import org.university.library.entity.User;
import org.university.library.mapper.RoleMapper;
import org.university.library.mapper.UserMapper;
import org.university.library.service.RoleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.Serializable;

@Service
public class RoleServiceImpl extends ServiceImpl<RoleMapper, Role> implements RoleService {

    @Autowired
    private UserMapper userMapper;

    @Override
    public boolean removeById(Serializable id) {
        long count = userMapper.selectCount(new LambdaQueryWrapper<User>().eq(User::getRoleId, id));
        if (count > 0) {
            throw new BizException("该角色下有 " + count + " 位用户，无法删除。请先将用户迁移到其他角色");
        }
        return super.removeById(id);
    }
}
