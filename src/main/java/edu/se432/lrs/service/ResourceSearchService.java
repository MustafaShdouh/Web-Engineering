package edu.se432.lrs.service;

import edu.se432.lrs.model.Page;
import edu.se432.lrs.model.Resource;
import edu.se432.lrs.model.SessionUser;
import edu.se432.lrs.search.ResourceSearchQuery;

/** Resource search and catalog browsing (owner S3). */
public interface ResourceSearchService {

    Page<Resource> search(SessionUser user, ResourceSearchQuery query);
}