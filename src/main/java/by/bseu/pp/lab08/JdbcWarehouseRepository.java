package by.bseu.pp.lab08;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
public final class JdbcWarehouseRepository implements WarehouseRepository {
    private Warehouse mapRow(ResultSet rs) throws SQLException {
        return new Warehouse(rs.getLong("id"),rs.getString("name"),rs.getInt("quantity"));
    }

    @Override public Optional<Warehouse> findById(Connection connection,long id) throws SQLException {
        Checks.connection(connection);Checks.id(id);
        String sql = "SELECT id, name, quantity FROM warehouses WHERE id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
                return Optional.empty();
            }
        }
    }

    @Override public List<Warehouse> findAll(Connection connection) throws SQLException {
        Checks.connection(connection);
        String sql = "SELECT id, name, quantity FROM warehouses ORDER BY id";
        List<Warehouse> result = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.add(mapRow(rs));
            }
        }
        return result;
    }

    @Override public boolean decrease(Connection connection,long id,int quantity) throws SQLException {
        Checks.connection(connection);Checks.id(id);Checks.quantity(quantity);
        String sql = "UPDATE warehouses SET quantity = quantity - ? WHERE id = ? AND quantity >= ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, quantity);
            ps.setLong(2, id);
            ps.setInt(3, quantity);
            return ps.executeUpdate() == 1;
        }
    }

    @Override public boolean increase(Connection connection,long id,int quantity) throws SQLException {
        Checks.connection(connection);Checks.id(id);Checks.quantity(quantity);
        String sql = "UPDATE warehouses SET quantity = quantity + ? WHERE id = ? AND quantity <= ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, quantity);
            ps.setLong(2, id);
            ps.setInt(3, Integer.MAX_VALUE - quantity);
            return ps.executeUpdate() == 1;
        }
    }
}
