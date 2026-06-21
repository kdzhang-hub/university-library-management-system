package org.university.library.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PasswordChangeRequiredFilterTest {
    private final PasswordChangeRequiredFilter filter = new PasswordChangeRequiredFilter(new ObjectMapper());

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void blocksBusinessRequestWhenTemporaryPasswordIsActive() throws Exception {
        authenticate(true);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/books");
        request.setServletPath("/api/books");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());

        assertEquals(403, response.getStatus());
        assertTrue(response.getContentAsString().contains("必须先修改临时密码"));
    }

    @Test
    void allowsPasswordChangeEndpoint() throws Exception {
        authenticate(true);
        MockHttpServletRequest request = new MockHttpServletRequest("PUT", "/api/auth/password");
        request.setServletPath("/api/auth/password");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());

        assertEquals(200, response.getStatus());
    }

    private void authenticate(boolean mustChangePassword) {
        List<SimpleGrantedAuthority> authorities = List.of(new SimpleGrantedAuthority("BOOK_QUERY"));
        LoginUser user = new LoginUser(1L, "demo", "hash", "读者", "R20260001", "正常", mustChangePassword, authorities);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, null, authorities));
    }
}