package org.university.library.service.impl;

import org.university.library.common.BizException;
import org.university.library.dto.BookDtos;
import org.university.library.entity.*;
import org.university.library.mapper.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("图书服务单元测试")
class BookServiceImplTest {

    @Mock private BookMapper bookMapper;
    @Mock private BorrowMapper borrowMapper;
    @Mock private DisposalMapper disposalMapper;
    @Mock private CategoryMapper categoryMapper;
    @Mock private PublisherMapper publisherMapper;
    @Mock private LocationMapper locationMapper;
    @Mock private BookPublisherMapper bookPublisherMapper;
    @Mock private BookCategoryMapper bookCategoryMapper;

    @InjectMocks
    private BookServiceImpl bookService;

    private Publisher publisher;
    private Category category;
    private Location location;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(bookService, "baseMapper", bookMapper);
        lenient().when(bookMapper.insert(any(Book.class))).thenReturn(1);
        lenient().when(bookMapper.updateById(any(Book.class))).thenReturn(1);
        lenient().when(bookMapper.purchase(anyString(), anyInt())).thenReturn(1);
        lenient().when(disposalMapper.insert(any(Disposal.class))).thenReturn(1);
        lenient().when(bookPublisherMapper.insert(any(BookPublisher.class))).thenReturn(1);
        lenient().when(bookCategoryMapper.insert(any(BookCategory.class))).thenReturn(1);
        publisher = new Publisher();
        publisher.setPublisherId(1L);
        publisher.setPublisherName("清华大学出版社");

        category = new Category();
        category.setCategoryId(1L);
        category.setCategoryName("计算机科学");

