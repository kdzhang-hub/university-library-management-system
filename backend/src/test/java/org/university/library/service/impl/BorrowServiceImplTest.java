package org.university.library.service.impl;

import org.university.library.common.BizException;
import org.university.library.entity.*;
import org.university.library.mapper.*;
import org.university.library.service.SysConfigService;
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
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("借阅服务单元测试")
class BorrowServiceImplTest {

    @Mock private ReaderMapper readerMapper;
    @Mock private ReaderTypeMapper readerTypeMapper;
    @Mock private BookMapper bookMapper;
    @Mock private FineMapper fineMapper;
    @Mock private BorrowMapper borrowMapper;
    @Mock private SysConfigService sysConfigService;
    @Mock private BookCategoryMapper bookCategoryMapper;

    @InjectMocks
    private BorrowServiceImpl borrowService;

    private Reader normalReader;
    private ReaderType studentType;
    private Book normalBook;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(borrowService, "baseMapper", borrowMapper);
        lenient().when(fineMapper.insert(any(Fine.class))).thenReturn(1);
        lenient().when(bookMapper.selectById(anyString())).thenAnswer(invocation -> normalBook);
        normalReader = new Reader();
        normalReader.setReaderCardNo("R20260001");
        normalReader.setReaderName("张三");
        normalReader.setReaderStatus("正常");
        normalReader.setExpireDate(LocalDate.now().plusYears(1));
        normalReader.setReaderTypeId(1L);

        studentType = new ReaderType();
        studentType.setReaderTypeId(1L);
        studentType.setTypeName("学生");
        studentType.setMaxBorrowCount(5);
        studentType.setBorrowDays(30);

