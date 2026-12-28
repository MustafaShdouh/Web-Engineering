package edu.se432.lrs.web.admin;

import edu.se432.lrs.exception.NotFoundException;
import edu.se432.lrs.exception.ValidationException;
import edu.se432.lrs.web.util.Forms;
import jakarta.servlet.http.HttpServletRequest;

/** Parameters shared by the faculties and departments servlets, whose ids are ints. */
final class OrgParams {

    private OrgParams() {
    }

    /** The hidden id of a row. A number too big for an int cannot exist. */
    static int id(HttpServletRequest req) {
        long id = Forms.requireLong(req, "id");
        if (id != (int) id) {
            throw new NotFoundException("Item");
        }
        return (int) id;
    }

    static int facultyId(HttpServletRequest req) {
        Integer id = Forms.intOrNull(req, "facultyId");
        if (id == null) {
            throw new ValidationException("facultyId", "Choose a faculty.");
        }
        return id;
    }
}
