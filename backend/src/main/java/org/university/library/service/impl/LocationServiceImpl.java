package org.university.library.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.university.library.common.BizException;
import org.university.library.entity.Book;
import org.university.library.entity.Location;
import org.university.library.mapper.BookMapper;
import org.university.library.mapper.LocationMapper;
import org.university.library.service.LocationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.Serializable;

@Service
public class LocationServiceImpl extends ServiceImpl<LocationMapper, Location> implements LocationService {

    @Autowired
    private BookMapper bookMapper;

    @Override
    public boolean removeById(Serializable id) {
        long count = bookMapper.selectCount(new LambdaQueryWrapper<Book>().eq(Book::getLocationId, id));
        if (count > 0) {
            throw new BizException("该书架位置下有 " + count + " 本图书，无法删除。请先迁移或删除关联图书");
        }
        return super.removeById(id);
    }
}