        normalBook = new Book();
        normalBook.setIsbn("9787302423287");
        normalBook.setTitle("数据库系统概论");
        normalBook.setBookStatus("正常");
        normalBook.setAvailableCount(5);
        normalBook.setCollectionCount(5);

    }

    // ======================== 借书测试 ========================

    @Nested
    @DisplayName("借书 — 成功场景")
    class BorrowSuccess {
        @Test
        @DisplayName("正常借书：所有校验通过，生成借阅记录，扣减库存")
        void shouldBorrowSuccessfully() {
            when(readerMapper.selectByCardNoForUpdate("R20260001")).thenReturn(normalReader);
            when(borrowMapper.countOverdueUnreturned("R20260001")).thenReturn(0);
            when(readerMapper.countUnpaidFine("R20260001")).thenReturn(0);
            when(borrowMapper.countActiveSameBook("R20260001", "9787302423287")).thenReturn(0);
            when(readerTypeMapper.selectById(1L)).thenReturn(studentType);
            when(borrowMapper.countCurrentBorrow("R20260001")).thenReturn(0);
            when(bookMapper.selectByIsbnForUpdate("9787302423287")).thenReturn(normalBook);
            lenient().when(bookCategoryMapper.selectMaxDefaultBorrowDaysByIsbn("9787302423287")).thenReturn(30);
            when(bookMapper.decreaseAvailable("9787302423287")).thenReturn(1);
            when(borrowMapper.insert(any(Borrow.class))).thenAnswer(invocation -> {
                Borrow saved = invocation.getArgument(0);
                saved.setBorrowId(1L);
                return 1;
            });

            Long borrowId = borrowService.borrowBook(
                    new org.university.library.dto.BorrowDtos.BorrowRequest("R20260001", "9787302423287"));

            assertNotNull(borrowId);
            verify(bookMapper).decreaseAvailable("9787302423287");
        }

        @Test
        @DisplayName("Category 借阅天数大于 ReaderType 时，使用 Category 的天数")
        void shouldUseCategoryBorrowDaysWhenLonger() {
            when(readerMapper.selectByCardNoForUpdate("R20260001")).thenReturn(normalReader);
            when(borrowMapper.countOverdueUnreturned("R20260001")).thenReturn(0);
            when(readerMapper.countUnpaidFine("R20260001")).thenReturn(0);
            when(borrowMapper.countActiveSameBook("R20260001", "9787302423287")).thenReturn(0);
            when(readerTypeMapper.selectById(1L)).thenReturn(studentType);
            when(borrowMapper.countCurrentBorrow("R20260001")).thenReturn(0);
            when(bookMapper.selectByIsbnForUpdate("9787302423287")).thenReturn(normalBook);
            when(bookCategoryMapper.selectMaxDefaultBorrowDaysByIsbn("9787302423287")).thenReturn(45);
            when(bookMapper.decreaseAvailable("9787302423287")).thenReturn(1);
            when(borrowMapper.insert(any(Borrow.class))).thenAnswer(invocation -> {
                Borrow saved = invocation.getArgument(0);
                saved.setBorrowId(1L);
                return 1;
            });

            Long borrowId = borrowService.borrowBook(
                    new org.university.library.dto.BorrowDtos.BorrowRequest("R20260001", "9787302423287"));

            assertNotNull(borrowId);
        }
    }

    @Nested
    @DisplayName("借书 — 失败场景")
    class BorrowFailure {
        @Test
        @DisplayName("读者不存在")
        void shouldFailWhenReaderNotFound() {
            when(readerMapper.selectByCardNoForUpdate("R99999999")).thenReturn(null);
            assertThrows(BizException.class, () ->
                    borrowService.borrowBook(new org.university.library.dto.BorrowDtos.BorrowRequest("R99999999", "9787302423287")));
        }

        @Test
        @DisplayName("读者已挂失")
        void shouldFailWhenReaderIsLost() {
            normalReader.setReaderStatus("挂失");
            when(readerMapper.selectByCardNoForUpdate("R20260001")).thenReturn(normalReader);
            assertThrows(BizException.class, () ->
                    borrowService.borrowBook(new org.university.library.dto.BorrowDtos.BorrowRequest("R20260001", "9787302423287")));
        }

        @Test
        @DisplayName("读者证已过期")
        void shouldFailWhenCardExpired() {
            normalReader.setExpireDate(LocalDate.now().minusDays(1));
            when(readerMapper.selectByCardNoForUpdate("R20260001")).thenReturn(normalReader);
            assertThrows(BizException.class, () ->
                    borrowService.borrowBook(new org.university.library.dto.BorrowDtos.BorrowRequest("R20260001", "9787302423287")));
        }

        @Test
        @DisplayName("有超期未还图书")
        void shouldFailWhenHasOverdue() {
            when(readerMapper.selectByCardNoForUpdate("R20260001")).thenReturn(normalReader);
            when(borrowMapper.countOverdueUnreturned("R20260001")).thenReturn(1);
            assertThrows(BizException.class, () ->
                    borrowService.borrowBook(new org.university.library.dto.BorrowDtos.BorrowRequest("R20260001", "9787302423287")));
        }

        @Test
        @DisplayName("有未缴罚款")
        void shouldFailWhenHasUnpaidFine() {
            when(readerMapper.selectByCardNoForUpdate("R20260001")).thenReturn(normalReader);
            when(borrowMapper.countOverdueUnreturned("R20260001")).thenReturn(0);
            when(readerMapper.countUnpaidFine("R20260001")).thenReturn(1);
            assertThrows(BizException.class, () ->
                    borrowService.borrowBook(new org.university.library.dto.BorrowDtos.BorrowRequest("R20260001", "9787302423287")));
        }

        @Test
        @DisplayName("达到借阅上限")
        void shouldFailWhenAtLimit() {
            when(readerMapper.selectByCardNoForUpdate("R20260001")).thenReturn(normalReader);
            when(borrowMapper.countOverdueUnreturned("R20260001")).thenReturn(0);
            when(readerMapper.countUnpaidFine("R20260001")).thenReturn(0);
            when(borrowMapper.countActiveSameBook("R20260001", "9787302423287")).thenReturn(0);
            when(readerTypeMapper.selectById(1L)).thenReturn(studentType);
            when(borrowMapper.countCurrentBorrow("R20260001")).thenReturn(5); // equals max
            assertThrows(BizException.class, () ->
                    borrowService.borrowBook(new org.university.library.dto.BorrowDtos.BorrowRequest("R20260001", "9787302423287")));
        }

        @Test
        @DisplayName("图书库存不足")
        void shouldFailWhenNoStock() {
            normalBook.setAvailableCount(0);
            setUpMocksForBorrow();
            assertThrows(BizException.class, () ->
                    borrowService.borrowBook(new org.university.library.dto.BorrowDtos.BorrowRequest("R20260001", "9787302423287")));
        }

        @Test
        @DisplayName("重复借阅同一 ISBN 且未归还")
        void shouldFailWhenDuplicateBorrow() {
            when(readerMapper.selectByCardNoForUpdate("R20260001")).thenReturn(normalReader);
            when(borrowMapper.countOverdueUnreturned("R20260001")).thenReturn(0);
            when(readerMapper.countUnpaidFine("R20260001")).thenReturn(0);
            when(borrowMapper.countActiveSameBook("R20260001", "9787302423287")).thenReturn(1);
            assertThrows(BizException.class, () ->
                    borrowService.borrowBook(new org.university.library.dto.BorrowDtos.BorrowRequest("R20260001", "9787302423287")));
        }

        private void setUpMocksForBorrow() {
            when(readerMapper.selectByCardNoForUpdate("R20260001")).thenReturn(normalReader);
            when(borrowMapper.countOverdueUnreturned("R20260001")).thenReturn(0);
            when(readerMapper.countUnpaidFine("R20260001")).thenReturn(0);
            when(borrowMapper.countActiveSameBook("R20260001", "9787302423287")).thenReturn(0);
            when(readerTypeMapper.selectById(1L)).thenReturn(studentType);
            when(borrowMapper.countCurrentBorrow("R20260001")).thenReturn(1);
            when(bookMapper.selectByIsbnForUpdate("9787302423287")).thenReturn(normalBook);
            lenient().when(bookCategoryMapper.selectMaxDefaultBorrowDaysByIsbn("9787302423287")).thenReturn(30);
        }
    }

    // ======================== 还书测试 ========================

    @Nested
    @DisplayName("还书测试")
    class ReturnBook {
        @Test
        @DisplayName("正常还书，无逾期")
        void shouldReturnOnTime() {
            Borrow borrow = createBorrow(1L, "R20260001", "9787302423287",
                    LocalDate.now().minusDays(5), LocalDate.now().plusDays(25));
            when(borrowMapper.selectByIdForUpdate(1L)).thenReturn(borrow);
            when(bookMapper.selectByIsbnForUpdate("9787302423287")).thenReturn(normalBook);
            when(borrowMapper.markReturned(eq(1L), any())).thenReturn(1);
            when(bookMapper.increaseAvailable("9787302423287")).thenReturn(1);

            assertDoesNotThrow(() -> borrowService.returnBook(1L, LocalDate.now()));
            verify(fineMapper, never()).insert(any(Fine.class));
        }

        @Test
        @DisplayName("逾期还书，自动生成罚款")
        void shouldGenerateFineWhenOverdue() {
            Borrow borrow = createBorrow(2L, "R20260001", "9787302423287",
                    LocalDate.now().minusDays(40), LocalDate.now().minusDays(10));
            when(borrowMapper.selectByIdForUpdate(2L)).thenReturn(borrow);
            when(bookMapper.selectByIsbnForUpdate("9787302423287")).thenReturn(normalBook);
            when(borrowMapper.markReturned(eq(2L), any())).thenReturn(1);
            when(bookMapper.increaseAvailable("9787302423287")).thenReturn(1);
            when(sysConfigService.decimalValue(eq("daily_fine_rate"), any())).thenReturn(new BigDecimal("0.10"));

            assertDoesNotThrow(() -> borrowService.returnBook(2L, LocalDate.now()));
            verify(fineMapper).insert(any(Fine.class));
        }

        @Test
        @DisplayName("重复还书被拦截")
        void shouldFailOnDuplicateReturn() {
            Borrow borrow = createBorrow(3L, "R20260001", "9787302423287",
                    LocalDate.now().minusDays(10), LocalDate.now().plusDays(20));
            borrow.setBorrowStatus("已归还"); // already returned
            when(borrowMapper.selectByIdForUpdate(3L)).thenReturn(borrow);

            assertThrows(BizException.class, () -> borrowService.returnBook(3L, null));
        }

        @Test
        @DisplayName("还书日期不能早于借阅日期")
        void shouldFailWhenReturnBeforeBorrow() {
            Borrow borrow = createBorrow(4L, "R20260001", "9787302423287",
                    LocalDate.now(), LocalDate.now().plusDays(30));
            when(borrowMapper.selectByIdForUpdate(4L)).thenReturn(borrow);

            assertThrows(BizException.class, () ->
                    borrowService.returnBook(4L, LocalDate.now().minusDays(1)));
        }

        private Borrow createBorrow(Long id, String readerCardNo, String isbn,
                                     LocalDate borrowDate, LocalDate dueDate) {
            Borrow b = new Borrow();
            b.setBorrowId(id);
            b.setReaderCardNo(readerCardNo);
            b.setIsbn(isbn);
            b.setBorrowDate(borrowDate);
            b.setDueDate(dueDate);
            b.setRenewCount(0);
            b.setBorrowStatus("借出");
            return b;
        }
    }

    // ======================== 续借测试 ========================

    @Nested
    @DisplayName("续借测试")
    class Renew {
        @Test
        @DisplayName("正常续借成功")
        void shouldRenewSuccessfully() {
            Borrow borrow = new Borrow();
            borrow.setBorrowId(1L);
            borrow.setReaderCardNo("R20260001");
            borrow.setIsbn("9787302423287");
            borrow.setBorrowStatus("借出");
            borrow.setDueDate(LocalDate.now().plusDays(5));
            borrow.setRenewCount(0);

            when(borrowMapper.selectByIdForUpdate(1L)).thenReturn(borrow);
            when(readerMapper.selectByCardNoForUpdate("R20260001")).thenReturn(normalReader);
            when(readerMapper.countUnpaidFine("R20260001")).thenReturn(0);
            when(readerTypeMapper.selectById(1L)).thenReturn(studentType);
            when(borrowMapper.renew(1L, 30)).thenReturn(1);

            assertDoesNotThrow(() -> borrowService.renew(1L));
        }

        @Test
        @DisplayName("已归还不能续借")
        void shouldFailWhenAlreadyReturned() {
            Borrow borrow = new Borrow();
            borrow.setBorrowId(1L);
            borrow.setBorrowStatus("已归还");

            when(borrowMapper.selectByIdForUpdate(1L)).thenReturn(borrow);
            assertThrows(BizException.class, () -> borrowService.renew(1L));
        }

        @Test
        @DisplayName("已超期不能续借")
        void shouldFailWhenOverdue() {
            Borrow borrow = new Borrow();
            borrow.setBorrowId(1L);
            borrow.setBorrowStatus("借出");
            borrow.setDueDate(LocalDate.now().minusDays(1));
            borrow.setRenewCount(0);

            when(borrowMapper.selectByIdForUpdate(1L)).thenReturn(borrow);
            assertThrows(BizException.class, () -> borrowService.renew(1L));
        }

        @Test
        @DisplayName("已续借过不能再次续借")
        void shouldFailWhenAlreadyRenewed() {
            Borrow borrow = new Borrow();
            borrow.setBorrowId(1L);
            borrow.setBorrowStatus("借出");
            borrow.setDueDate(LocalDate.now().plusDays(5));
            borrow.setRenewCount(1);

            when(borrowMapper.selectByIdForUpdate(1L)).thenReturn(borrow);
            assertThrows(BizException.class, () -> borrowService.renew(1L));
        }

        @Test
        @DisplayName("续借后超过读者证有效期，应被拦截")
        void shouldFailWhenNewDueDateExceedsExpiry() {
            normalReader.setExpireDate(LocalDate.now().plusDays(10)); // only 10 days left
            Borrow borrow = new Borrow();
            borrow.setBorrowId(1L);
            borrow.setReaderCardNo("R20260001");
            borrow.setIsbn("9787302423287");
            borrow.setBorrowStatus("借出");
            borrow.setDueDate(LocalDate.now().plusDays(5));
            borrow.setRenewCount(0);

            when(borrowMapper.selectByIdForUpdate(1L)).thenReturn(borrow);
            when(readerMapper.selectByCardNoForUpdate("R20260001")).thenReturn(normalReader);
            when(readerMapper.countUnpaidFine("R20260001")).thenReturn(0);
            when(readerTypeMapper.selectById(1L)).thenReturn(studentType); // 30 days, would exceed expiry

            assertThrows(BizException.class, () -> borrowService.renew(1L));
        }
    }
}
