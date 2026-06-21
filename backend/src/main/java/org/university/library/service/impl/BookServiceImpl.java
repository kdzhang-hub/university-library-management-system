package org.university.library.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.university.library.common.BizException;
import org.university.library.dto.BookDtos;
import org.university.library.entity.Book;
import org.university.library.entity.BookCategory;
import org.university.library.entity.BookPublisher;
import org.university.library.entity.Borrow;
import org.university.library.entity.Disposal;
import org.university.library.mapper.BookCategoryMapper;
import org.university.library.mapper.BookMapper;
import org.university.library.mapper.BookPublisherMapper;
import org.university.library.mapper.BorrowMapper;
import org.university.library.mapper.CategoryMapper;
import org.university.library.mapper.DisposalMapper;
import org.university.library.mapper.LocationMapper;
import org.university.library.mapper.PublisherMapper;
import org.university.library.service.BookService;
import org.university.library.utils.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class BookServiceImpl extends ServiceImpl<BookMapper, Book> implements BookService {
    private final BorrowMapper borrowMapper;
    private final DisposalMapper disposalMapper;
    private final CategoryMapper categoryMapper;
    private final PublisherMapper publisherMapper;
    private final LocationMapper locationMapper;
    private final BookPublisherMapper bookPublisherMapper;
    private final BookCategoryMapper bookCategoryMapper;

    @Override
    public Page<BookDtos.BookResponse> search(long pageNo, long pageSize, String isbn, String title, String author, Long categoryId, Long publisherId) {
        LambdaQueryWrapper<Book> wrapper = new LambdaQueryWrapper<Book>()
                .ne(Book::getBookStatus, "剔旧")  // 默认隐藏已剔旧图书
                .eq(StringUtils.hasText(isbn), Book::getIsbn, isbn)
                .like(StringUtils.hasText(title), Book::getTitle, title)
                .like(StringUtils.hasText(author), Book::getAuthor, author)
                .inSql(categoryId != null, Book::getIsbn,
                        categoryId == null ? "" : "SELECT isbn FROM book_category WHERE category_id = " + categoryId)
                .inSql(publisherId != null, Book::getIsbn,
                        publisherId == null ? "" : "SELECT isbn FROM book_publisher WHERE publisher_id = " + publisherId)
                .orderByDesc(Book::getCreatedAt);
        Page<Book> bookPage = page(new Page<>(pageNo, pageSize), wrapper);
        Page<BookDtos.BookResponse> result = new Page<>(bookPage.getCurrent(), bookPage.getSize(), bookPage.getTotal());
        result.setRecords(bookPage.getRecords().stream().map(this::toResponse).toList());
        return result;
    }

    @Override
    public BookDtos.BookResponse detail(String isbn) {
        Book book = getById(isbn);
        if (book == null) {
            throw new BizException("图书不存在");
        }
        return toResponse(book);
    }

    @Override
    @Transactional
    public void addBook(BookDtos.BookRequest request) {
        if (baseMapper.countByIsbn(request.isbn()) > 0) {
            throw new BizException("ISBN " + request.isbn() + " 已存在，不能重复入库；如需增加馆藏数量请使用增购功能");
        }
        if (request.availableCount() > request.collectionCount()) {
            throw new BizException("可借数量不能大于馆藏数量");
        }
        validatePublishers(request.publisherIds());
        validateCategories(request.categoryIds());
        if (locationMapper.selectById(request.locationId()) == null) {
            throw new BizException("书架位置不存在，请先创建位置");
        }
        Book book = new Book();
        book.setIsbn(request.isbn());
        book.setTitle(request.title());
        book.setAuthor(request.author());
        book.setPrice(request.price());
        book.setPublishDate(request.publishDate());
        book.setCollectionCount(request.collectionCount());
        book.setAvailableCount(request.availableCount());
        book.setLocationId(request.locationId());
        book.setBookStatus("正常");
        if (!save(book)) {
            throw new BizException("图书基础信息保存失败");
        }
        saveRelations(book.getIsbn(), request.publisherIds(), request.categoryIds());
    }

    @Override
    @Transactional
    public void updateBook(String isbn, BookDtos.BookUpdateRequest request) {
        Book current = getById(isbn);
        if (current == null) {
            throw new BizException("图书不存在");
        }
        if (request.availableCount() > request.collectionCount()) {
            throw new BizException("可借数量不能大于馆藏数量");
        }
        int currentBorrowed = current.getCollectionCount() - current.getAvailableCount();
        if (request.collectionCount() - request.availableCount() != currentBorrowed) {
            throw new BizException("修改馆藏/可借数量会破坏当前借出数量，请使用增购、还书或剔旧接口调整库存");
        }
        validatePublishers(request.publisherIds());
        validateCategories(request.categoryIds());
        if (locationMapper.selectById(request.locationId()) == null) {
            throw new BizException("书架位置不存在，请先创建位置");
        }

        Book book = new Book();
        book.setIsbn(isbn);
        book.setTitle(request.title());
        book.setAuthor(request.author());
        book.setPrice(request.price());
        book.setPublishDate(request.publishDate());
        book.setCollectionCount(request.collectionCount());
        book.setAvailableCount(request.availableCount());
        book.setLocationId(request.locationId());
        if (!updateById(book)) {
            throw new BizException("图书信息更新失败，请刷新后重试");
        }
        replaceRelations(isbn, request.publisherIds(), request.categoryIds());
    }

    /**
     * 将图书标记为剔旧（逻辑删除），不做物理删除以保护历史借阅记录。
     * 仅当所有副本已归还且无未还借阅记录时允许操作。
     */
    @Override
    @Transactional
    public void markDisposed(String isbn) {
        Book book = baseMapper.selectByIsbnForUpdate(isbn);
        if (book == null) {
            throw new BizException("图书不存在");
        }
        if (!book.getCollectionCount().equals(book.getAvailableCount())) {
            throw new BizException("全部副本归还后才能标记为剔旧");
        }
        Long active = borrowMapper.selectCount(new LambdaQueryWrapper<Borrow>()
                .eq(Borrow::getIsbn, isbn)
                .eq(Borrow::getBorrowStatus, "借出"));
        if (active > 0) {
            throw new BizException("删除图书失败：存在未还借阅记录");
        }
        book.setBookStatus("剔旧");
        if (!updateById(book)) {
            throw new BizException("图书信息更新失败，请刷新后重试");
        }
    }

    /**
     * @deprecated 使用 {@link #markDisposed(String)} 代替，方法名更准确地描述"逻辑标记剔旧"语义。
     * 保留此方法以兼容旧接口路径 DELETE /api/books/{isbn}。
     */
    @Override
    @Transactional
    @Deprecated
    public void deleteBook(String isbn) {
        markDisposed(isbn);
    }

    @Override
    @Transactional
    public void purchase(String isbn, Integer count) {
        Book book = baseMapper.selectByIsbnForUpdate(isbn);
        if (book == null) {
            throw new BizException("图书不存在");
        }
        if (count == null || count <= 0) {
            throw new BizException("增购数量必须大于 0");
        }
        if (baseMapper.purchase(isbn, count) != 1) {
            throw new BizException("图书增购失败，请刷新后重试");
        }
    }

    @Override
    @Transactional
    public void dispose(String isbn, Integer count, String reason) {
        Book book = baseMapper.selectByIsbnForUpdate(isbn);
        if (book == null) {
            throw new BizException("图书不存在");
        }
        if (!"正常".equals(book.getBookStatus())) {
            throw new BizException("图书状态不是正常，不能剔旧");
        }
        if (count == null || count <= 0) {
            throw new BizException("报废册数必须大于 0");
        }
        if (count > book.getAvailableCount()) {
            throw new BizException("报废册数不能超过当前可借册数");
        }

        // 原子 SQL 更新库存，防止并发剔旧导致计数错误
        if (baseMapper.disposeAtomic(isbn, count) != 1) {
            throw new BizException("剔旧失败：库存不足或图书状态已变更，请刷新后重试");
        }

        Disposal disposal = new Disposal();
        disposal.setIsbn(isbn);
        disposal.setDisposalCount(count);
        disposal.setDisposalReason(reason);
        disposal.setOperatorUserId(SecurityUtil.currentUserId());
        disposal.setDisposalDate(LocalDate.now());
        if (disposalMapper.insert(disposal) != 1) {
            throw new BizException("剔旧报废记录写入失败，操作已回滚");
        }
    }

    /**
     * 借出遗失剔旧：图书在读者手中遗失，赔偿完成后仅扣减馆藏总册数。
     * 与在馆剔旧的区别：不扣减可借数量（借书时已扣减过，此处避免重复扣减）。
     */
    @Override
    @Transactional
    public void disposeLost(String isbn, Integer count, String reason) {
        Book book = baseMapper.selectByIsbnForUpdate(isbn);
        if (book == null) {
            throw new BizException("图书不存在");
        }
        if (!"正常".equals(book.getBookStatus())) {
            throw new BizException("图书状态不是正常，不能剔旧");
        }
        if (count == null || count <= 0) {
            throw new BizException("报废册数必须大于 0");
        }
        if (count > book.getCollectionCount()) {
            throw new BizException("报废册数不能超过馆藏总册数");
        }
        // 借出遗失场景：可用 count 应 <= 已借出数量（即总册数 - 可借数量）
        int borrowedCount = book.getCollectionCount() - book.getAvailableCount();
        if (count > borrowedCount) {
            throw new BizException("借出遗失剔旧失败：可报废册数(" + count + ")超过当前已借出数量(" + borrowedCount + ")，请使用在馆剔旧处理可借库存");
        }

        // 原子 SQL：仅扣减 collection_count，不扣 available_count（借书时已扣）
        if (baseMapper.disposeLostAtomic(isbn, count) != 1) {
            throw new BizException("剔旧失败：库存不足或图书状态已变更，请刷新后重试");
        }

        Disposal disposal = new Disposal();
        disposal.setIsbn(isbn);
        disposal.setDisposalCount(count);
        disposal.setDisposalReason(reason == null ? "借出遗失" : "借出遗失：" + reason);
        disposal.setOperatorUserId(SecurityUtil.currentUserId());
        disposal.setDisposalDate(LocalDate.now());
        if (disposalMapper.insert(disposal) != 1) {
            throw new BizException("剔旧报废记录写入失败，操作已回滚");
        }
    }

    private void validatePublishers(List<Long> publisherIds) {
        if (publisherIds == null || publisherIds.isEmpty()) {
            throw new BizException("请至少选择一个出版社");
        }
        for (Long publisherId : publisherIds.stream().distinct().toList()) {
            if (publisherId == null || publisherMapper.selectById(publisherId) == null) {
                throw new BizException("出版社不存在，请先创建出版社");
            }
        }
    }

    private void validateCategories(List<Long> categoryIds) {
        if (categoryIds == null || categoryIds.isEmpty()) {
            throw new BizException("请至少选择一个图书类别");
        }
        for (Long categoryId : categoryIds.stream().distinct().toList()) {
            if (categoryId == null || categoryMapper.selectById(categoryId) == null) {
                throw new BizException("图书类别不存在，请先创建类别");
            }
        }
    }

    private void replaceRelations(String isbn, List<Long> publisherIds, List<Long> categoryIds) {
        bookPublisherMapper.deleteByIsbn(isbn);
        bookCategoryMapper.deleteByIsbn(isbn);
        saveRelations(isbn, publisherIds, categoryIds);
    }

    private void saveRelations(String isbn, List<Long> publisherIds, List<Long> categoryIds) {
        publisherIds.stream().distinct().forEach(publisherId -> {
            BookPublisher relation = new BookPublisher();
            relation.setIsbn(isbn);
            relation.setPublisherId(publisherId);
            if (bookPublisherMapper.insert(relation) != 1) {
                throw new BizException("图书出版社关联保存失败");
            }
        });
        categoryIds.stream().distinct().forEach(categoryId -> {
            BookCategory relation = new BookCategory();
            relation.setIsbn(isbn);
            relation.setCategoryId(categoryId);
            if (bookCategoryMapper.insert(relation) != 1) {
                throw new BizException("图书类别关联保存失败");
            }
        });
    }

    private BookDtos.BookResponse toResponse(Book book) {
        List<Long> publisherIds = bookPublisherMapper.selectPublisherIdsByIsbn(book.getIsbn());
        List<String> publisherNames = bookPublisherMapper.selectPublisherNamesByIsbn(book.getIsbn());
        List<Long> categoryIds = bookCategoryMapper.selectCategoryIdsByIsbn(book.getIsbn());
        List<String> categoryNames = bookCategoryMapper.selectCategoryNamesByIsbn(book.getIsbn());
        return new BookDtos.BookResponse(
                book.getIsbn(),
                book.getTitle(),
                book.getAuthor(),
                publisherIds,
                publisherNames,
                categoryIds,
                categoryNames,
                book.getPrice(),
                book.getPublishDate(),
                book.getCollectionCount(),
                book.getAvailableCount(),
                book.getLocationId(),
                book.getBookStatus(),
                book.getCreatedAt(),
                book.getUpdatedAt()
        );
    }
}
