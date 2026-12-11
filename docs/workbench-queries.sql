-- HelpBridge: queries to run in MySQL Workbench (127.0.0.1:3307, helpbridge / helpbridge123)
-- Use them to show that the CRUD you do in the app really lands in MySQL.
USE helpbridge;

-- 1. Overview of the ecosystem
SELECT e.name AS enterprise, e.type, o.name AS organization, o.org_type,
       (SELECT COUNT(*) FROM user_account u WHERE u.organization_id = o.organization_id) AS members
FROM enterprise e JOIN organization o ON o.enterprise_id = e.enterprise_id
ORDER BY e.enterprise_id, o.organization_id;

-- 2. USERS: run after Create / Update / Delete in "Users" or "Technicians"
SELECT user_id, username, full_name, email, role, organization_id, active, created_at
FROM user_account ORDER BY user_id DESC;

-- 3. ASSETS: run after Create / Update / Delete in "Assets"
SELECT a.asset_id, a.asset_tag, a.name, a.category, a.status, u.full_name AS assigned_to, a.purchase_date
FROM asset a LEFT JOIN user_account u ON u.user_id = a.assigned_to
ORDER BY a.asset_id DESC;

-- 4. DEPARTMENTS / TEAMS: run after Create / Rename / Delete
SELECT * FROM organization ORDER BY organization_id DESC;

-- 5. WORK REQUESTS: the newest chain, with who sent it and where it went
SELECT w.request_id, w.request_type, w.status, w.priority, w.title,
       s.full_name AS sender, se.name AS sender_enterprise,
       o.name AS receiver_org, re.name AS receiver_enterprise,
       w.parent_id, w.estimated_cost, w.updated_at
FROM work_request w
JOIN user_account s  ON s.user_id = w.sender_id
JOIN organization so ON so.organization_id = s.organization_id
JOIN enterprise se   ON se.enterprise_id = so.enterprise_id
JOIN organization o  ON o.organization_id = w.receiver_org_id
JOIN enterprise re   ON re.enterprise_id = o.enterprise_id
ORDER BY w.request_id DESC LIMIT 20;

-- 6. Work requests that cross enterprises
SELECT w.request_type, COUNT(*) AS total
FROM work_request w
JOIN user_account s  ON s.user_id = w.sender_id
JOIN organization so ON so.organization_id = s.organization_id
JOIN organization o  ON o.organization_id = w.receiver_org_id
WHERE so.enterprise_id <> o.enterprise_id
GROUP BY w.request_type;

-- 7. Audit trail of one request (change the id)
SELECT h.created_at, u.full_name, h.action, h.note
FROM request_history h LEFT JOIN user_account u ON u.user_id = h.user_id
WHERE h.request_id = 2 ORDER BY h.history_id;

-- 8. Passwords are hashed, not stored in plain text
SELECT username, salt, password_hash FROM user_account LIMIT 3;
