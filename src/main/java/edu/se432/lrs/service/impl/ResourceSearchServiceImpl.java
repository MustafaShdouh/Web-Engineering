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
}