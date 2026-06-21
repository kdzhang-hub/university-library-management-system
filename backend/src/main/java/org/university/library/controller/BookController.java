package org.university.library.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.university.library.aop.OperationLog;
import org.university.library.common.Result;
import org.university.library.dto.BookDtos;
import org.university.library.service.BookService;
import org.university.library.vo.PageVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/books")
@RequiredArgsConstructor
public class BookController {
    private final BookService bookService;

    @GetMapping
    @PreAuthorize("hasAnyAuthority('BOOK_QUERY','BOOK_MANAGE')")
    public Result<PageVO<BookDtos.BookResponse>> list(@RequestParam(defaultValue = "1") long pageNo,
                                                      @RequestParam(defaultValue = "10") long pageSize,
                                                      @RequestParam(required = false) String isbn,
                                                      @RequestParam(required = false) String title,
                                                      @RequestParam(required = false) String author,
                                                      @RequestParam(required = false) Long categoryId,
                                                      @RequestParam(required = false) Long publisherId) {
        Page<BookDtos.BookResponse> page = bookService.search(pageNo, pageSize, isbn, title, author, categoryId, publisherId);
        return Result.ok(new PageVO<>(page.getTotal(), page.getCurrent(), page.getSize(), page.getRecords()));
    }

    @GetMapping("/{isbn}")
    @PreAuthorize("hasAnyAuthority('BOOK_QUERY','BOOK_MANAGE')")
    public Result<BookDtos.BookResponse> detail(@PathVariable String isbn) {
        return Result.ok(bookService.detail(isbn));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('BOOK_MANAGE')")
    @OperationLog(type = "图书入库", summary = "新增图书")
    public Result<Void> create(@Valid @RequestBody BookDtos.BookRequest request) {
        bookService.addBook(request);
        return Result.ok();
    }

    @PutMapping("/{isbn}")
    @PreAuthorize("hasAuthority('BOOK_MANAGE')")
    @OperationLog(type = "图书入库", summary = "修改图书")
    public Result<Void> update(@PathVariable String isbn, @Valid @RequestBody BookDtos.BookUpdateRequest request) {
        bookService.updateBook(isbn, request);
        return Result.ok();
    }

    @DeleteMapping("/{isbn}")
    @PreAuthorize("hasAuthority('BOOK_MANAGE')")
    @OperationLog(type = "图书剔旧", summary = "删除图书")
    public Result<Void> delete(@PathVariable String isbn) {
        bookService.deleteBook(isbn);
        return Result.ok();
    }

    @PostMapping("/{isbn}/purchase")
    @PreAuthorize("hasAuthority('BOOK_MANAGE')")
    @OperationLog(type = "图书入库", summary = "图书增购")
    public Result<Void> purchase(@PathVariable String isbn, @Valid @RequestBody BookDtos.PurchaseRequest request) {
        bookService.purchase(isbn, request.count());
        return Result.ok();
    }

    @PostMapping("/{isbn}/dispose")
    @PreAuthorize("hasAnyAuthority('BOOK_MANAGE','DISPOSAL_MANAGE')")
    @OperationLog(type = "图书剔旧", summary = "图书剔旧/报废（在馆剔旧）")
    public Result<Void> dispose(@PathVariable String isbn, @Valid @RequestBody BookDtos.DisposeRequest request) {
        bookService.dispose(isbn, request.count(), request.reason());
        return Result.ok();
    }

    @PostMapping("/{isbn}/dispose-lost")
    @PreAuthorize("hasAnyAuthority('BOOK_MANAGE','DISPOSAL_MANAGE')")
    @OperationLog(type = "图书剔旧", summary = "借出遗失剔旧（赔偿后扣减馆藏）")
    public Result<Void> disposeLost(@PathVariable String isbn, @Valid @RequestBody BookDtos.DisposeRequest request) {
        bookService.disposeLost(isbn, request.count(), request.reason());
        return Result.ok();
    }
}
