package org.university.library.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import org.university.library.dto.ReaderDtos;
import org.university.library.entity.Reader;

public interface ReaderService extends IService<Reader> {
    Page<Reader> search(long pageNo, long pageSize, String keyword, String department, String status);

    void createReader(ReaderDtos.ReaderCreateRequest request);

    void updateReader(String readerCardNo, ReaderDtos.ReaderUpdateRequest request);

    void markLoss(String readerCardNo);

    void unlock(String readerCardNo);

    void cancel(String readerCardNo);

    void updateSelfPhone(ReaderDtos.SelfPhoneRequest request);
}
