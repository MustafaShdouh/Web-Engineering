package edu.se432.lrs.web.auth;

import edu.se432.lrs.web.util.Flash;
import edu.se432.lrs.web.util.Views;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** POST only, so a link or an image on another page cannot log the user out. */
@WebServlet("/logout")
public class LogoutServlet extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        req.getSession().invalidate();
        Flash.success(req, "You have been logged out.");      // stored in a fresh session
        Views.redirect(req, resp, "/login");
    }
}
