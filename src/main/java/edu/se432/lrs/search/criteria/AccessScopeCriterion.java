package edu.se432.lrs.search.criteria;

import edu.se432.lrs.model.Role;
import edu.se432.lrs.model.SessionUser;
import edu.se432.lrs.search.SearchCriterion;
import edu.se432.lrs.search.SqlWhereBuilder;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

public class AccessScopeCriterion implements SearchCriterion {
    private final SessionUser user;
    private final Set<Long> trainingResourceIds;

    public AccessScopeCriterion(SessionUser user, Set<Long> trainingResourceIds) {
        this.user = user;
        this.trainingResourceIds = trainingResourceIds == null ? Set.of() : Set.copyOf(trainingResourceIds);
    }

    @Override
    public boolean isActive() {
        return true;
    }

    @Override
    public void apply(SqlWhereBuilder where) {
        if (user == null || user.getRole() == null) {
            where.and("1 = 0");
            return;
        }

        Role role = user.getRole();
        switch (role) {
            case SYS_ADMIN -> where.and("1 = 1");
            case FACULTY -> where.and("status <> 'INACTIVE'");
            case LAB_ADMIN -> {
                if (user.getManagedDepartmentId() != null) {
                    where.and("status <> 'INACTIVE' OR department_id = ?", user.getManagedDepartmentId());
                } else {
                    where.and("status <> 'INACTIVE'");
                }
            }
            case STUDENT -> {
                if (trainingResourceIds.isEmpty()) {
                    where.and(
                            "status <> 'INACTIVE' AND (faculty_id = ? OR open_to_all) "
                                    + "AND NOT requires_training",
                            user.getFacultyId()
                    );
                } else {
                    List<Long> sortedIds = new ArrayList<>(trainingResourceIds);
                    Collections.sort(sortedIds);
                    String placeholders = String.join(", ", Collections.nCopies(sortedIds.size(), "?"));
                    List<Object> params = new ArrayList<>(1 + sortedIds.size());
                    params.add(user.getFacultyId());
                    params.addAll(sortedIds);
                    where.and(
                            "status <> 'INACTIVE' AND (faculty_id = ? OR open_to_all) "
                                    + "AND (NOT requires_training OR id IN (" + placeholders + "))",
                            params.toArray()
                    );
                }
            }
        }
    }
}