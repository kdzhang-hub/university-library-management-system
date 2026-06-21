package org.university.library.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.university.library.common.BizException;
import org.university.library.entity.Category;
import org.university.library.mapper.BookCategoryMapper;
import org.university.library.mapper.CategoryMapper;
import org.university.library.service.CategoryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.Serializable;

@Service
public class CategoryServiceImpl extends ServiceImpl<CategoryMapper, Category> implements CategoryService {

    @Autowired
    private BookCategoryMapper bookCategoryMapper;

    @Override
    public boolean removeById(Serializable id) {
        long count = bookCategoryMapper.countByCategoryId(Long.valueOf(String.valueOf(id)));
        if (count > 0) {
            throw new BizException("该类别下有 " + count + " 本图书，无法删除。请先迁移或删除关联图书");
        }
        return super.removeById(id);
    }
}
