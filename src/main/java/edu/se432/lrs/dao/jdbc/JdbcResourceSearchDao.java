package edu.se432.lrs.dao.jdbc;

import edu.se432.lrs.dao.ResourceSearchDao;
import edu.se432.lrs.search.SqlWhereBuilder;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;

/** JDBC implementation of {@link ResourceSearchDao}. Never opens, commits or closes the connection. */
public class JdbcResourceSearchDao implements ResourceSearchDao {

    @Override
    public List<Long> findIds(Connection c, SqlWhereBuilder where, int limit, int offset) throws SQLException {
       String whereSql = where == null ? "" : where.toSql();
        String sql = "SELECT id FROM v_resource" + whereSql
                + " ORDER BY LOWER(name), id LIMIT ? OFFSET ?";

        List<Long> ids = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            int next = where == null ? 1 : where.bind(ps, 1);
            ps.setInt(next++, limit);
            ps.setInt(next, offset);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ids.add(rs.getLong("id"));
                }
            }
        }
        return ids;
    }

    @Override
    public long count(Connection c, SqlWhereBuilder where) throws SQLException {
        String whereSql = where == null ? "" : where.toSql();
        String sql = "SELECT COUNT(*) FROM v_resource" + whereSql;

        try (PreparedStatement ps = c.prepareStatement(sql)) {
            if (where != null) {
                where.bind(ps, 1);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0L;
            }
        }
    }
}