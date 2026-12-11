package com.helpbridge.dao;

import com.helpbridge.config.Database;
import com.helpbridge.model.Enterprise;
import com.helpbridge.model.EnterpriseType;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class EnterpriseDao implements CrudDao<Enterprise> {

    private static Enterprise map(ResultSet rs) throws SQLException {
        return new Enterprise(rs.getInt("enterprise_id"), rs.getString("name"),
                EnterpriseType.valueOf(rs.getString("type")), rs.getString("city"));
    }

    @Override
    public Enterprise create(Enterprise e) {
        return Database.query(c -> {
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO enterprise (name, type, city) VALUES (?, ?, ?)", Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, e.getName());
                ps.setString(2, e.getType().name());
                ps.setString(3, e.getCity());
                ps.executeUpdate();
                e.setId(JdbcUtil.generatedKey(ps));
                return e;
            }
        });
    }

    @Override
    public Optional<Enterprise> findById(int id) {
        return Database.query(c -> {
            try (PreparedStatement ps = c.prepareStatement("SELECT * FROM enterprise WHERE enterprise_id = ?")) {
                ps.setInt(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? Optional.of(map(rs)) : Optional.<Enterprise>empty();
                }
            }
        });
    }

    @Override
    public List<Enterprise> findAll() {
        return Database.query(c -> {
            List<Enterprise> list = new ArrayList<>();
            try (PreparedStatement ps = c.prepareStatement("SELECT * FROM enterprise ORDER BY name");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(map(rs));
                }
            }
            return list;
        });
    }

    @Override
    public void update(Enterprise e) {
        Database.query(c -> {
            try (PreparedStatement ps = c.prepareStatement(
                    "UPDATE enterprise SET name = ?, type = ?, city = ? WHERE enterprise_id = ?")) {
                ps.setString(1, e.getName());
                ps.setString(2, e.getType().name());
                ps.setString(3, e.getCity());
                ps.setInt(4, e.getId());
                return ps.executeUpdate();
            }
        });
    }

    @Override
    public void delete(int id) {
        Database.query(c -> {
            try (PreparedStatement ps = c.prepareStatement("DELETE FROM enterprise WHERE enterprise_id = ?")) {
                ps.setInt(1, id);
                return ps.executeUpdate();
            }
        });
    }
}
