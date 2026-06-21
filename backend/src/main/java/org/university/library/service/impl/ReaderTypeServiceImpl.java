package org.university.library.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.university.library.common.BizException;
import org.university.library.entity.Reader;
import org.university.library.entity.ReaderType;
import org.university.library.mapper.ReaderMapper;
import org.university.library.mapper.ReaderTypeMapper;
import org.university.library.service.ReaderTypeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.Serializable;

@Service
public class ReaderTypeServiceImpl extends ServiceImpl<ReaderTypeMapper, ReaderType> implements ReaderTypeService {

    @Autowired
    private ReaderMapper readerMapper;

    @Override
    public boolean removeById(Serializable id) {
        long count = readerMapper.selectCount(new LambdaQueryWrapper<Reader>().eq(Reader::getReaderTypeId, id));
        if (count > 0) {
            throw new BizException("该读者类型下有 " + count + " 位读者，无法删除。请先将关联读者迁移到其他类型");
        }
        return super.removeById(id);
    }
}
