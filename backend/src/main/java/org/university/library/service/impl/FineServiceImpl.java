package org.university.library.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.university.library.common.BizException;
import org.university.library.dto.FineDtos;
import org.university.library.entity.Fine;
import org.university.library.mapper.FineMapper;
import org.university.library.service.FineService;
import org.university.library.utils.SecurityUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Service
public class FineServiceImpl extends ServiceImpl<FineMapper, Fine> implements FineService {
    @Override
    public List<Map<String, Object>> unpaid(String readerCardNo) {
        return baseMapper.selectUnpaid(readerCardNo);
    }

    @Override
    public Page<Map<String, Object>> search(long pageNo, long pageSize, String readerCardNo, String paymentStatus) {
        // SQL 级别 COUNT + LIMIT/OFFSET 分页，避免全量数据加载到内存导致 OOM
        long total = baseMapper.countListWithBorrow(readerCardNo, paymentStatus);
        long offset = (pageNo - 1) * pageSize;
        List<Map<String, Object>> pageRows = total == 0 || offset >= total
                ? List.of()
                : baseMapper.selectListWithBorrowPaged(readerCardNo, paymentStatus, offset, pageSize);
        Page<Map<String, Object>> page = new Page<>(pageNo, pageSize);
        page.setTotal(total);
        page.setRecords(pageRows);
        return page;
    }

    @Override
    @Transactional
    public void pay(Long fineId, FineDtos.PayFineRequest request) {
        Fine fine = baseMapper.selectByIdForUpdate(fineId);
        if (fine == null) {
            throw new BizException("罚款记录不存在");
        }
        if ("已缴".equals(fine.getPaymentStatus())) {
            throw new BizException("该罚款已缴纳");
        }
        if (request.paidAmount().compareTo(fine.getFineAmount()) < 0) {
            throw new BizException("缴纳金额不能小于罚款金额");
        }
        if (baseMapper.markPaid(fineId, request.paidAmount(), LocalDate.now(), request.paymentMethod(), SecurityUtil.currentUserId()) != 1) {
            throw new BizException("罚款收缴失败，请重试");
        }
    }
}
