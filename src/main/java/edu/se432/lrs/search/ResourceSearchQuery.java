package edu.se432.lrs.search;

import edu.se432.lrs.model.ResourceType;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Search parameters and criteria for browsing resources (owner S3). */
public class ResourceSearchQuery {

    public static final int DEFAULT_PAGE_SIZE = 12;

    private String keyword;
    private ResourceType type;
    private Integer categoryId;
    private Integer facultyId;
    private Integer departmentId;
    private Integer minCapacity;
    private boolean availableOnly;
    private LocalDate date;
    private LocalTime startTime;
    private LocalTime endTime;
    private int page = 1;
    private int pageSize = DEFAULT_PAGE_SIZE;
    private final List<SearchCriterion> criteria = new ArrayList<>();

    public ResourceSearchQuery() {
    }

    public ResourceSearchQuery addCriterion(SearchCriterion criterion) {
        if (criterion != null) {
            criteria.add(criterion);
        }
        return this;
    }

    public List<SearchCriterion> getCriteria() {
        return Collections.unmodifiableList(criteria);
    }

    public SqlWhereBuilder toWhereBuilder() {
        SqlWhereBuilder where = new SqlWhereBuilder();
        for (SearchCriterion criterion : criteria) {
            if (criterion.isActive()) {
                criterion.apply(where);
            }
        }
        return where;
    }

    public String getKeyword() {
        return keyword;
    }

    public void setKeyword(String keyword) {
        this.keyword = keyword;
    }

    public ResourceType getType() {
        return type;
    }

    public void setType(ResourceType type) {
        this.type = type;
    }

    public Integer getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Integer categoryId) {
        this.categoryId = categoryId;
    }

    public Integer getFacultyId() {
        return facultyId;
    }

    public void setFacultyId(Integer facultyId) {
        this.facultyId = facultyId;
    }

    public Integer getDepartmentId() {
        return departmentId;
    }

    public void setDepartmentId(Integer departmentId) {
        this.departmentId = departmentId;
    }

    public Integer getMinCapacity() {
        return minCapacity;
    }

    public void setMinCapacity(Integer minCapacity) {
        this.minCapacity = minCapacity;
    }

    public boolean isAvailableOnly() {
        return availableOnly;
    }

    public void setAvailableOnly(boolean availableOnly) {
        this.availableOnly = availableOnly;
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalTime startTime) {
        this.startTime = startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalTime endTime) {
        this.endTime = endTime;
    }

    public int getPage() {
        return Math.max(1, page);
    }

    public void setPage(int page) {
        this.page = page;
    }

    public int getPageSize() {
        return pageSize > 0 ? pageSize : DEFAULT_PAGE_SIZE;
    }

    public void setPageSize(int pageSize) {
        this.pageSize = pageSize;
    }

    public int getOffset() {
        return (getPage() - 1) * getPageSize();
    }
}