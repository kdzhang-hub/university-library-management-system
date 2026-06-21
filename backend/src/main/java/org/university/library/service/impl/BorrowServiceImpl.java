package org.university.library.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.university.library.common.BizException;
import org.university.library.dto.BorrowDtos;
import org.university.library.entity.*;
import org.university.library.mapper.*;
import org.university.library.service.BorrowService;
import org.university.library.service.SysConfigService;
import org.university.library.utils.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneId;

@Service
@RequiredArgsConstructor
public class BorrowServiceImpl extends ServiceImpl<BorrowMapper, Borrow> implements BorrowService {
    private final ReaderMapper readerMapper;
    private final ReaderTypeMapper readerTypeMapper;
    private final BookMapper bookMapper;
    private final FineMapper fineMapper;
    private final SysConfigService sysConfigService;
    private final BookCategoryMapper bookCategoryMapper;

    @Override
    public Page<Borrow> search(long pageNo, long pageSize, BorrowDtos.BorrowQuery query) {
        LambdaQueryWrapper<Borrow> wrapper = new LambdaQueryWrapper<Borrow>()
                .eq(StringUtils.hasText(query.readerCardNo()), Borrow::getReaderCardNo, query.readerCardNo())
                .eq(StringUtils.hasText(query.isbn()), Borrow::getIsbn, query.isbn())
                .eq(StringUtils.hasText(query.status()), Borrow::getBorrowStatus, query.status())
                .ge(query.startDate() != null, Borrow::getBorrowDate, query.startDate())
                .le(query.endDate() != null, Borrow::getBorrowDate, query.endDate())
                .orderByDesc(Borrow::getBorrowDate)
                .orderByDesc(Borrow::getBorrowId);
        return page(new Page<>(pageNo, pageSize), wrapper);
    }

    @Override
    @Transactional
    public Long borrowBook(BorrowDtos.BorrowRequest request) {
        Reader reader = readerMapper.selectByCardNoForUpdate(request.readerCardNo());
        if (reader == null) {
            throw new BizException("读者不存在");
        }
        if (!"正常".equals(reader.getReaderStatus())) {
            throw new BizException("读者状态必须为正常");
        }
        if (reader.getExpireDate().isBefore(today())) {
            throw new BizException("读者证已过期");
        }
        if (baseMapper.countOverdueUnreturned(reader.getReaderCardNo()) > 0) {
            throw new BizException("读者存在超期未还图书");
        }
        if (readerMapper.countUnpaidFine(reader.getReaderCardNo()) > 0) {
            throw new BizException("读者存在未缴罚款");
        }
        if (baseMapper.countActiveSameBook(reader.getReaderCardNo(), request.isbn()) > 0) {
            throw new BizException("该读者当前已借阅同一 ISBN 且未归还");
        }

        ReaderType type = readerTypeMapper.selectById(reader.getReaderTypeId());
        if (type == null) {
            throw new BizException("读者类型不存在");
        }
        if (baseMapper.countCurrentBorrow(reader.getReaderCardNo()) >= type.getMaxBorrowCount()) {
            throw new BizException("当前借书数量已达到借阅上限");
        }

        Book book = bookMapper.selectByIsbnForUpdate(request.isbn());
        if (book == null) {
            throw new BizException("图书不存在");
        }
        if (!"正常".equals(book.getBookStatus())) {
            throw new BizException("图书状态不是正常");
        }
        if (book.getAvailableCount() <= 0) {
            throw new BizException("图书可借数量不足");
        }

        // 计算借阅天数：取读者类型借阅天数与图书关联类别默认借阅天数中的较大值
        int borrowDays = type.getBorrowDays();
        Integer categoryBorrowDays = bookCategoryMapper.selectMaxDefaultBorrowDaysByIsbn(book.getIsbn());
        if (categoryBorrowDays != null && categoryBorrowDays > borrowDays) {
            borrowDays = categoryBorrowDays;
        }

        // 先扣库存，再创建借阅记录。
        // 悲观锁已持有 book 行锁，若库存不足 decreaseAvailable 返回 0，事务回滚不会产生孤儿记录。
        if (bookMapper.decreaseAvailable(book.getIsbn()) != 1) {
            throw new BizException("库存更新失败，请重试");
        }

        Borrow borrow = new Borrow();
        borrow.setReaderCardNo(reader.getReaderCardNo());
        borrow.setIsbn(book.getIsbn());
        borrow.setBorrowDate(today());
        borrow.setDueDate(today().plusDays(borrowDays));
        borrow.setRenewCount(0);
        borrow.setBorrowStatus("借出");
        if (baseMapper.insert(borrow) != 1) {
            throw new BizException("借阅记录写入失败，请重试");
        }

        return borrow.getBorrowId();
    }

