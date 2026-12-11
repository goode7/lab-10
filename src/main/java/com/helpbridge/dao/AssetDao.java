package com.helpbridge.dao;

import com.helpbridge.config.Database;
import com.helpbridge.model.Asset;
import com.helpbridge.model.AssetCategory;
import com.helpbridge.model.AssetStatus;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class AssetDao implements CrudDao<Asset> {

    private static final String SELECT = """
            SELECT a.*, u.full_name AS assigned_name
            FROM asset a
            LEFT JOIN user_account u ON u.user_id = a.assigned_to
            """;

    private static Asset map(ResultSet rs) throws SQLException {
        Asset a = new Asset();
        a.setId(rs.getInt("asset_id"));
        a.setAssetTag(rs.getString("asset_tag"));
        a.setName(rs.getString("name"));
        a.setCategory(AssetCategory.valueOf(rs.getString("category")));
        a.setStatus(AssetStatus.valueOf(rs.getString("status")));
        a.setAssignedToId(JdbcUtil.intOrNull(rs, "assigned_to"));
        a.setAssignedToName(rs.getString("assigned_name"));
        a.setEnterpriseId(rs.getInt("enterprise_id"));
        a.setPurchaseDate(JdbcUtil.date(rs, "purchase_date"));
        return a;
    }

    private static List<Asset> list(Connection c, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<Asset> out = new ArrayList<>();
                while (rs.next()) {
                    out.add(map(rs));
                }
                return out;
            }
        }
    }

    private static void bind(PreparedStatement ps, Asset a) throws SQLException {
        ps.setString(1, a.getAssetTag());
        ps.setString(2, a.getName());
        ps.setString(3, a.getCategory().name());
        ps.setString(4, a.getStatus().name());
        JdbcUtil.setInt(ps, 5, a.getAssignedToId());
        JdbcUtil.setDate(ps, 6, a.getPurchaseDate());
    }

    @Override
    public Asset create(Asset a) {
        return Database.query(c -> {
            try (PreparedStatement ps = c.prepareStatement("""
                    INSERT INTO asset (asset_tag, name, category, status, assigned_to, purchase_date, enterprise_id)
                    VALUES (?, ?, ?, ?, ?, ?, ?)""", Statement.RETURN_GENERATED_KEYS)) {
                bind(ps, a);
                ps.setInt(7, a.getEnterpriseId());
                ps.executeUpdate();
                a.setId(JdbcUtil.generatedKey(ps));
                return a;
            }
        });
    }

    @Override
    public Optional<Asset> findById(int id) {
        return Database.query(c -> list(c, SELECT + " WHERE a.asset_id = ?", id).stream().findFirst());
    }

    @Override
    public List<Asset> findAll() {
        return Database.query(c -> list(c, SELECT + " ORDER BY a.asset_tag"));
    }

    public List<Asset> findByEnterprise(int enterpriseId) {
        return Database.query(c -> list(c, SELECT + " WHERE a.enterprise_id = ? ORDER BY a.asset_tag", enterpriseId));
    }

    public List<Asset> findByAssignedUser(int userId) {
        return Database.query(c -> list(c, SELECT + " WHERE a.assigned_to = ? ORDER BY a.asset_tag", userId));
    }

    @Override
    public void update(Asset a) {
        Database.query(c -> {
            try (PreparedStatement ps = c.prepareStatement("""
                    UPDATE asset SET asset_tag = ?, name = ?, category = ?, status = ?, assigned_to = ?, purchase_date = ?
                    WHERE asset_id = ?""")) {
                bind(ps, a);
                ps.setInt(7, a.getId());
                return ps.executeUpdate();
            }
        });
    }

    @Override
    public void delete(int id) {
        Database.query(c -> {
            try (PreparedStatement ps = c.prepareStatement("DELETE FROM asset WHERE asset_id = ?")) {
                ps.setInt(1, id);
                return ps.executeUpdate();
            }
        });
    }
}
