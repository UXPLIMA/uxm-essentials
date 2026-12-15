package com.uxplima.uxmessentials.migration.convert.jdbc;

import java.sql.ResultSet;
import java.sql.SQLException;

@FunctionalInterface
public interface RowMapper<R> {

    R map(ResultSet row) throws SQLException;
}
