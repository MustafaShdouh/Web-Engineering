package edu.se432.lrs.web.filter;

import edu.se432.lrs.model.Role;
import edu.se432.lrs.model.SessionUser;
import edu.se432.lrs.service.AuthService;
import edu.se432.lrs.web.util.Flash;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Arrays;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** AuthenticationFilter (who are you) and AuthorizationFilter (may your role enter). */
class AuthorizationFilterTest {

    private final HttpServletRequest req = mock(HttpServletRequest.class);
    private final HttpServletResponse resp = mock(HttpServletResponse.class);
    private final HttpSession session = mock(HttpSession.class);
    private final FilterChain chain = mock(FilterChain.class);
    private final AuthService auth = mock(AuthService.class);

    @ParameterizedTest
    @CsvSource({
            "/my/reservations,       STUDENT FACULTY",
            "/manage/resources,      LAB_ADMIN SYS_ADMIN",
            "/admin/users,           SYS_ADMIN",
            "/profile,               STUDENT FACULTY LAB_ADMIN SYS_ADMIN",
            "/resources/view,        STUDENT FACULTY LAB_ADMIN SYS_ADMIN",
            "/api/slots,             STUDENT FACULTY LAB_ADMIN SYS_ADMIN",
            "/logout,                STUDENT FACULTY LAB_ADMIN SYS_ADMIN"})
    void eachRoleEntersOnlyItsPrefixes(String path, String allowedRoles) throws Exception {
        List<String> allowed = Arrays.asList(allowedRoles.split(" "));
        for (Role role : Role.values()) {
            HttpServletRequest r = mock(HttpServletRequest.class);
            HttpServletResponse s = mock(HttpServletResponse.class);
            FilterChain c = mock(FilterChain.class);
            request(r, path, role);

            new AuthorizationFilter().doFilter(r, s, c);

            boolean passes = allowed.contains(role.name());
            verify(c, passes ? times(1) : never()).doFilter(r, s);
            verify(s, passes ? never() : times(1)).sendError(403);
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"/mystery", "/administrator", "/WEB-INF/web.xml", "/nothing"})
    void unknownPathIs404(String path) throws Exception {
        request(req, path, Role.SYS_ADMIN);
        new AuthorizationFilter().doFilter(req, resp, chain);
        verify(resp).sendError(404);
        verify(chain, never()).doFilter(any(), any());
    }

    @ParameterizedTest
    @ValueSource(strings = {"/", "/login", "/register", "/api/departments", "/static/css/app.css"})
    void publicPathsAreOpenToGuests(String path) throws Exception {
        request(req, path, null);
        new AuthenticationFilter(auth).doFilter(req, resp, chain);
        new AuthorizationFilter().doFilter(req, resp, chain);
        verify(chain, times(2)).doFilter(req, resp);
        verify(auth, never()).isActive(anyLong());
    }

    @Test
    void guestIsSentToLoginAndBackAfterwards() throws Exception {
        request(req, "/my/reservations", null);
        when(req.getQueryString()).thenReturn("tab=history&page=2");
        new AuthenticationFilter(auth).doFilter(req, resp, chain);
        verify(resp).sendRedirect("/labres/login?next=%2Fmy%2Freservations%3Ftab%3Dhistory%26page%3D2");
        verify(chain, never()).doFilter(any(), any());
    }

    @Test
    void guestPostIsSentToLoginWithoutNext() throws Exception {
        request(req, "/my/reservations/cancel", null);
        when(req.getMethod()).thenReturn("POST");
        new AuthenticationFilter(auth).doFilter(req, resp, chain);
        verify(resp).sendRedirect("/labres/login");
    }

    @Test
    void activeUserPasses() throws Exception {
        request(req, "/resources", Role.STUDENT);
        when(auth.isActive(7)).thenReturn(true);
        new AuthenticationFilter(auth).doFilter(req, resp, chain);
        verify(chain).doFilter(req, resp);
        verify(session, never()).invalidate();
    }

    @Test
    void blockedUserLosesTheSessionOnTheNextRequest() throws Exception {
        request(req, "/resources", Role.STUDENT);
        when(auth.isActive(7)).thenReturn(false);
        new AuthenticationFilter(auth).doFilter(req, resp, chain);
        verify(session).invalidate();
        verify(session).setAttribute(eq(Flash.ATTRIBUTE), any(Flash.class));
        verify(resp).sendRedirect("/labres/login");
        verify(chain, never()).doFilter(any(), any());
        verify(resp, never()).sendError(anyInt());
    }

    private void request(HttpServletRequest r, String path, Role role) {
        when(r.getMethod()).thenReturn("GET");
        when(r.getContextPath()).thenReturn("/labres");
        when(r.getServletPath()).thenReturn(path);
        when(r.getSession(anyBoolean())).thenReturn(session);
        when(r.getSession()).thenReturn(session);
        when(session.getAttribute(anyString())).thenReturn(null);
        when(session.getAttribute("currentUser")).thenReturn(role == null ? null
                : new SessionUser(7, "Test", "test@university.edu", role, 1, 1, role == Role.LAB_ADMIN ? 1 : null));
    }
}
