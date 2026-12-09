package edu.se432.lrs.dao.jdbc;

import edu.se432.lrs.dao.ResourceSearchDao;
import edu.se432.lrs.search.SqlWhereBuilder;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

/** JDBC implementation of {@link ResourceSearchDao}. Never opens, commits or closes the connection. */
public class JdbcResourceSearchDao implements ResourceSearchDao {

    @Override
    public List<Long> findIds(Connection c, SqlWhereBuilder where, int limit, int offset) throws SQLException {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    @Override
    public long count(Connection c, SqlWhereBuilder where) throws SQLException {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}