package edu.se432.lrs.web.filter;

import edu.se432.lrs.exception.ForbiddenException;
import edu.se432.lrs.exception.NotFoundException;
import edu.se432.lrs.exception.ValidationException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * 2nd filter: turns expected exceptions into the error pages of web.xml.
 * Everything else propagates, so the container logs it and shows the 500 page.
 */
public class ErrorFilter extends HttpFilter {

    @Override
    protected void doFilter(HttpServletRequest req, HttpServletResponse resp, FilterChain chain)
            throws IOException, ServletException {
        try {
            chain.doFilter(req, resp);
        } catch (NotFoundException e) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
        } catch (ForbiddenException e) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN);
        } catch (ValidationException e) {           // e.g. a missing or malformed id in the URL
            resp.sendError(HttpServletResponse.SC_BAD_REQUEST);
        }
    }
}
