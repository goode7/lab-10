package com.helpbridge.dao;

import com.helpbridge.config.Database;
import com.helpbridge.model.Role;
import com.helpbridge.model.UserAccount;
import com.helpbridge.service.PasswordUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class UserDao implements CrudDao<UserAccount> {

    /** Password data needed to check a login. */
    public record Credentials(int userId, String salt, String hash, boolean active) {
    }

    private static final String SELECT = """
            SELECT u.user_id, u.username, u.full_name, u.email, u.role, u.organization_id, u.active,
                   o.name AS org_name, e.enterprise_id, e.name AS enterprise_name
            FROM user_account u
            JOIN organization o ON o.organization_id = u.organization_id
            JOIN enterprise e ON e.enterprise_id = o.enterprise_id
            """;

    private static UserAccount map(ResultSet rs) throws SQLException {
        UserAccount u = new UserAccount();
        u.setId(rs.getInt("user_id"));
        u.setUsername(rs.getString("username"));
        u.setFullName(rs.getString("full_name"));
        u.setEmail(rs.getString("email"));
        u.setRole(Role.valueOf(rs.getString("role")));
        u.setOrganizationId(rs.getInt("organization_id"));
        u.setOrganizationName(rs.getString("org_name"));
        u.setEnterpriseId(rs.getInt("enterprise_id"));
        u.setEnterpriseName(rs.getString("enterprise_name"));
        u.setActive(rs.getBoolean("active"));
        return u;
    }

    private static List<UserAccount> list(Connection c, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<UserAccount> out = new ArrayList<>();
                while (rs.next()) {
                    out.add(map(rs));
                }
                return out;
            }
        }
    }

    /** Creates the user; the password is taken from {@link UserAccount#getPlainPassword()}. */
    @Override
    public UserAccount create(UserAccount u) {
        return Database.query(c -> {
            String salt = PasswordUtil.newSalt();
            try (PreparedStatement ps = c.prepareStatement("""
                    INSERT INTO user_account (username, password_hash, salt, full_name, email, role, organization_id, active)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?)""", Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, u.getUsername());
                ps.setString(2, PasswordUtil.hash(salt, u.getPlainPassword()));
                ps.setString(3, salt);
                ps.setString(4, u.getFullName());
                ps.setString(5, u.getEmail());
                ps.setString(6, u.getRole().name());
                ps.setInt(7, u.getOrganizationId());
                ps.setBoolean(8, u.isActive());
                ps.executeUpdate();
                u.setId(JdbcUtil.generatedKey(ps));
                u.setPlainPassword(null);
                return u;
            }
        });
    }

    @Override
    public Optional<UserAccount> findById(int id) {
        return Database.query(c -> list(c, SELECT + " WHERE u.user_id = ?", id).stream().findFirst());
    }

    @Override
    public List<UserAccount> findAll() {
        return Database.query(c -> list(c, SELECT + " ORDER BY u.full_name"));
    }

    public List<UserAccount> findByEnterprise(int enterpriseId) {
        return Database.query(c -> list(c, SELECT + " WHERE e.enterprise_id = ? ORDER BY u.full_name", enterpriseId));
    }

    public List<UserAccount> findByEnterpriseAndRole(int enterpriseId, Role role) {
        return Database.query(c -> list(c, SELECT + " WHERE e.enterprise_id = ? AND u.role = ? ORDER BY u.full_name",
                enterpriseId, role.name()));
    }

    public Optional<Credentials> findCredentials(String username) {
        return Database.query(c -> {
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT user_id, salt, password_hash, active FROM user_account WHERE username = ?")) {
                ps.setString(1, username);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        return Optional.<Credentials>empty();
                    }
                    return Optional.of(new Credentials(rs.getInt("user_id"), rs.getString("salt"),
                            rs.getString("password_hash"), rs.getBoolean("active")));
                }
            }
        });
    }

    /** Updates profile fields; also changes the password when {@code plainPassword} is filled in. */
    @Override
    public void update(UserAccount u) {
        Database.inTransaction(c -> {
            try (PreparedStatement ps = c.prepareStatement("""
                    UPDATE user_account SET full_name = ?, email = ?, role = ?, organization_id = ?, active = ?
                    WHERE user_id = ?""")) {
                ps.setString(1, u.getFullName());
                ps.setString(2, u.getEmail());
                ps.setString(3, u.getRole().name());
                ps.setInt(4, u.getOrganizationId());
                ps.setBoolean(5, u.isActive());
                ps.setInt(6, u.getId());
                ps.executeUpdate();
            }
            if (u.getPlainPassword() != null && !u.getPlainPassword().isEmpty()) {
                updatePassword(c, u.getId(), u.getPlainPassword());
                u.setPlainPassword(null);
            }
            return null;
        });
    }

    private static void updatePassword(Connection c, int userId, String password) throws SQLException {
        String salt = PasswordUtil.newSalt();
        try (PreparedStatement ps = c.prepareStatement(
                "UPDATE user_account SET password_hash = ?, salt = ? WHERE user_id = ?")) {
            ps.setString(1, PasswordUtil.hash(salt, password));
            ps.setString(2, salt);
            ps.setInt(3, userId);
            ps.executeUpdate();
        }
    }

    public void changePassword(int userId, String newPassword) {
        Database.query(c -> {
            updatePassword(c, userId, newPassword);
            return null;
        });
    }

    @Override
    public void delete(int id) {
        Database.query(c -> {
            try (PreparedStatement ps = c.prepareStatement("DELETE FROM user_account WHERE user_id = ?")) {
                ps.setInt(1, id);
                return ps.executeUpdate();
            }
        });
    }

    /** True when the user has sent or received work requests (so they cannot be deleted). */
    public boolean hasWorkRequests(int userId) {
        return Database.query(c -> {
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT COUNT(*) FROM work_request WHERE sender_id = ? OR receiver_id = ?")) {
                ps.setInt(1, userId);
                ps.setInt(2, userId);
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    return rs.getInt(1) > 0;
                }
            }
        });
    }
}
