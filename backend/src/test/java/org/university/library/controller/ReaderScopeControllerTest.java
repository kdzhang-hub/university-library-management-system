package org.university.library.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.university.library.dto.BorrowDtos;
import org.university.library.entity.Borrow;
import org.university.library.security.LoginUser;
import org.university.library.service.BorrowService;
import org.university.library.service.FineService;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReaderScopeControllerTest {
    @Mock BorrowService borrowService;
    @Mock FineService fineService;

    @BeforeEach
    void authenticateReader() {
        List<SimpleGrantedAuthority> authorities = List.of(new SimpleGrantedAuthority("BORROW_QUERY"));
        LoginUser user = new LoginUser(3L, "reader", "hash", "读者", "R20260001", "正常", false, authorities);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, null, authorities));
    }

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void borrowQueryOverridesClientReaderCardNumber() {
        when(borrowService.search(anyLong(), anyLong(), any())).thenReturn(new Page<Borrow>(1, 10));
        BorrowController controller = new BorrowController(borrowService);

        controller.list(1, 10, "R-OTHER", null, null, null, null);

        ArgumentCaptor<BorrowDtos.BorrowQuery> captor = ArgumentCaptor.forClass(BorrowDtos.BorrowQuery.class);
        verify(borrowService).search(eq(1L), eq(10L), captor.capture());
        assertEquals("R20260001", captor.getValue().readerCardNo());
    }

    @Test
    void fineQueryOverridesClientReaderCardNumber() {
        when(fineService.unpaid(anyString())).thenReturn(List.<Map<String, Object>>of());
        FineController controller = new FineController(fineService);

        controller.unpaid("R-OTHER");

        verify(fineService).unpaid("R20260001");
    }
}