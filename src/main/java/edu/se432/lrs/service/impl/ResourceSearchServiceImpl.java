package edu.se432.lrs.service.impl;

import edu.se432.lrs.dao.ResourceDao;
import edu.se432.lrs.dao.ResourceSearchDao;
import edu.se432.lrs.dao.TrainingDao;
import edu.se432.lrs.db.Tx;
import edu.se432.lrs.model.Page;
import edu.se432.lrs.model.Resource;
import edu.se432.lrs.model.SessionUser;
import edu.se432.lrs.search.ResourceSearchQuery;
import edu.se432.lrs.service.ResourceSearchService;
import edu.se432.lrs.search.AvailabilityCriterion;
import edu.se432.lrs.search.DepartmentCriterion;
import edu.se432.lrs.search.FacultyCriterion;
import edu.se432.lrs.search.LocationCriterion;
import edu.se432.lrs.search.MinCapacityCriterion;
import edu.se432.lrs.search.NameCriterion;
import edu.se432.lrs.search.SearchCriterion;
import edu.se432.lrs.search.SpecsCriterion;
import edu.se432.lrs.search.SqlWhereBuilder;
import edu.se432.lrs.search.StatusCriterion;
import edu.se432.lrs.search.TypeCriterion;
import edu.se432.lrs.security.AccessPolicy;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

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
        ResourceSearchQuery q = query == null ? new ResourceSearchQuery() : query;
        SqlWhereBuilder where = buildWhere(q);
        int page = q.getPage();
        int size = q.getPageSize();
        int offset = q.getOffset();

        return tx.readOnly(c -> {
            long total = searchDao.count(c, where);
            if (total == 0) {
                return new Page<>(List.of(), page, size, 0);
            }

            List<Long> ids = searchDao.findIds(c, where, size, offset);
            List<Resource> items = new ArrayList<>(ids.size());
            for (Long id : ids) {
                Optional<Resource> opt = resources.findById(c, id);
                if (opt.isEmpty()) {
                    continue;
                }
                Resource resource = opt.get();
                boolean trained = user != null && training.exists(c, user.getId(), resource.getId());
                if (AccessPolicy.canView(user, resource, trained)) {
                    items.add(resource);
                }
            }
            return new Page<>(items, page, size, total);
        });
    }
    private static SqlWhereBuilder buildWhere(ResourceSearchQuery q) {
        List<SearchCriterion> criteria = List.of(
                new NameCriterion(q.getName()),
                new TypeCriterion(q.getType()),
                new FacultyCriterion(q.getFacultyId()),
                new DepartmentCriterion(q.getDepartmentId()),
                new LocationCriterion(q.getLocation()),
                new StatusCriterion(q.getStatus()),
                new AvailabilityCriterion(q.getDate(), q.getStartTime(), q.getEndTime()),
                new MinCapacityCriterion(q.getMinCapacity()),
                new SpecsCriterion(q.getSpecs())
        );

        SqlWhereBuilder where = new SqlWhereBuilder();
        for (SearchCriterion criterion : criteria) {
            if (criterion.isActive()) {
                criterion.apply(where);
            }
        }
        return where;
    }
}