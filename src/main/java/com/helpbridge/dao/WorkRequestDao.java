package com.helpbridge.dao;

import com.helpbridge.config.Database;
import com.helpbridge.exception.ValidationException;
import com.helpbridge.model.Priority;
import com.helpbridge.model.RequestCategory;
import com.helpbridge.model.RequestStatus;
import com.helpbridge.model.RequestType;
import com.helpbridge.model.WorkRequest;
import com.helpbridge.model.WorkRequestFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Optional;

/** Data access for all five kinds of work request (one table, mapped to the right subclass). */
public class WorkRequestDao {

    private static final String SELECT = """
            SELECT w.*,
                   s.full_name AS sender_name, s.organization_id AS sender_org_id, so.name AS sender_org_name,
                   se.enterprise_id AS sender_ent_id, se.name AS sender_ent_name,
                   r.full_name AS receiver_name, ro.name AS receiver_org_name,
                   re.enterprise_id AS receiver_ent_id, re.name AS receiver_ent_name,
                   a.asset_tag
            FROM work_request w
            JOIN user_account s  ON s.user_id = w.sender_id
            JOIN organization so ON so.organization_id = s.organization_id
            JOIN enterprise se   ON se.enterprise_id = so.enterprise_id
            LEFT JOIN user_account r ON r.user_id = w.receiver_id
            JOIN organization ro ON ro.organization_id = w.receiver_org_id
            JOIN enterprise re   ON re.enterprise_id = ro.enterprise_id
            LEFT JOIN asset a    ON a.asset_id = w.asset_id
            """;

    private static final String ORDER = " ORDER BY w.updated_at DESC, w.request_id DESC";

    private static WorkRequest map(ResultSet rs) throws SQLException {
        WorkRequest w = WorkRequestFactory.create(RequestType.valueOf(rs.getString("request_type")));
        w.setId(rs.getInt("request_id"));
        w.setTitle(rs.getString("title"));
        w.setDescription(rs.getString("description"));
        w.setPriority(Priority.valueOf(rs.getString("priority")));
        w.setStatus(RequestStatus.valueOf(rs.getString("status")));
        w.setCategory(RequestCategory.valueOf(rs.getString("category")));
        w.setSenderId(rs.getInt("sender_id"));
        w.setSenderName(rs.getString("sender_name"));
        w.setSenderOrgId(rs.getInt("sender_org_id"));
        w.setSenderOrgName(rs.getString("sender_org_name"));
        w.setSenderEnterpriseId(rs.getInt("sender_ent_id"));
        w.setSenderEnterpriseName(rs.getString("sender_ent_name"));
        w.setReceiverId(JdbcUtil.intOrNull(rs, "receiver_id"));
        w.setReceiverName(rs.getString("receiver_name"));
        w.setReceiverOrgId(rs.getInt("receiver_org_id"));
        w.setReceiverOrgName(rs.getString("receiver_org_name"));
        w.setReceiverEnterpriseId(rs.getInt("receiver_ent_id"));
        w.setReceiverEnterpriseName(rs.getString("receiver_ent_name"));
        w.setParentId(JdbcUtil.intOrNull(rs, "parent_id"));
        w.setAssetId(JdbcUtil.intOrNull(rs, "asset_id"));
        w.setAssetTag(rs.getString("asset_tag"));
        w.setEstimatedCost(rs.getBigDecimal("estimated_cost"));
        w.setResolutionNote(rs.getString("resolution_note"));
        w.setCreatedAt(JdbcUtil.dateTime(rs, "created_at"));
        w.setUpdatedAt(JdbcUtil.dateTime(rs, "updated_at"));
        w.setResolvedAt(JdbcUtil.dateTime(rs, "resolved_at"));
        return w;
    }

