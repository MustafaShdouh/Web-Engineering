package edu.se432.lrs.search;

import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class SqlWhereBuilder {
    private final List<String> fragments = new ArrayList<>();
    private final List<Object> values = new ArrayList<>();

    public SqlWhereBuilder and(String fragment, Object... params) {
        if (fragment != null && !fragment.isBlank()) {
            fragments.add(fragment);
            if (params != null) {
                Collections.addAll(values, params);
            }
        }
        return this;
    }

    public String toSql() {
        if (fragments.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder(" WHERE ");
        for (int i = 0; i < fragments.size(); i++) {
            if (i > 0) {
                sb.append(" AND ");
            }
            sb.append('(').append(fragments.get(i)).append(')');
        }
        return sb.toString();
    }

    public List<Object> params() {
        return Collections.unmodifiableList(values);
    }

    public int bind(PreparedStatement ps, int startIndex) throws SQLException {
        int idx = startIndex;
        for (Object val : values) {
            if (val instanceof Enum<?> e) {
                ps.setString(idx++, e.name());
            } else {
                ps.setObject(idx++, val);
            }
        }
        return idx;
    }
}