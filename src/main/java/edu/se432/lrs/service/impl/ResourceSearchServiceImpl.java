package edu.se432.lrs.service.impl;

import edu.se432.lrs.dao.ResourceDao;
import edu.se432.lrs.dao.ResourceSearchDao;
import edu.se432.lrs.dao.TrainingDao;
import edu.se432.lrs.db.Tx;
import edu.se432.lrs.model.Page;
import edu.se432.lrs.model.Resource;
import edu.se432.lrs.model.SessionUser;
import edu.se432.lrs.search.ResourceSearchQuery;
import edu.se432.lrs.search.SearchCriterion;
import edu.se432.lrs.search.SqlWhereBuilder;
import edu.se432.lrs.service.ResourceSearchService;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

/** Resource search service implementation (owner S3). */
public class ResourceSearchServiceImpl implements ResourceSearchService {

    private final Tx tx;
    private final ResourceSearchDao searchDao;
    private final ResourceDao resources;
    private final TrainingDao training;

    public ResourceSearchServiceImpl(Tx tx, ResourceSearchDao searchDao, ResourceDao resources, TrainingDao training) {
        this.tx = tx;
        this.searchDao = searchDao;
        this.resources = resources;
        this.training = training;
    }

    @Override
    public Page<Resource> search(SessionUser user, ResourceSearchQuery query) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    protected SqlWhereBuilder buildWhere(ResourceSearchQuery q) {
        SqlWhereBuilder where = new SqlWhereBuilder();
        if (q == null) {
            return where;
        }
        for (SearchCriterion criterion : criteriaFor(q)) {
            if (criterion.isActive()) {
                criterion.apply(where);
            }
        }
        return where;
    }

    private List<SearchCriterion> criteriaFor(ResourceSearchQuery q) {
        return List.of(
                criterion(q.getName() != null,
                        w -> w.and("LOWER(r.name) LIKE ?", "%" + q.getName().toLowerCase(Locale.ROOT) + "%")),
                criterion(q.getType() != null,
                        w -> w.and("r.type = ?", q.getType())),
                criterion(q.getFacultyId() != null,
                        w -> w.and("r.faculty_id = ?", q.getFacultyId())),
                criterion(q.getDepartmentId() != null,
                        w -> w.and("r.department_id = ?", q.getDepartmentId())),
                criterion(q.getLocation() != null,
                        w -> w.and("LOWER(r.location) LIKE ?", "%" + q.getLocation().toLowerCase(Locale.ROOT) + "%")),
                criterion(q.getStatus() != null,
                        w -> w.and("r.status = ?", q.getStatus())),
                criterion(q.getMinCapacity() != null,
                        w -> w.and("r.capacity >= ?", q.getMinCapacity())),
                criterion(q.getSpecs() != null,
                        w -> w.and("LOWER(r.specs) LIKE ?", "%" + q.getSpecs().toLowerCase(Locale.ROOT) + "%")),
                criterion(q.getDate() != null && q.getStartTime() != null && q.getEndTime() != null,
                        w -> {
                            LocalDateTime start = LocalDateTime.of(q.getDate(), q.getStartTime());
                            LocalDateTime end = LocalDateTime.of(q.getDate(), q.getEndTime());
                            w.and("NOT EXISTS (SELECT 1 FROM reservations res WHERE res.resource_id = r.id AND res.status IN ('PENDING','APPROVED') AND res.start_time < ? AND res.end_time > ?)", end, start)
                             .and("NOT EXISTS (SELECT 1 FROM maintenance_windows mw WHERE mw.resource_id = r.id AND mw.status = 'SCHEDULED' AND mw.start_time < ? AND mw.end_time > ?)", end, start);
                        })
        );
    }

    private static SearchCriterion criterion(boolean active, java.util.function.Consumer<SqlWhereBuilder> applier) {
        return new SearchCriterion() {
            @Override
            public boolean isActive() {
                return active;
            }

            @Override
            public void apply(SqlWhereBuilder where) {
                applier.accept(where);
            }
        };
    }
}