        location = new Location();
        location.setLocationId(1L);
        location.setAreaName("一楼计算机区");
        location.setShelfNo("A01");
    }

    // ======================== 新书入库 ========================

    @Nested
    @DisplayName("新书入库")
    class AddBook {
        @Test
        @DisplayName("正常入库")
        void shouldAddBookSuccessfully() {
            when(bookMapper.countByIsbn("9787302423287")).thenReturn(0);
            when(publisherMapper.selectById(1L)).thenReturn(publisher);
            when(categoryMapper.selectById(1L)).thenReturn(category);
            when(locationMapper.selectById(1L)).thenReturn(location);

            BookDtos.BookRequest req = new BookDtos.BookRequest(
                    "9787302423287", "数据库系统概论", "王珊", List.of(1L), List.of(1L),
                    new BigDecimal("59.00"), null, 5, 5, 1L);

            assertDoesNotThrow(() -> bookService.addBook(req));
        }

        @Test
        @DisplayName("ISBN 已存在，应拒绝")
        void shouldFailWhenIsbnExists() {
            when(bookMapper.countByIsbn("9787302423287")).thenReturn(1);
            BookDtos.BookRequest req = new BookDtos.BookRequest(
                    "9787302423287", "数据库系统概论", "王珊", List.of(1L), List.of(1L),
                    new BigDecimal("59.00"), null, 5, 5, 1L);
            assertThrows(BizException.class, () -> bookService.addBook(req));
        }

        @Test
        @DisplayName("可借数量大于馆藏数量，应拒绝")
        void shouldFailWhenAvailableExceedsCollection() {
            when(bookMapper.countByIsbn("9787302423287")).thenReturn(0);
            BookDtos.BookRequest req = new BookDtos.BookRequest(
                    "9787302423287", "数据库系统概论", "王珊", List.of(1L), List.of(1L),
                    new BigDecimal("59.00"), null, 3, 10, 1L); // available > collection
            assertThrows(BizException.class, () -> bookService.addBook(req));
        }

        @Test
        @DisplayName("出版社不存在，应拒绝")
        void shouldFailWhenPublisherNotFound() {
            when(bookMapper.countByIsbn("9787302423287")).thenReturn(0);
            when(publisherMapper.selectById(99L)).thenReturn(null);

            BookDtos.BookRequest req = new BookDtos.BookRequest(
                    "9787302423287", "数据库系统概论", "王珊", List.of(99L), List.of(1L),
                    new BigDecimal("59.00"), null, 5, 5, 1L);
            assertThrows(BizException.class, () -> bookService.addBook(req));
        }

        @Test
        @DisplayName("类别不存在，应拒绝")
        void shouldFailWhenCategoryNotFound() {
            when(bookMapper.countByIsbn("9787302423287")).thenReturn(0);
            when(publisherMapper.selectById(1L)).thenReturn(publisher);
            when(categoryMapper.selectById(99L)).thenReturn(null);

            BookDtos.BookRequest req = new BookDtos.BookRequest(
                    "9787302423287", "数据库系统概论", "王珊", List.of(1L), List.of(99L),
                    new BigDecimal("59.00"), null, 5, 5, 1L);
            assertThrows(BizException.class, () -> bookService.addBook(req));
        }
    }

    // ======================== 增购 ========================

    @Nested
    @DisplayName("图书增购")
    class Purchase {
        @Test
        @DisplayName("增购成功")
        void shouldPurchaseSuccessfully() {
            Book book = new Book();
            book.setIsbn("9787302423287");
            book.setBookStatus("正常");
            when(bookMapper.selectByIsbnForUpdate("9787302423287")).thenReturn(book);

            assertDoesNotThrow(() -> bookService.purchase("9787302423287", 3));
            verify(bookMapper).purchase("9787302423287", 3);
        }

        @Test
        @DisplayName("增购数量 <= 0，应拒绝")
        void shouldFailWhenCountInvalid() {
            assertThrows(BizException.class, () -> bookService.purchase("9787302423287", 0));
            assertThrows(BizException.class, () -> bookService.purchase("9787302423287", -1));
        }

        @Test
        @DisplayName("图书不存在，应拒绝")
        void shouldFailWhenBookNotFound() {
            when(bookMapper.selectByIsbnForUpdate("9787302423287")).thenReturn(null);
            assertThrows(BizException.class, () -> bookService.purchase("9787302423287", 3));
        }
    }

    // ======================== 剔旧 ========================

    @Nested
    @DisplayName("在馆剔旧")
    class Dispose {
        @Test
        @DisplayName("正常在馆剔旧")
        void shouldDisposeSuccessfully() {
            Book book = new Book();
            book.setIsbn("9787302423287");
            book.setBookStatus("正常");
            book.setCollectionCount(5);
            book.setAvailableCount(3);

            when(bookMapper.selectByIsbnForUpdate("9787302423287")).thenReturn(book);
            when(bookMapper.disposeAtomic("9787302423287", 2)).thenReturn(1);

            assertDoesNotThrow(() -> bookService.dispose("9787302423287", 2, "破损"));
            verify(disposalMapper).insert(any(Disposal.class));
        }

        @Test
        @DisplayName("报废册数超过可借册数，应拒绝")
        void shouldFailWhenCountExceedsAvailable() {
            Book book = new Book();
            book.setIsbn("9787302423287");
            book.setBookStatus("正常");
            book.setCollectionCount(5);
            book.setAvailableCount(1);

            when(bookMapper.selectByIsbnForUpdate("9787302423287")).thenReturn(book);
            assertThrows(BizException.class, () -> bookService.dispose("9787302423287", 3, "破损"));
        }

        @Test
        @DisplayName("图书已剔旧，应拒绝")
        void shouldFailWhenAlreadyDisposed() {
            Book book = new Book();
            book.setIsbn("9787302423287");
            book.setBookStatus("剔旧");

            when(bookMapper.selectByIsbnForUpdate("9787302423287")).thenReturn(book);
            assertThrows(BizException.class, () -> bookService.dispose("9787302423287", 1, "破损"));
        }
    }

    // ======================== 借出遗失剔旧 ========================

    @Nested
    @DisplayName("借出遗失剔旧")
    class DisposeLost {
        @Test
        @DisplayName("正常借出遗失剔旧")
        void shouldDisposeLostSuccessfully() {
            Book book = new Book();
            book.setIsbn("9787302423287");
            book.setBookStatus("正常");
            book.setCollectionCount(5);
            book.setAvailableCount(3); // 2 books are currently borrowed

            when(bookMapper.selectByIsbnForUpdate("9787302423287")).thenReturn(book);
            when(bookMapper.disposeLostAtomic("9787302423287", 1)).thenReturn(1);

            assertDoesNotThrow(() -> bookService.disposeLost("9787302423287", 1, "读者遗失"));
            verify(disposalMapper).insert(any(Disposal.class));
        }

        @Test
        @DisplayName("遗失剔旧数量超过已借出数量，应拒绝")
        void shouldFailWhenCountExceedsBorrowed() {
            Book book = new Book();
            book.setIsbn("9787302423287");
            book.setBookStatus("正常");
            book.setCollectionCount(5);
            book.setAvailableCount(3); // only 2 borrowed

            when(bookMapper.selectByIsbnForUpdate("9787302423287")).thenReturn(book);
            assertThrows(BizException.class, () -> bookService.disposeLost("9787302423287", 3, "读者遗失"));
        }
    }

    // ======================== 标记剔旧 ========================

    @Nested
    @DisplayName("标记剔旧（逻辑删除）")
    class MarkDisposed {
        @Test
        @DisplayName("全部已归还，可标记剔旧")
        void shouldMarkDisposedWhenAllReturned() {
            Book book = new Book();
            book.setIsbn("9787302423287");
            book.setBookStatus("正常");
            book.setCollectionCount(3);
            book.setAvailableCount(3); // all returned

            when(bookMapper.selectByIsbnForUpdate("9787302423287")).thenReturn(book);
            when(borrowMapper.selectCount(any())).thenReturn(0L);

            assertDoesNotThrow(() -> bookService.markDisposed("9787302423287"));
        }

        @Test
        @DisplayName("有未还图书，应拒绝")
        void shouldFailWhenHasActiveBorrow() {
            Book book = new Book();
            book.setIsbn("9787302423287");
            book.setBookStatus("正常");
            book.setCollectionCount(3);
            book.setAvailableCount(2); // 1 still borrowed

            when(bookMapper.selectByIsbnForUpdate("9787302423287")).thenReturn(book);
            assertThrows(BizException.class, () -> bookService.markDisposed("9787302423287"));
        }
    }
}
