package com.helpbridge.dao;

import com.helpbridge.config.Database;
import com.helpbridge.model.HistoryEntry;
import com.helpbridge.model.RequestType;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

/** Reads and writes the audit trail of work requests. */
public class HistoryDao {

    public void add(Connection c, int requestId, Integer userId, String action, String note) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO request_history (request_id, user_id, action, note) VALUES (?, ?, ?, ?)")) {
            ps.setInt(1, requestId);
            JdbcUtil.setInt(ps, 2, userId);
            ps.setString(3, action);
            ps.setString(4, note == null ? null : note.length() > 500 ? note.substring(0, 497) + "..." : note);
            ps.executeUpdate();
        }
    }

    /** History of several requests (for example a whole request chain), oldest first. */
    public List<HistoryEntry> findForRequests(Collection<Integer> requestIds) {
        if (requestIds.isEmpty()) {
            return List.of();
        }
        String in = requestIds.stream().map(id -> "?").collect(Collectors.joining(","));
        return Database.query(c -> {
            try (PreparedStatement ps = c.prepareStatement("""
                    SELECT h.*, u.full_name, w.request_type
                    FROM request_history h
                    JOIN work_request w ON w.request_id = h.request_id
                    LEFT JOIN user_account u ON u.user_id = h.user_id
                    WHERE h.request_id IN (""" + in + ") ORDER BY h.created_at, h.history_id")) {
                int i = 1;
                for (Integer id : requestIds) {
                    ps.setInt(i++, id);
                }
                try (ResultSet rs = ps.executeQuery()) {
                    List<HistoryEntry> out = new ArrayList<>();
                    while (rs.next()) {
                        String name = rs.getString("full_name");
                        out.add(new HistoryEntry(rs.getInt("request_id"),
                                RequestType.valueOf(rs.getString("request_type")),
                                name == null ? "System" : name,
                                rs.getString("action"), rs.getString("note"),
                                JdbcUtil.dateTime(rs, "created_at")));
                    }
                    return out;
                }
            }
        });
    }
}
