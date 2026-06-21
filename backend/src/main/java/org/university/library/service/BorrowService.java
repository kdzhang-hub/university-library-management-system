package org.university.library.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import org.university.library.dto.BorrowDtos;
import org.university.library.entity.Borrow;

import java.time.LocalDate;

public interface BorrowService extends IService<Borrow> {
    Page<Borrow> search(long pageNo, long pageSize, BorrowDtos.BorrowQuery query);

    Long borrowBook(BorrowDtos.BorrowRequest request);

    void returnBook(Long borrowId, LocalDate returnDate);

    void renew(Long borrowId);
}
