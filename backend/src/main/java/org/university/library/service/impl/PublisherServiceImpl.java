package org.university.library.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.university.library.common.BizException;
import org.university.library.entity.Publisher;
import org.university.library.mapper.BookPublisherMapper;
import org.university.library.mapper.PublisherMapper;
import org.university.library.service.PublisherService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.Serializable;
import java.util.Map;

@Service
public class PublisherServiceImpl extends ServiceImpl<PublisherMapper, Publisher> implements PublisherService {

    @Autowired
    private BookPublisherMapper bookPublisherMapper;

    @Override
    public boolean removeById(Serializable id) {
        long count = bookPublisherMapper.countByPublisherId(Long.valueOf(String.valueOf(id)));
        if (count > 0) {
            throw new BizException("该出版社下有 " + count + " 本图书，无法删除。请先迁移或删除关联图书");
        }
        return super.removeById(id);
    }

    @Override
    public Map<String, Object> contactByIsbn(String isbn) {
        Map<String, Object> result = baseMapper.selectContactByIsbn(isbn);
        if (result == null) {
            throw new BizException("未找到该图书对应的出版社");
        }
        return result;
    }
}
