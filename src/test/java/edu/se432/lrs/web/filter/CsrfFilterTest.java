package edu.se432.lrs.web.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CsrfFilterTest {

    private static final String TOKEN = "the-token";

    private final HttpServletRequest req = mock(HttpServletRequest.class);
    private final HttpServletResponse resp = mock(HttpServletResponse.class);
    private final HttpSession session = mock(HttpSession.class);
    private final FilterChain chain = mock(FilterChain.class);

    @BeforeEach
    void setUp() {
        when(req.getSession()).thenReturn(session);
        when(session.getAttribute("csrfToken")).thenReturn(TOKEN);
        request("POST", "/admin/users/block");
    }

    @Test
    void postWithoutTokenIsRefused() throws Exception {
        run();
        assertRefused();
    }

    @Test
    void postWithWrongTokenIsRefused() throws Exception {
        when(req.getParameter("_csrf")).thenReturn("another-token");
        run();
        assertRefused();
    }

    @Test
    void postWithTheTokenPasses() throws Exception {
        when(req.getParameter("_csrf")).thenReturn(TOKEN);
        run();
        assertPassed();
    }

    @Test
    void getIsNeverChecked() throws Exception {
        request("GET", "/admin/users");
        run();
        assertPassed();
        verify(req, never()).getParameter("_csrf");
    }

    @Test
    void newSessionGetsARandomTokenOf32Bytes() throws Exception {
        request("GET", "/login");
        when(session.getAttribute("csrfToken")).thenReturn(null);
        run();
        ArgumentCaptor<Object> token = ArgumentCaptor.forClass(Object.class);
        verify(session).setAttribute(eq("csrfToken"), token.capture());
        assertEquals(32, Base64.getUrlDecoder().decode((String) token.getValue()).length);
        assertNotEquals(token.getValue(), CsrfFilter.newToken());
    }

    /** Tomcat cannot read the token of an upload over 5 MB; S2's form then shows "too large". */
    @Test
    void oversizeUploadReachesTheUploadFormOnly() throws Exception {
        when(req.getContentType()).thenReturn("multipart/form-data; boundary=x");
        when(req.getParts()).thenThrow(new IllegalStateException("too large"));

        run();                                       // any other servlet: still refused
        assertRefused();

        request("POST", "/manage/resources/new");
        run();
        assertPassed();
    }

    @Test
    void readableUploadWithoutTokenIsRefused() throws Exception {
        request("POST", "/manage/resources/new");
        when(req.getContentType()).thenReturn("multipart/form-data; boundary=x");
        run();
        assertRefused();
    }

    private void request(String method, String path) {
        when(req.getMethod()).thenReturn(method);
        when(req.getServletPath()).thenReturn(path);
    }

    private void run() throws Exception {
        new CsrfFilter().doFilter(req, resp, chain);
    }

    private void assertRefused() throws Exception {
        verify(resp).sendError(403);
        verify(chain, never()).doFilter(any(), any());
    }

    private void assertPassed() throws Exception {
        verify(chain).doFilter(req, resp);
    }
}
