package edu.se432.lrs.search;

import edu.se432.lrs.model.ResourceStatus;
import edu.se432.lrs.model.ResourceType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

class SearchCriteriaTest {

    @Test
    void exactAndRangeCriteriaAreInactiveWhenNull() {
        SqlWhereBuilder where = new SqlWhereBuilder();
        List<SearchCriterion> criteria = List.of(
                new TypeCriterion(null),
                new FacultyCriterion(null),
                new DepartmentCriterion(null),
                new StatusCriterion(null),
                new MinCapacityCriterion(null)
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
                new FacultyCriterion(3),
                new DepartmentCriterion(7),
                new StatusCriterion(ResourceStatus.AVAILABLE),
                new MinCapacityCriterion(25)
        );

        for (SearchCriterion criterion : criteria) {
            assertTrue(criterion.isActive());
            criterion.apply(where);
        }

        assertEquals(
                " WHERE (type = ?) AND (faculty_id = ?) AND (department_id = ?)"
                        + " AND (status = ?) AND (capacity >= ?)",
                where.toSql()
        );
        assertEquals(
                List.of(ResourceType.LABORATORY, 3, 7, ResourceStatus.AVAILABLE, 25),
                where.params()
        );
    }

    @Test
    void minCapacityZeroRemainsActive() {
        MinCapacityCriterion criterion = new MinCapacityCriterion(0);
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
                new SpecsCriterion(" \t ")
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
        SpecsCriterion specs = new SpecsCriterion("GPU 100%");

        assertTrue(name.isActive());
        assertTrue(location.isActive());
        assertTrue(specs.isActive());

        name.apply(where);
        location.apply(where);
        specs.apply(where);

        assertEquals(
                " WHERE (LOWER(name) LIKE ? ESCAPE '\\')"
                        + " AND (LOWER(location) LIKE ? ESCAPE '\\')"
                        + " AND (LOWER(CONCAT_WS(' ', specifications, installed_software, operating_system, "
                        + "supported_activities, model, serial_number, usage_instructions, "
                        + "training_notes, facilities, description)) LIKE ? ESCAPE '\\')",
                where.toSql()
        );
        assertEquals(
                List.of("%lab\\_1 50\\% \\\\ a%", "%room\\_2%", "%gpu 100\\%%"),
                where.params()
        );
    }

    @Test
    void availabilityCriterionIsInactiveWhenIncompleteOrInverted() {
        LocalDate date = LocalDate.of(2026, 12, 21);
        LocalTime nine = LocalTime.of(9, 0);
        LocalTime eleven = LocalTime.of(11, 0);

        SqlWhereBuilder where = new SqlWhereBuilder();
        List<SearchCriterion> criteria = List.of(
                new AvailabilityCriterion(null, nine, eleven),
                new AvailabilityCriterion(date, null, eleven),
                new AvailabilityCriterion(date, nine, null),
                new AvailabilityCriterion(date, nine, nine),
                new AvailabilityCriterion(date, eleven, nine)
        );

        for (SearchCriterion criterion : criteria) {
            assertFalse(criterion.isActive());
            criterion.apply(where);
        }

        assertEquals("", where.toSql());
        assertTrue(where.params().isEmpty());
    }

    @Test
    void availabilityCriterionBindsEndBeforeStartForBothOverlapChecks() {
        LocalDate date = LocalDate.of(2026, 12, 21);
        LocalTime startTime = LocalTime.of(9, 0);
        LocalTime endTime = LocalTime.of(11, 30);
        LocalDateTime start = LocalDateTime.of(date, startTime);
        LocalDateTime end = LocalDateTime.of(date, endTime);

        AvailabilityCriterion criterion = new AvailabilityCriterion(date, startTime, endTime);
        SqlWhereBuilder where = new SqlWhereBuilder();

        assertTrue(criterion.isActive());
        criterion.apply(where);

        assertEquals(
                " WHERE (NOT EXISTS (SELECT 1 FROM reservation r "
                        + "WHERE r.resource_id = v_resource.id "
                        + "AND r.status IN ('PENDING', 'APPROVED') "
                        + "AND r.start_at < ? AND r.end_at > ?))"
                        + " AND (NOT EXISTS (SELECT 1 FROM maintenance_window m "
                        + "WHERE m.resource_id = v_resource.id "
                        + "AND m.status = 'SCHEDULED' "
                        + "AND m.start_at < ? AND m.end_at > ?))",
                where.toSql()
        );
        assertEquals(List.of(end, start, end, start), where.params());
    }
}