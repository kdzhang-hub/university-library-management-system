package org.university.library.service.impl;

import org.university.library.common.BizException;
import org.university.library.dto.FineDtos;
import org.university.library.entity.Fine;
import org.university.library.mapper.FineMapper;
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
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("罚款服务单元测试")
class FineServiceImplTest {
    @org.junit.jupiter.api.BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(fineService, "baseMapper", fineMapper);
    }


    @Mock private FineMapper fineMapper;

    @InjectMocks
    private FineServiceImpl fineService;

    @Nested
    @DisplayName("罚款收缴")
    class Pay {
        @Test
        @DisplayName("正常收缴成功")
        void shouldPaySuccessfully() {
            Fine fine = new Fine();
            fine.setFineId(1L);
            fine.setFineAmount(new BigDecimal("3.50"));
            fine.setPaymentStatus("未缴");

            when(fineMapper.selectByIdForUpdate(1L)).thenReturn(fine);
            when(fineMapper.markPaid(eq(1L), any(), any(), any(), any())).thenReturn(1);

            FineDtos.PayFineRequest req = new FineDtos.PayFineRequest(
                    new BigDecimal("3.50"), "现金");
            assertDoesNotThrow(() -> fineService.pay(1L, req));
        }

        @Test
        @DisplayName("罚款记录不存在")
        void shouldFailWhenFineNotFound() {
            when(fineMapper.selectByIdForUpdate(999L)).thenReturn(null);
            FineDtos.PayFineRequest req = new FineDtos.PayFineRequest(
                    new BigDecimal("10.00"), "校园卡");
            assertThrows(BizException.class, () -> fineService.pay(999L, req));
        }

        @Test
        @DisplayName("重复收缴 — 已缴罚款不能再次收缴")
        void shouldFailWhenAlreadyPaid() {
            Fine fine = new Fine();
            fine.setFineId(1L);
            fine.setFineAmount(new BigDecimal("3.50"));
            fine.setPaymentStatus("已缴");

            when(fineMapper.selectByIdForUpdate(1L)).thenReturn(fine);
            FineDtos.PayFineRequest req = new FineDtos.PayFineRequest(
                    new BigDecimal("3.50"), "现金");
            assertThrows(BizException.class, () -> fineService.pay(1L, req));
        }

        @Test
        @DisplayName("缴纳金额不足")
        void shouldFailWhenAmountInsufficient() {
            Fine fine = new Fine();
            fine.setFineId(1L);
            fine.setFineAmount(new BigDecimal("10.00"));
            fine.setPaymentStatus("未缴");

            when(fineMapper.selectByIdForUpdate(1L)).thenReturn(fine);
            FineDtos.PayFineRequest req = new FineDtos.PayFineRequest(
                    new BigDecimal("5.00"), "现金"); // less than 10.00
            assertThrows(BizException.class, () -> fineService.pay(1L, req));
        }

        @Test
        @DisplayName("缴纳金额等于罚款金额，收缴成功")
        void shouldAcceptExactAmount() {
            Fine fine = new Fine();
            fine.setFineId(2L);
            fine.setFineAmount(new BigDecimal("10.00"));
            fine.setPaymentStatus("未缴");

            when(fineMapper.selectByIdForUpdate(2L)).thenReturn(fine);
            when(fineMapper.markPaid(eq(2L), eq(new BigDecimal("10.00")), any(), eq("微信"), any())).thenReturn(1);

            FineDtos.PayFineRequest req = new FineDtos.PayFineRequest(
                    new BigDecimal("10.00"), "微信");
            assertDoesNotThrow(() -> fineService.pay(2L, req));
        }

        @Test
        @DisplayName("多缴费（缴纳 > 罚款）也可以接受")
        void shouldAcceptOverpayment() {
            Fine fine = new Fine();
            fine.setFineId(3L);
            fine.setFineAmount(new BigDecimal("5.00"));
            fine.setPaymentStatus("未缴");

            when(fineMapper.selectByIdForUpdate(3L)).thenReturn(fine);
            when(fineMapper.markPaid(eq(3L), eq(new BigDecimal("10.00")), any(), any(), any())).thenReturn(1);

            FineDtos.PayFineRequest req = new FineDtos.PayFineRequest(
                    new BigDecimal("10.00"), "支付宝");
            assertDoesNotThrow(() -> fineService.pay(3L, req));
        }
    }

    @Nested
    @DisplayName("查询未缴罚款")
    class Unpaid {
        @Test
        @DisplayName("查询指定读者的未缴罚款")
        void shouldReturnUnpaidFines() {
            when(fineMapper.selectUnpaid("R20260001")).thenReturn(List.of(Map.of("fine_id", 1L)));
            var result = fineService.unpaid("R20260001");
            assertNotNull(result);
            assertEquals(1, result.size());
        }

        @Test
        @DisplayName("查询全部未缴罚款")
        void shouldReturnAllUnpaidFines() {
            when(fineMapper.selectUnpaid(null)).thenReturn(List.of());
            var result = fineService.unpaid(null);
            assertNotNull(result);
            assertTrue(result.isEmpty());
        }
    }
}
