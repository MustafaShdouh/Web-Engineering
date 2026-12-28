package edu.se432.lrs.dao;

import edu.se432.lrs.search.SqlWhereBuilder;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

public interface ResourceSearchDao {
    List<Long> findIds(Connection c, SqlWhereBuilder where, int limit, long offset) throws SQLException;

    long count(Connection c, SqlWhereBuilder where) throws SQLException;
}