    @Override
    @Transactional
    public void returnBook(Long borrowId, LocalDate returnDate) {
        LocalDate actualReturnDate = returnDate == null ? today() : returnDate;
        Borrow borrow = baseMapper.selectByIdForUpdate(borrowId);
        if (borrow == null) {
            throw new BizException("借阅记录不存在");
        }
        if (!"借出".equals(borrow.getBorrowStatus())) {
            throw new BizException("不允许重复还书");
        }
        if (actualReturnDate.isBefore(borrow.getBorrowDate())) {
            throw new BizException("实际归还日期不能早于借阅日期");
        }

        Book book = bookMapper.selectByIsbnForUpdate(borrow.getIsbn());
        if (book == null) {
            throw new BizException("图书不存在");
        }
        // 图书已被剔旧时仍允许归还——还书后 available_count 会增加，但 collection_count 已扣减，
        // 所以只恢复可借数量即可，不再抛异常阻止还书
        if (baseMapper.markReturned(borrowId, actualReturnDate) != 1) {
            throw new BizException("还书失败，请重试");
        }
        if (bookMapper.increaseAvailable(book.getIsbn()) != 1) {
            throw new BizException("库存恢复失败，请检查馆藏数据");
        }

        int overdueDays = Math.max(0, (int) (actualReturnDate.toEpochDay() - borrow.getDueDate().toEpochDay()));
        if (overdueDays > 0) {
            BigDecimal rate = sysConfigService.decimalValue("daily_fine_rate", new BigDecimal("0.10"));
            Fine fine = new Fine();
            fine.setBorrowId(borrowId);
            fine.setOverdueDays(overdueDays);
            fine.setFineAmount(rate.multiply(BigDecimal.valueOf(overdueDays)).setScale(2, RoundingMode.HALF_UP));
            fine.setPaidAmount(BigDecimal.ZERO);
            fine.setPaymentStatus("未缴");
            if (fineMapper.insert(fine) != 1) {
                throw new BizException("罚款记录写入失败，还书操作已回滚");
            }
        }
    }

    @Override
    @Transactional
    public void renew(Long borrowId) {
        Borrow borrow = baseMapper.selectByIdForUpdate(borrowId);
        if (borrow == null) {
            throw new BizException("借阅记录不存在");
        }
        if (SecurityUtil.hasRoleName("读者")
                && !borrow.getReaderCardNo().equals(SecurityUtil.currentReaderCardNo())) {
            throw new BizException(403, "读者只能续借自己的借阅记录");
        }
        if (!"借出".equals(borrow.getBorrowStatus())) {
            throw new BizException("已归还图书不能续借");
        }
        if (borrow.getDueDate().isBefore(today())) {
            throw new BizException("已超期图书不能续借");
        }
        if (borrow.getRenewCount() != null && borrow.getRenewCount() > 0) {
            throw new BizException("该借阅记录已续借过");
        }
        Reader reader = readerMapper.selectByCardNoForUpdate(borrow.getReaderCardNo());
        if (reader == null || !"正常".equals(reader.getReaderStatus())) {
            throw new BizException("读者状态必须为正常");
        }
        if (readerMapper.countUnpaidFine(reader.getReaderCardNo()) > 0) {
            throw new BizException("读者存在未缴罚款");
        }
        // 检查图书是否已被剔旧，与数据库存储过程逻辑对齐
        Book renewedBook = bookMapper.selectById(borrow.getIsbn());
        if (renewedBook == null) {
            throw new BizException("续借失败：图书不存在");
        }
        if ("剔旧".equals(renewedBook.getBookStatus())) {
            throw new BizException("续借失败：该图书已剔旧，无法续借");
        }
        ReaderType type = readerTypeMapper.selectById(reader.getReaderTypeId());
        if (type == null) {
            throw new BizException("读者类型不存在");
        }
        // 校验续借后的应还日期不超过读者证有效期
        LocalDate newDueDate = borrow.getDueDate().plusDays(type.getBorrowDays());
        if (newDueDate.isAfter(reader.getExpireDate())) {
            throw new BizException("续借失败：续借后的应还日期（" + newDueDate + "）超过读者证有效期（" + reader.getExpireDate() + "）");
        }
        if (baseMapper.renew(borrowId, type.getBorrowDays()) != 1) {
            throw new BizException("续借失败，请重试");
        }
    }

    /** 统一获取上海时区当前日期，与 MySQL 时区设置保持一致 */
    private static LocalDate today() {
        return LocalDate.now(ZoneId.of("Asia/Shanghai"));
    }
}
