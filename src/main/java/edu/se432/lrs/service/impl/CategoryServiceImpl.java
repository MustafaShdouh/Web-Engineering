package edu.se432.lrs.service.impl;

import edu.se432.lrs.dao.CategoryDao;
import edu.se432.lrs.db.Tx;
import edu.se432.lrs.exception.ConflictException;
import edu.se432.lrs.exception.NotFoundException;
import edu.se432.lrs.exception.ValidationException;
import edu.se432.lrs.model.ResourceCategory;
import edu.se432.lrs.model.ResourceType;
import edu.se432.lrs.service.CategoryService;

import java.util.List;

/** Resource categories. A duplicate name inside a type comes back as a field error on "name". */
public class CategoryServiceImpl implements CategoryService {

    private final Tx tx;
    private final CategoryDao categories;

    public CategoryServiceImpl(Tx tx, CategoryDao categories) {
        this.tx = tx;
        this.categories = categories;
    }

    @Override
    public List<ResourceCategory> list(ResourceType type) {
        return tx.readOnly(c -> categories.list(c, type));
    }

    @Override
    public ResourceCategory create(ResourceType type, String name) {
        if (type == null) {
            throw new ValidationException("type", "Choose a resource type.");
        }
        String n = validName(name);
        try {
            return tx.inTransaction(c -> {
                int id = categories.insert(c, type, n);
                return categories.findById(c, id).orElseThrow(() -> new NotFoundException("Category"));
            });
        } catch (ConflictException e) {
            throw duplicate(e);
        }
    }

    @Override
    public void rename(int id, String name) {
        String n = validName(name);
        try {
            tx.inTransaction(c -> {
                categories.findById(c, id).orElseThrow(() -> new NotFoundException("Category"));
                categories.rename(c, id, n);
                return null;
            });
        } catch (ConflictException e) {
            throw duplicate(e);
        }
    }

    @Override
    public void delete(int id) {
        tx.inTransaction(c -> {
            if (!categories.delete(c, id)) {          // resources of the category keep category_id = NULL
                throw new NotFoundException("Category");
            }
            return null;
        });
    }

    private static String validName(String name) {
        String n = name == null ? "" : name.trim();
        if (n.length() < 2 || n.length() > 80) {
            throw new ValidationException("name", "Must be between 2 and 80 characters.");
        }
        return n;
    }

    private static RuntimeException duplicate(ConflictException e) {
        return "DUPLICATE".equals(e.getCode())
                ? new ValidationException("name", "This type already has a category with that name.")
                : e;
    }
}
