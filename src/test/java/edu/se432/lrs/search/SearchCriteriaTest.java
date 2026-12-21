package edu.se432.lrs.search;

import edu.se432.lrs.model.ResourceStatus;
import edu.se432.lrs.model.ResourceType;
import edu.se432.lrs.model.Role;
import edu.se432.lrs.model.SessionUser;
import edu.se432.lrs.search.criteria.AccessScopeCriterion;
import edu.se432.lrs.search.criteria.AvailabilityCriterion;
import edu.se432.lrs.search.criteria.CapacityCriterion;
import edu.se432.lrs.search.criteria.DateTimeCriterion;
import edu.se432.lrs.search.criteria.FacultyDepartmentCriterion;
import edu.se432.lrs.search.criteria.LocationCriterion;
import edu.se432.lrs.search.criteria.NameCriterion;
import edu.se432.lrs.search.criteria.SpecificationCriterion;
import edu.se432.lrs.search.criteria.TypeCriterion;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SearchCriteriaTest {

    @Test
    void exactAndRangeCriteriaAreInactiveWhenNull() {
        SqlWhereBuilder where = new SqlWhereBuilder();
        List<SearchCriterion> criteria = List.of(
                new TypeCriterion(null),
                new FacultyDepartmentCriterion(null, null),
                new AvailabilityCriterion(null),
                new CapacityCriterion(null)
        );

        for (SearchCriterion criterion : criteria) {
            assertFalse(criterion.isActive());
            criterion.apply(where);
        }

        assertEquals("", where.toSql());
        assertTrue(where.params().isEmpty());
    }

    @Test
    void exactAndRangeCriteriaBuildExpectedSqlAndParams() {
        SqlWhereBuilder where = new SqlWhereBuilder();
        List<SearchCriterion> criteria = List.of(
                new TypeCriterion(ResourceType.LABORATORY),
                new FacultyDepartmentCriterion(3, null),
                new AvailabilityCriterion(ResourceStatus.AVAILABLE),
                new CapacityCriterion(25)
        );

        for (SearchCriterion criterion : criteria) {
            assertTrue(criterion.isActive());
            criterion.apply(where);
        }

        assertEquals(
                " WHERE (type = ?) AND (faculty_id = ?)"
                        + " AND (status = ?) AND (capacity >= ?)",
                where.toSql()
        );
        assertEquals(
                List.of(ResourceType.LABORATORY, 3, ResourceStatus.AVAILABLE, 25),
                where.params()
        );
    }

    @Test
    void facultyDepartmentPrefersDepartmentWhenBothGiven() {
        FacultyDepartmentCriterion both = new FacultyDepartmentCriterion(3, 7);
        FacultyDepartmentCriterion deptOnly = new FacultyDepartmentCriterion(null, 7);

        SqlWhereBuilder whereBoth = new SqlWhereBuilder();
        both.apply(whereBoth);
        assertEquals(" WHERE (department_id = ?)", whereBoth.toSql());
        assertEquals(List.of(7), whereBoth.params());

        SqlWhereBuilder whereDept = new SqlWhereBuilder();
        deptOnly.apply(whereDept);
        assertEquals(" WHERE (department_id = ?)", whereDept.toSql());
        assertEquals(List.of(7), whereDept.params());
    }

    @Test
    void capacityZeroRemainsActive() {
        CapacityCriterion criterion = new CapacityCriterion(0);
        SqlWhereBuilder where = new SqlWhereBuilder();

        assertTrue(criterion.isActive());
        criterion.apply(where);

        assertEquals(" WHERE (capacity >= ?)", where.toSql());
        assertEquals(List.of(0), where.params());
    }

    @Test
    void textCriteriaAreInactiveWhenNullOrBlank() {
        SqlWhereBuilder where = new SqlWhereBuilder();
        List<SearchCriterion> criteria = List.of(
                new NameCriterion(null),
                new NameCriterion("   "),
                new LocationCriterion(""),
                new SpecificationCriterion(" \t ")
        );

        for (SearchCriterion criterion : criteria) {
            assertFalse(criterion.isActive());
            criterion.apply(where);
        }

        assertEquals("", where.toSql());
        assertTrue(where.params().isEmpty());
    }

    @Test
    void textCriteriaTrimLowercaseAndEscapeLikeWildcards() {
        SqlWhereBuilder where = new SqlWhereBuilder();

        NameCriterion name = new NameCriterion("  Lab_1 50% \\ A  ");
        LocationCriterion location = new LocationCriterion("  Room_2  ");
        SpecificationCriterion specs = new SpecificationCriterion("GPU 100%");

        assertTrue(name.isActive());
        assertTrue(location.isActive());
        assertTrue(specs.isActive());

        name.apply(where);
        location.apply(where);
        specs.apply(where);

        assertEquals(
                " WHERE (lower(name) LIKE ? ESCAPE '\\')"
                        + " AND (lower(location) LIKE ? ESCAPE '\\')"
                        + " AND (lower(CONCAT_WS(' ', specifications, installed_software, operating_system, "
                        + "model, supported_activities, facilities, usage_instructions)) LIKE ? ESCAPE '\\')",
                where.toSql()
        );
        assertEquals(
                List.of("%lab\\_1 50\\% \\\\ a%", "%room\\_2%", "%gpu 100\\%%"),
                where.params()
        );
    }

    @Test
    void dateTimeCriterionIsInactiveWhenIncompleteOrInverted() {
        LocalDate date = LocalDate.of(2026, 12, 21);
        LocalTime nine = LocalTime.of(9, 0);
        LocalTime eleven = LocalTime.of(11, 0);

        SqlWhereBuilder where = new SqlWhereBuilder();
        List<SearchCriterion> criteria = List.of(
                new DateTimeCriterion(null, nine, eleven),
                new DateTimeCriterion(date, null, eleven),
                new DateTimeCriterion(date, nine, null),
                new DateTimeCriterion(date, nine, nine),
                new DateTimeCriterion(date, eleven, nine)
        );

        for (SearchCriterion criterion : criteria) {
            assertFalse(criterion.isActive());
            criterion.apply(where);
        }

        assertEquals("", where.toSql());
        assertTrue(where.params().isEmpty());
    }

    @Test
    void dateTimeCriterionChecksStatusOperatingHoursAndOverlaps() {
        LocalDate date = LocalDate.of(2026, 12, 21);
        LocalTime startTime = LocalTime.of(9, 0);
        LocalTime endTime = LocalTime.of(11, 30);
        LocalDateTime start = LocalDateTime.of(date, startTime);
        LocalDateTime end = LocalDateTime.of(date, endTime);

        DateTimeCriterion criterion = new DateTimeCriterion(date, startTime, endTime);
        SqlWhereBuilder where = new SqlWhereBuilder();

        assertTrue(criterion.isActive());
        criterion.apply(where);

        assertEquals(
                " WHERE (status = 'AVAILABLE')"
                        + " AND (COALESCE(open_time, (SELECT default_open_time FROM system_settings WHERE id = 1)) <= ? "
                        + "AND COALESCE(close_time, (SELECT default_close_time FROM system_settings WHERE id = 1)) >= ?)"
                        + " AND (NOT EXISTS (SELECT 1 FROM reservation r "
                        + "WHERE r.resource_id = v_resource.id "
                        + "AND r.status IN ('PENDING', 'APPROVED') "
                        + "AND r.start_at < ? AND r.end_at > ?))"
                        + " AND (NOT EXISTS (SELECT 1 FROM maintenance_window m "
                        + "WHERE m.resource_id = v_resource.id "
                        + "AND m.status = 'SCHEDULED' "
                        + "AND m.start_at < ? AND m.end_at > ?))",
                where.toSql()
        );
        assertEquals(List.of(startTime, endTime, end, start, end, start), where.params());
    }

    @Test
    void accessScopeCriterionMatchesVisibilityRulesForEachRole() {
        // Null user
        SqlWhereBuilder whereNull = new SqlWhereBuilder();
        AccessScopeCriterion nullCriterion = new AccessScopeCriterion(null, Set.of());
        assertTrue(nullCriterion.isActive());
        nullCriterion.apply(whereNull);
        assertEquals(" WHERE (1 = 0)", whereNull.toSql());
        assertTrue(whereNull.params().isEmpty());

        // SYS_ADMIN
        SessionUser sysAdmin = new SessionUser(1L, "Sys Admin", "admin@university.edu", Role.SYS_ADMIN, 1, 1, null);
        SqlWhereBuilder whereSys = new SqlWhereBuilder();
        new AccessScopeCriterion(sysAdmin, Set.of()).apply(whereSys);
        assertEquals(" WHERE (1 = 1)", whereSys.toSql());
        assertTrue(whereSys.params().isEmpty());

        // FACULTY
        SessionUser faculty = new SessionUser(2L, "Dr. Noor", "noor@university.edu", Role.FACULTY, 1, 2, null);
        SqlWhereBuilder whereFaculty = new SqlWhereBuilder();
        new AccessScopeCriterion(faculty, Set.of()).apply(whereFaculty);
        assertEquals(" WHERE (status <> 'INACTIVE')", whereFaculty.toSql());
        assertTrue(whereFaculty.params().isEmpty());

        // LAB_ADMIN
        SessionUser labAdmin = new SessionUser(3L, "Lab Admin", "lab@university.edu", Role.LAB_ADMIN, 1, 5, 5);
        SqlWhereBuilder whereLab = new SqlWhereBuilder();
        new AccessScopeCriterion(labAdmin, Set.of()).apply(whereLab);
        assertEquals(" WHERE (status <> 'INACTIVE' OR department_id = ?)", whereLab.toSql());
        assertEquals(List.of(5), whereLab.params());

        // STUDENT with no training authorizations
        SessionUser student = new SessionUser(4L, "Ali", "ali@university.edu", Role.STUDENT, 2, 6, null);
        SqlWhereBuilder whereStudentNoTraining = new SqlWhereBuilder();
        new AccessScopeCriterion(student, Set.of()).apply(whereStudentNoTraining);
        assertEquals(
                " WHERE (status <> 'INACTIVE' AND (faculty_id = ? OR open_to_all) AND NOT requires_training)",
                whereStudentNoTraining.toSql()
        );
        assertEquals(List.of(2), whereStudentNoTraining.params());

        // STUDENT with training authorizations (sorted deterministically)
        SqlWhereBuilder whereStudentTrained = new SqlWhereBuilder();
        new AccessScopeCriterion(student, Set.of(12L, 4L)).apply(whereStudentTrained);
        assertEquals(
                " WHERE (status <> 'INACTIVE' AND (faculty_id = ? OR open_to_all) "
                        + "AND (NOT requires_training OR id IN (?, ?)))",
                whereStudentTrained.toSql()
        );
        assertEquals(List.of(2, 4L, 12L), whereStudentTrained.params());
    }
}