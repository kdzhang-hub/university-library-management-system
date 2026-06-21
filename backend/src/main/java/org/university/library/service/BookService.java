package org.university.library.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import org.university.library.dto.BookDtos;
import org.university.library.entity.Book;

public interface BookService extends IService<Book> {
    Page<BookDtos.BookResponse> search(long pageNo, long pageSize, String isbn, String title, String author, Long categoryId, Long publisherId);

    BookDtos.BookResponse detail(String isbn);

    void addBook(BookDtos.BookRequest request);

    void updateBook(String isbn, BookDtos.BookUpdateRequest request);

    void deleteBook(String isbn);

    /** 将图书标记为剔旧（逻辑删除），不做物理删除以保护历史借阅记录 */
    void markDisposed(String isbn);

    void purchase(String isbn, Integer count);

    /** 在馆剔旧：从可借库存中剔旧，同时扣减馆藏数量和可借数量 */
    void dispose(String isbn, Integer count, String reason);

    /**
     * 借出遗失剔旧：图书在读者手中遗失，赔偿后扣减馆藏数量（不扣可借数量，已随借书扣减过）。
     * 适用于"读者借出后遗失→赔偿→图书下架"场景。
     */
    void disposeLost(String isbn, Integer count, String reason);
}
