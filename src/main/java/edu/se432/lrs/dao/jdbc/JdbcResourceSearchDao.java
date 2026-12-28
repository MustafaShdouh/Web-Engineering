package edu.se432.lrs.dao.jdbc;

import edu.se432.lrs.dao.ResourceSearchDao;
import edu.se432.lrs.search.SqlWhereBuilder;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class JdbcResourceSearchDao implements ResourceSearchDao {

    public JdbcResourceSearchDao() {
    }

    @Override
    public List<Long> findIds(Connection c, SqlWhereBuilder where, int limit, long offset) throws SQLException {
        String sql = "SELECT id FROM v_resource" + where.toSql()
                + " ORDER BY name, id LIMIT ? OFFSET ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            int nextIndex = where.bind(ps, 1);
            ps.setInt(nextIndex, limit);
            ps.setLong(nextIndex + 1, offset);
            List<Long> ids = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ids.add(rs.getLong("id"));
                }
            }
            return ids;
        }
    }

    @Override
    public long count(Connection c, SqlWhereBuilder where) throws SQLException {
        String sql = "SELECT COUNT(*) FROM v_resource" + where.toSql();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            where.bind(ps, 1);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0L;
            }
        }
    }
}