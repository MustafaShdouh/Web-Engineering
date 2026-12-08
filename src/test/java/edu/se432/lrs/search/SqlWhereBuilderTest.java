package edu.se432.lrs.search;

import edu.se432.lrs.model.MaintenanceStatus;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SqlWhereBuilderTest {

    @Test
    void emptyBuilderProducesEmptySqlAndNoParams() {
        SqlWhereBuilder builder = new SqlWhereBuilder();

        assertEquals("", builder.toSql());
        assertTrue(builder.params().isEmpty());
    }

    @Test
    void ignoresNullAndBlankFragments() {
        SqlWhereBuilder builder = new SqlWhereBuilder()
                .and(null, "ignored")
                .and("   ", 123);

        assertEquals("", builder.toSql());
        assertTrue(builder.params().isEmpty());
    }

    @Test
    void chainsMultipleFragmentsWithWhereAndParentheses() {
        SqlWhereBuilder builder = new SqlWhereBuilder()
                .and("active = ?", true)
                .and("capacity >= ?", 20)
                .and("LOWER(name) LIKE ?", "%chem%");

        assertEquals(
                " WHERE (active = ?) AND (capacity >= ?) AND (LOWER(name) LIKE ?)",
                builder.toSql()
        );
        assertEquals(List.of(true, 20, "%chem%"), builder.params());
        assertThrows(UnsupportedOperationException.class, () -> builder.params().add("x"));
    }

    @Test
    void bindSetsStringsForEnumsAndObjectsForRegularValues() throws SQLException {
        SqlWhereBuilder builder = new SqlWhereBuilder()
                .and("status = ?", MaintenanceStatus.SCHEDULED)
                .and("resource_id = ?", 42L)
                .and("building = ?", "Engineering");

        Map<Integer, Object> boundStrings = new LinkedHashMap<>();
        Map<Integer, Object> boundObjects = new LinkedHashMap<>();

        PreparedStatement ps = (PreparedStatement) Proxy.newProxyInstance(
                PreparedStatement.class.getClassLoader(),
                new Class<?>[]{PreparedStatement.class},
                (proxy, method, args) -> {
                    if ("setString".equals(method.getName())) {
                        boundStrings.put((Integer) args[0], args[1]);
                    } else if ("setObject".equals(method.getName())) {
                        boundObjects.put((Integer) args[0], args[1]);
                    }
                    return null;
                }
        );

        int nextIndex = builder.bind(ps, 1);

        assertEquals(4, nextIndex);
        assertEquals(Map.of(1, "SCHEDULED"), boundStrings);
        assertEquals(Map.of(2, 42L, 3, "Engineering"), boundObjects);
    }
}