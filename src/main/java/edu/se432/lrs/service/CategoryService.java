package edu.se432.lrs.service;

import edu.se432.lrs.model.ResourceCategory;
import edu.se432.lrs.model.ResourceType;

import java.util.List;

/** Resource categories (owner S2). Only reachable by SYS_ADMIN through /admin/**, except list. */
public interface CategoryService {

    /** null = all types. */
    List<ResourceCategory> list(ResourceType type);

    /** Validation("type" | "name"), including a duplicate name inside the type. */
    ResourceCategory create(ResourceType type, String name);

    void rename(int id, String name);

    void delete(int id);
}