    private static List<WorkRequest> list(Connection c, String where, Object... params) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(SELECT + where + ORDER)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<WorkRequest> out = new ArrayList<>();
                while (rs.next()) {
                    out.add(map(rs));
                }
                return out;
            }
        }
    }

    // ------------------------------------------------------------------ writes (inside a transaction)

    public WorkRequest insert(Connection c, WorkRequest w) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("""
                INSERT INTO work_request (request_type, title, description, priority, status, category,
                    sender_id, receiver_id, receiver_org_id, parent_id, asset_id, estimated_cost, resolution_note)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)""", Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, w.getType().name());
            ps.setString(2, w.getTitle());
            ps.setString(3, w.getDescription());
            ps.setString(4, w.getPriority().name());
            ps.setString(5, w.getStatus().name());
            ps.setString(6, w.getCategory().name());
            ps.setInt(7, w.getSenderId());
            JdbcUtil.setInt(ps, 8, w.getReceiverId());
            ps.setInt(9, w.getReceiverOrgId());
            JdbcUtil.setInt(ps, 10, w.getParentId());
            JdbcUtil.setInt(ps, 11, w.getAssetId());
            JdbcUtil.setDecimal(ps, 12, w.getEstimatedCost());
            ps.setString(13, w.getResolutionNote());
            ps.executeUpdate();
            w.setId(JdbcUtil.generatedKey(ps));
            return w;
        }
    }

    /** Saves the fields that change during a request's life cycle. */
    public void update(Connection c, WorkRequest w) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("""
                UPDATE work_request SET status = ?, priority = ?, receiver_id = ?, resolution_note = ?, resolved_at = ?
                WHERE request_id = ?""")) {
            ps.setString(1, w.getStatus().name());
            ps.setString(2, w.getPriority().name());
            JdbcUtil.setInt(ps, 3, w.getReceiverId());
            ps.setString(4, w.getResolutionNote());
            JdbcUtil.setDateTime(ps, 5, w.getResolvedAt());
            ps.setInt(6, w.getId());
            ps.executeUpdate();
        }
    }

    // ------------------------------------------------------------------ reads

    /** Loads a request inside a transaction and locks the row so two users cannot change it at once. */
    public WorkRequest lock(Connection c, int id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT request_id FROM work_request WHERE request_id = ? FOR UPDATE")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new ValidationException("Work request #" + id + " no longer exists.");
                }
            }
        }
        return list(c, " WHERE w.request_id = ?", id).get(0);
    }

    public List<WorkRequest> children(Connection c, int parentId, RequestType type) throws SQLException {
        return list(c, " WHERE w.parent_id = ? AND w.request_type = ?", parentId, type.name());
    }

    public Optional<WorkRequest> findById(int id) {
        return Database.query(c -> list(c, " WHERE w.request_id = ?", id).stream().findFirst());
    }

    public List<WorkRequest> findBySender(int userId, RequestType type) {
        return Database.query(c -> list(c, " WHERE w.sender_id = ? AND w.request_type = ?", userId, type.name()));
    }

    public List<WorkRequest> findBySenderOrg(int orgId, RequestType type) {
        return Database.query(c -> list(c, " WHERE s.organization_id = ? AND w.request_type = ?", orgId, type.name()));
    }

    public List<WorkRequest> findByReceiver(int userId, RequestType type) {
        return Database.query(c -> list(c, " WHERE w.receiver_id = ? AND w.request_type = ?", userId, type.name()));
    }

    public List<WorkRequest> findByReceiverOrg(int orgId, RequestType type) {
        return Database.query(c -> list(c, " WHERE w.receiver_org_id = ? AND w.request_type = ?", orgId, type.name()));
    }

    /** The whole chain a request belongs to: its root and every request created from it, in id order. */
    public List<WorkRequest> findChain(int requestId) {
        return Database.query(c -> {
            List<WorkRequest> found = list(c, " WHERE w.request_id = ?", requestId);
            if (found.isEmpty()) {
                return List.<WorkRequest>of();
            }
            WorkRequest root = found.get(0);
            int guard = 0;
            while (root.getParentId() != null && guard++ < 20) {
                List<WorkRequest> parent = list(c, " WHERE w.request_id = ?", root.getParentId());
                if (parent.isEmpty()) {
                    break;
                }
                root = parent.get(0);
            }
            List<WorkRequest> chain = new ArrayList<>();
            Deque<WorkRequest> queue = new ArrayDeque<>();
            queue.add(root);
            while (!queue.isEmpty() && chain.size() < 200) {
                WorkRequest current = queue.poll();
                chain.add(current);
                queue.addAll(list(c, " WHERE w.parent_id = ?", current.getId()));
            }
            chain.sort((a, b) -> Integer.compare(a.getId(), b.getId()));
            return chain;
        });
    }
}
