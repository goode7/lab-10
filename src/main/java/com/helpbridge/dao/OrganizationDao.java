package com.helpbridge.dao;

import com.helpbridge.config.Database;
import com.helpbridge.model.OrgType;
import com.helpbridge.model.Organization;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class OrganizationDao implements CrudDao<Organization> {

    private static final String SELECT = """
            SELECT o.*, e.name AS enterprise_name,
                   (SELECT COUNT(*) FROM user_account u WHERE u.organization_id = o.organization_id) AS member_count
            FROM organization o
            JOIN enterprise e ON e.enterprise_id = o.enterprise_id
            """;

    private static Organization map(ResultSet rs) throws SQLException {
        Organization o = new Organization();
        o.setId(rs.getInt("organization_id"));
        o.setEnterpriseId(rs.getInt("enterprise_id"));
        o.setEnterpriseName(rs.getString("enterprise_name"));
        o.setName(rs.getString("name"));
        o.setType(OrgType.valueOf(rs.getString("org_type")));
        o.setMemberCount(rs.getInt("member_count"));
        return o;
    }

    private static List<Organization> list(Connection c, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<Organization> out = new ArrayList<>();
                while (rs.next()) {
                    out.add(map(rs));
                }
                return out;
            }
        }
    }

    @Override
    public Organization create(Organization o) {
        return Database.query(c -> {
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO organization (enterprise_id, name, org_type) VALUES (?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, o.getEnterpriseId());
                ps.setString(2, o.getName());
                ps.setString(3, o.getType().name());
                ps.executeUpdate();
                o.setId(JdbcUtil.generatedKey(ps));
                return o;
            }
        });
    }

    @Override
    public Optional<Organization> findById(int id) {
        return Database.query(c -> list(c, SELECT + " WHERE o.organization_id = ?", id).stream().findFirst());
    }

    @Override
    public List<Organization> findAll() {
        return Database.query(c -> list(c, SELECT + " ORDER BY e.name, o.name"));
    }

    public List<Organization> findByEnterprise(int enterpriseId) {
        return Database.query(c -> list(c, SELECT + " WHERE o.enterprise_id = ? ORDER BY o.name", enterpriseId));
    }

    /** All organizations of one type across every enterprise, e.g. every service desk in the ecosystem. */
    public List<Organization> findByType(OrgType type) {
        return Database.query(c -> list(c, SELECT + " WHERE o.org_type = ? ORDER BY e.name, o.name", type.name()));
    }

    public Optional<Organization> findFirst(int enterpriseId, OrgType type) {
        return Database.query(c -> list(c, SELECT + " WHERE o.enterprise_id = ? AND o.org_type = ? ORDER BY o.organization_id",
                enterpriseId, type.name()).stream().findFirst());
    }

    @Override
    public void update(Organization o) {
        Database.query(c -> {
            try (PreparedStatement ps = c.prepareStatement(
                    "UPDATE organization SET name = ?, org_type = ? WHERE organization_id = ?")) {
                ps.setString(1, o.getName());
                ps.setString(2, o.getType().name());
                ps.setInt(3, o.getId());
                return ps.executeUpdate();
            }
        });
    }

    @Override
    public void delete(int id) {
        Database.query(c -> {
            try (PreparedStatement ps = c.prepareStatement("DELETE FROM organization WHERE organization_id = ?")) {
                ps.setInt(1, id);
                return ps.executeUpdate();
            }
        });
    }
}
