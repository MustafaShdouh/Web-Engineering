package edu.se432.lrs.service.impl;

import edu.se432.lrs.dao.ResourceDao;
import edu.se432.lrs.dao.ResourceSearchDao;
import edu.se432.lrs.dao.TrainingDao;
import edu.se432.lrs.db.Tx;
import edu.se432.lrs.model.Page;
import edu.se432.lrs.model.Resource;
import edu.se432.lrs.model.Role;
import edu.se432.lrs.model.SessionUser;
import edu.se432.lrs.search.ResourceSearchQuery;
import edu.se432.lrs.search.SearchCriterion;
import edu.se432.lrs.search.SqlWhereBuilder;
import edu.se432.lrs.search.criteria.AccessScopeCriterion;
import edu.se432.lrs.search.criteria.AvailabilityCriterion;
import edu.se432.lrs.search.criteria.CapacityCriterion;
import edu.se432.lrs.search.criteria.DateTimeCriterion;
import edu.se432.lrs.search.criteria.FacultyDepartmentCriterion;
import edu.se432.lrs.search.criteria.LocationCriterion;
import edu.se432.lrs.search.criteria.NameCriterion;
import edu.se432.lrs.search.criteria.SpecificationCriterion;
import edu.se432.lrs.search.criteria.TypeCriterion;
import edu.se432.lrs.service.ResourceSearchService;

import java.util.List;
import java.util.Set;

public class ResourceSearchServiceImpl implements ResourceSearchService {
    private static final int PAGE_SIZE = 20;

    private final Tx tx;
    private final ResourceSearchDao search;
    private final ResourceDao resources;
    private final TrainingDao training;

    public ResourceSearchServiceImpl(
            Tx tx,
            ResourceSearchDao search,
            ResourceDao resources,
            TrainingDao training
    ) {
        this.tx = tx;
        this.search = search;
        this.resources = resources;
        this.training = training;
    }

    @Override
    public Page<Resource> search(SessionUser user, ResourceSearchQuery q) {
        ResourceSearchQuery query = (q == null) ? new ResourceSearchQuery() : q;
        int page = Math.max(1, query.getPage());
        long offset = (page - 1L) * PAGE_SIZE;

        return tx.readOnly(c -> {
            Set<Long> trainingIds = (user != null && user.getRole() == Role.STUDENT)
                    ? training.resourceIdsFor(c, user.getId())
                    : Set.of();

            List<SearchCriterion> criteria = List.of(
                    new NameCriterion(query.getName()),
                    new TypeCriterion(query.getType()),
                    new FacultyDepartmentCriterion(query.getFacultyId(), query.getDepartmentId()),
                    new LocationCriterion(query.getLocation()),
                    new AvailabilityCriterion(query.getStatus()),
                    new DateTimeCriterion(query.getDate(), query.getStartTime(), query.getEndTime()),
                    new CapacityCriterion(query.getMinCapacity()),
                    new SpecificationCriterion(query.getSpecs()),
                    new AccessScopeCriterion(user, trainingIds)
            );

            SqlWhereBuilder where = new SqlWhereBuilder();
            for (SearchCriterion criterion : criteria) {
                if (criterion.isActive()) {
                    criterion.apply(where);
                }
            }

            long total = search.count(c, where);
            List<Long> ids = search.findIds(c, where, PAGE_SIZE, offset);
            List<Resource> items = ids.isEmpty() ? List.of() : resources.findByIds(c, ids);
            return new Page<>(items, page, PAGE_SIZE, total);
        });
    }
}