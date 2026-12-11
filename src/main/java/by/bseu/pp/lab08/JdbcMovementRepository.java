package by.bseu.pp.lab08;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
public final class JdbcMovementRepository implements MovementRepository {
    private Movement mapRow(ResultSet rs) throws SQLException {
        return new Movement(rs.getLong("id"),rs.getString("operation_code"),rs.getLong("source_id"),
                rs.getLong("target_id"),rs.getInt("quantity"));
    }

    @Override public Movement insert(Connection connection,String code,long sourceId,long targetId,int quantity)
            throws SQLException {
        Checks.connection(connection);Checks.transfer(sourceId,targetId,quantity,code);
        String sql = "INSERT INTO movements (operation_code, source_id, target_id, quantity) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1,code);
            ps.setLong(2, sourceId);
            ps.setLong(3, targetId);
            ps.setInt(4, quantity);

            int rows = ps.executeUpdate();
            if (rows != 1) {
                throw new SQLException("Expected 1 inserted row, got " + rows);
            }

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Generated key was not returned");
                }
                long id = keys.getLong(1);
                return new Movement(id, code,
                        sourceId, targetId, quantity);
            }
        }
    }

    @Override public List<Movement> findAll(Connection connection) throws SQLException {
        Checks.connection(connection);
        String sql = "SELECT id, operation_code, source_id, target_id, quantity FROM movements ORDER BY id";
        List<Movement> result = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.add(mapRow(rs));
            }
        }
        return result;
    }
}
