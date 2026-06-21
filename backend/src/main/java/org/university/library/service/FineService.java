package org.university.library.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import org.university.library.dto.FineDtos;
import org.university.library.entity.Fine;

import java.util.List;
import java.util.Map;

public interface FineService extends IService<Fine> {
    List<Map<String, Object>> unpaid(String readerCardNo);

    /** 罚款全量分页查询，支持按读者证号、缴纳状态筛选 */
    Page<Map<String, Object>> search(long pageNo, long pageSize, String readerCardNo, String paymentStatus);

    void pay(Long fineId, FineDtos.PayFineRequest request);
}
