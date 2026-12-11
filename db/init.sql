-- =====================================================================
-- HelpBridge IT Support Ecosystem - database schema and demo data
-- Runs automatically the first time the Docker MySQL container starts.
-- Demo password for every account: Pass@123
-- =====================================================================
CREATE DATABASE IF NOT EXISTS helpbridge;
USE helpbridge;

-- ---------------------------------------------------------------------
-- Ecosystem structure: Enterprise -> Organization -> UserAccount
-- ---------------------------------------------------------------------
CREATE TABLE enterprise (
    enterprise_id   INT AUTO_INCREMENT PRIMARY KEY,
    name            VARCHAR(100) NOT NULL UNIQUE,
    type            VARCHAR(20)  NOT NULL,              -- CLIENT | PROVIDER
    city            VARCHAR(60),
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE organization (
    organization_id INT AUTO_INCREMENT PRIMARY KEY,
    enterprise_id   INT          NOT NULL,
    name            VARCHAR(100) NOT NULL,
    org_type        VARCHAR(30)  NOT NULL,              -- CLIENT_IT | CLIENT_DEPARTMENT | SERVICE_DESK | FIELD_SUPPORT
    CONSTRAINT uq_org_name UNIQUE (enterprise_id, name),
    CONSTRAINT fk_org_enterprise FOREIGN KEY (enterprise_id)
        REFERENCES enterprise (enterprise_id) ON DELETE CASCADE
);

CREATE TABLE user_account (
    user_id         INT AUTO_INCREMENT PRIMARY KEY,
    username        VARCHAR(50)  NOT NULL UNIQUE,
    password_hash   CHAR(64)     NOT NULL,              -- SHA-256(salt + password), hex
    salt            VARCHAR(32)  NOT NULL,
    full_name       VARCHAR(100) NOT NULL,
    email           VARCHAR(120) NOT NULL,
    role            VARCHAR(30)  NOT NULL,              -- EMPLOYEE | CLIENT_ADMIN | SERVICE_MANAGER | TECHNICIAN
    organization_id INT          NOT NULL,
    active          BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_user_org FOREIGN KEY (organization_id)
        REFERENCES organization (organization_id) ON DELETE RESTRICT
);

-- ---------------------------------------------------------------------
-- IT assets owned by a client company
-- ---------------------------------------------------------------------
CREATE TABLE asset (
    asset_id        INT AUTO_INCREMENT PRIMARY KEY,
    asset_tag       VARCHAR(30)  NOT NULL UNIQUE,
    name            VARCHAR(100) NOT NULL,
    category        VARCHAR(20)  NOT NULL,              -- LAPTOP | DESKTOP | PRINTER | NETWORK | PHONE | SOFTWARE | OTHER
    status          VARCHAR(20)  NOT NULL,              -- IN_USE | IN_REPAIR | SPARE | RETIRED
    assigned_to     INT NULL,
    enterprise_id   INT NOT NULL,
    purchase_date   DATE NULL,
    CONSTRAINT fk_asset_user FOREIGN KEY (assigned_to)
        REFERENCES user_account (user_id) ON DELETE SET NULL,
    CONSTRAINT fk_asset_enterprise FOREIGN KEY (enterprise_id)
        REFERENCES enterprise (enterprise_id) ON DELETE CASCADE
);

-- ---------------------------------------------------------------------
-- Work requests: every message that moves work between people,
-- organizations and enterprises. parent_id links a request to the
-- request that caused it (Support -> Service -> Assignment / Parts / Confirmation).
-- ---------------------------------------------------------------------
CREATE TABLE work_request (
    request_id      INT AUTO_INCREMENT PRIMARY KEY,
    request_type    VARCHAR(30)  NOT NULL,              -- SUPPORT | SERVICE | ASSIGNMENT | PARTS_APPROVAL | CONFIRMATION
    title           VARCHAR(150) NOT NULL,
    description     TEXT,
    priority        VARCHAR(10)  NOT NULL,
    status          VARCHAR(20)  NOT NULL,
    category        VARCHAR(30)  NOT NULL,
    sender_id       INT          NOT NULL,
    receiver_id     INT NULL,                           -- the person handling it (NULL = anyone in receiver_org)
    receiver_org_id INT          NOT NULL,
    parent_id       INT NULL,
    asset_id        INT NULL,
    estimated_cost  DECIMAL(10,2) NULL,
    resolution_note TEXT NULL,
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    resolved_at     TIMESTAMP NULL,
    CONSTRAINT fk_wr_sender FOREIGN KEY (sender_id)
        REFERENCES user_account (user_id) ON DELETE RESTRICT,
    CONSTRAINT fk_wr_receiver FOREIGN KEY (receiver_id)
        REFERENCES user_account (user_id) ON DELETE RESTRICT,
    CONSTRAINT fk_wr_receiver_org FOREIGN KEY (receiver_org_id)
        REFERENCES organization (organization_id) ON DELETE RESTRICT,
    CONSTRAINT fk_wr_parent FOREIGN KEY (parent_id)
        REFERENCES work_request (request_id) ON DELETE CASCADE,
    CONSTRAINT fk_wr_asset FOREIGN KEY (asset_id)
        REFERENCES asset (asset_id) ON DELETE SET NULL
);

CREATE INDEX idx_wr_receiver_org ON work_request (receiver_org_id, request_type);
CREATE INDEX idx_wr_sender       ON work_request (sender_id, request_type);
CREATE INDEX idx_wr_parent       ON work_request (parent_id);

-- Audit trail of every action taken on a work request
CREATE TABLE request_history (
    history_id      INT AUTO_INCREMENT PRIMARY KEY,
    request_id      INT          NOT NULL,
    user_id         INT NULL,
    action          VARCHAR(40)  NOT NULL,
    note            VARCHAR(500),
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_hist_request FOREIGN KEY (request_id)
        REFERENCES work_request (request_id) ON DELETE CASCADE,
    CONSTRAINT fk_hist_user FOREIGN KEY (user_id)
        REFERENCES user_account (user_id) ON DELETE SET NULL
);

-- =====================================================================
-- Demo data
-- =====================================================================
INSERT INTO enterprise (enterprise_id, name, type, city) VALUES
 (1, 'Northwind Retail Inc.',   'CLIENT',   'Toronto'),
 (2, 'TechServe IT Solutions',  'PROVIDER', 'Toronto');

INSERT INTO organization (organization_id, enterprise_id, name, org_type) VALUES
 (1, 1, 'IT Department',   'CLIENT_IT'),
 (2, 1, 'Sales',           'CLIENT_DEPARTMENT'),
 (3, 1, 'Finance',         'CLIENT_DEPARTMENT'),
 (4, 1, 'Human Resources', 'CLIENT_DEPARTMENT'),
 (5, 2, 'Service Desk',    'SERVICE_DESK'),
 (6, 2, 'Field Support',   'FIELD_SUPPORT');

-- Every demo password is Pass@123
INSERT INTO user_account (user_id, username, salt, password_hash, full_name, email, role, organization_id) VALUES
 (1, 'carol.admin', 'a1f3c9e2b7d40815', SHA2(CONCAT('a1f3c9e2b7d40815', 'Pass@123'), 256), 'Carol Nguyen', 'carol.nguyen@northwind.example', 'CLIENT_ADMIN',    1),
 (2, 'alice.emp',   'b2e4d6f8a1c30927', SHA2(CONCAT('b2e4d6f8a1c30927', 'Pass@123'), 256), 'Alice Martin', 'alice.martin@northwind.example', 'EMPLOYEE',        2),
 (3, 'brian.emp',   'c3f5e7a9b2d41038', SHA2(CONCAT('c3f5e7a9b2d41038', 'Pass@123'), 256), 'Brian Okafor', 'brian.okafor@northwind.example', 'EMPLOYEE',        3),
 (4, 'hana.emp',    'd4a6f8b1c3e52149', SHA2(CONCAT('d4a6f8b1c3e52149', 'Pass@123'), 256), 'Hana Sato',    'hana.sato@northwind.example',    'EMPLOYEE',        4),
 (5, 'david.mgr',   'e5b7a9c2d4f6325a', SHA2(CONCAT('e5b7a9c2d4f6325a', 'Pass@123'), 256), 'David Chen',   'david.chen@techserve.example',   'SERVICE_MANAGER', 5),
 (6, 'erin.tech',   'f6c8b1d3e5a7436b', SHA2(CONCAT('f6c8b1d3e5a7436b', 'Pass@123'), 256), 'Erin Walsh',   'erin.walsh@techserve.example',   'TECHNICIAN',      6),
 (7, 'frank.tech',  'a7d9c2e4f6b8547c', SHA2(CONCAT('a7d9c2e4f6b8547c', 'Pass@123'), 256), 'Frank Osei',   'frank.osei@techserve.example',   'TECHNICIAN',      6);

INSERT INTO asset (asset_id, asset_tag, name, category, status, assigned_to, enterprise_id, purchase_date) VALUES
 (1, 'NW-LT-001', 'Dell Latitude 7440',         'LAPTOP',  'IN_USE',    2,    1, '2024-03-12'),
 (2, 'NW-LT-002', 'MacBook Air M2',             'LAPTOP',  'IN_USE',    3,    1, '2023-11-02'),
 (3, 'NW-DT-003', 'HP EliteDesk 800 G6',        'DESKTOP', 'IN_REPAIR', 4,    1, '2022-06-20'),
 (4, 'NW-PR-004', 'HP LaserJet Pro (Sales)',    'PRINTER', 'IN_USE',    NULL, 1, '2021-09-15'),
 (5, 'NW-NW-005', 'Cisco Meraki MS120 Switch',  'NETWORK', 'IN_USE',    NULL, 1, '2023-01-30'),
 (6, 'NW-LT-006', 'Lenovo ThinkPad T14',        'LAPTOP',  'SPARE',     NULL, 1, '2024-08-05'),
 (7, 'NW-PH-007', 'iPhone 14',                  'PHONE',   'IN_USE',    2,    1, '2023-10-10');

-- Chain A: fully completed flow (support -> service -> assignment -> parts -> confirmation)
INSERT INTO work_request (request_id, request_type, title, description, priority, status, category, sender_id, receiver_id, receiver_org_id, parent_id, asset_id, estimated_cost, resolution_note, created_at, updated_at, resolved_at) VALUES
 (1, 'SUPPORT', 'Laptop battery drains in under an hour', 'My laptop battery goes from 100% to empty in about 50 minutes, even with only email open.', 'HIGH', 'CLOSED', 'HARDWARE', 2, 1, 1, NULL, 1, NULL, 'Replaced battery with an OEM part; battery health now 100%.', NOW() - INTERVAL 9 DAY, NOW() - INTERVAL 6 DAY, NOW() - INTERVAL 6 DAY),
 (2, 'SERVICE', 'Laptop battery drains in under an hour', 'My laptop battery goes from 100% to empty in about 50 minutes, even with only email open.\n\nNotes from client IT: battery report shows 38% design capacity.', 'HIGH', 'CLOSED', 'HARDWARE', 1, 5, 5, 1, 1, NULL, 'Replaced battery with an OEM part; battery health now 100%.', NOW() - INTERVAL 9 DAY, NOW() - INTERVAL 6 DAY, NOW() - INTERVAL 6 DAY),
 (3, 'ASSIGNMENT', 'Assignment: Laptop battery drains in under an hour', 'Diagnose and replace the battery if needed.', 'HIGH', 'COMPLETED', 'HARDWARE', 5, 6, 6, 2, 1, NULL, NULL, NOW() - INTERVAL 8 DAY, NOW() - INTERVAL 7 DAY, NULL),
 (4, 'PARTS_APPROVAL', 'Parts approval: Dell 4-cell 54Wh battery', 'Original battery is at 38% capacity and cannot be recalibrated.', 'HIGH', 'APPROVED', 'HARDWARE', 6, 1, 1, 2, 1, 129.99, 'Approved, within the hardware budget.', NOW() - INTERVAL 8 DAY, NOW() - INTERVAL 7 DAY, NULL),
 (5, 'CONFIRMATION', 'Please confirm: Laptop battery drains in under an hour', 'Replaced battery with an OEM part; battery health now 100%.', 'HIGH', 'CONFIRMED', 'HARDWARE', 6, 2, 2, 2, 1, NULL, NULL, NOW() - INTERVAL 7 DAY, NOW() - INTERVAL 6 DAY, NULL);

-- Chain B: in progress, with a parts request waiting for the client's decision
INSERT INTO work_request (request_id, request_type, title, description, priority, status, category, sender_id, receiver_id, receiver_org_id, parent_id, asset_id, estimated_cost, resolution_note, created_at, updated_at, resolved_at) VALUES
 (6, 'SUPPORT', 'Cannot connect to VPN from home', 'The VPN client says "authentication token invalid" every morning.', 'MEDIUM', 'ESCALATED', 'NETWORK', 3, 1, 1, NULL, 2, NULL, NULL, NOW() - INTERVAL 4 DAY, NOW() - INTERVAL 3 DAY, NULL),
 (7, 'SERVICE', 'Cannot connect to VPN from home', 'The VPN client says "authentication token invalid" every morning.', 'MEDIUM', 'IN_PROGRESS', 'NETWORK', 1, 5, 5, 6, 2, NULL, NULL, NOW() - INTERVAL 3 DAY, NOW() - INTERVAL 2 DAY, NULL),
 (8, 'ASSIGNMENT', 'Assignment: Cannot connect to VPN from home', 'Check the token and VPN client configuration.', 'MEDIUM', 'IN_PROGRESS', 'NETWORK', 5, 7, 6, 7, 2, NULL, NULL, NOW() - INTERVAL 3 DAY, NOW() - INTERVAL 2 DAY, NULL),
 (9, 'PARTS_APPROVAL', 'Parts approval: Replacement VPN hardware token', 'The token clock has drifted and cannot be resynchronised; it needs replacing.', 'MEDIUM', 'PENDING', 'NETWORK', 7, NULL, 1, 7, 2, 89.00, NULL, NOW() - INTERVAL 1 DAY, NOW() - INTERVAL 1 DAY, NULL);

-- Chain C: escalated, waiting for the service desk to assign a technician
INSERT INTO work_request (request_id, request_type, title, description, priority, status, category, sender_id, receiver_id, receiver_org_id, parent_id, asset_id, estimated_cost, resolution_note, created_at, updated_at, resolved_at) VALUES
 (10, 'SUPPORT', 'Desktop will not boot after update', 'After last night''s update the desktop shows a blue screen and restarts in a loop.', 'CRITICAL', 'ESCALATED', 'HARDWARE', 4, 1, 1, NULL, 3, NULL, NULL, NOW() - INTERVAL 1 DAY, NOW() - INTERVAL 20 HOUR, NULL),
 (11, 'SERVICE', 'Desktop will not boot after update', 'After last night''s update the desktop shows a blue screen and restarts in a loop.\n\nNotes from client IT: safe mode also fails; user is blocked from payroll work.', 'CRITICAL', 'OPEN', 'HARDWARE', 1, NULL, 5, 10, 3, NULL, NULL, NOW() - INTERVAL 20 HOUR, NOW() - INTERVAL 20 HOUR, NULL);

-- Chain D: new requests waiting in the client IT queue
INSERT INTO work_request (request_id, request_type, title, description, priority, status, category, sender_id, receiver_id, receiver_org_id, parent_id, asset_id, estimated_cost, resolution_note, created_at, updated_at, resolved_at) VALUES
 (12, 'SUPPORT', 'Sales printer shows paper jam error', 'The printer reports a jam in tray 2, but there is no paper stuck.', 'LOW', 'PENDING', 'PRINTER', 2, NULL, 1, NULL, 4, NULL, NULL, NOW() - INTERVAL 5 HOUR, NOW() - INTERVAL 5 HOUR, NULL),
 (13, 'SUPPORT', 'Need access to the shared Finance drive', 'I need read access to \\\\fs01\\finance\\reports for the quarter-end close.', 'MEDIUM', 'PENDING', 'ACCOUNT_ACCESS', 3, NULL, 1, NULL, NULL, NULL, NULL, NOW() - INTERVAL 3 HOUR, NOW() - INTERVAL 3 HOUR, NULL);

-- Chain E: solved internally by client IT
INSERT INTO work_request (request_id, request_type, title, description, priority, status, category, sender_id, receiver_id, receiver_org_id, parent_id, asset_id, estimated_cost, resolution_note, created_at, updated_at, resolved_at) VALUES
 (14, 'SUPPORT', 'Outlook keeps asking for my password', 'Outlook prompts for my password every few minutes since Monday.', 'LOW', 'RESOLVED', 'EMAIL', 4, 1, 1, NULL, NULL, NULL, 'Reset the password and re-registered MFA. Prompts have stopped.', NOW() - INTERVAL 6 DAY, NOW() - INTERVAL 5 DAY, NOW() - INTERVAL 5 DAY);

-- Chain F: resolved by the technician, waiting for the employee to confirm
INSERT INTO work_request (request_id, request_type, title, description, priority, status, category, sender_id, receiver_id, receiver_org_id, parent_id, asset_id, estimated_cost, resolution_note, created_at, updated_at, resolved_at) VALUES
 (15, 'SUPPORT', 'Phone not syncing company email', 'My company phone stopped receiving new email two days ago.', 'MEDIUM', 'ESCALATED', 'EMAIL', 2, 1, 1, NULL, 7, NULL, NULL, NOW() - INTERVAL 3 DAY, NOW() - INTERVAL 2 DAY, NULL),
 (16, 'SERVICE', 'Phone not syncing company email', 'My company phone stopped receiving new email two days ago.', 'MEDIUM', 'RESOLVED', 'EMAIL', 1, 5, 5, 15, 7, NULL, 'Re-provisioned the Exchange ActiveSync profile and cleared the device quarantine.', NOW() - INTERVAL 2 DAY, NOW() - INTERVAL 6 HOUR, NULL),
 (17, 'ASSIGNMENT', 'Assignment: Phone not syncing company email', 'Check the mobile device policy and sync profile.', 'MEDIUM', 'COMPLETED', 'EMAIL', 5, 6, 6, 16, 7, NULL, NULL, NOW() - INTERVAL 2 DAY, NOW() - INTERVAL 6 HOUR, NULL),
 (18, 'CONFIRMATION', 'Please confirm: Phone not syncing company email', 'Re-provisioned the Exchange ActiveSync profile and cleared the device quarantine.', 'MEDIUM', 'PENDING', 'EMAIL', 6, 2, 2, 16, 7, NULL, NULL, NOW() - INTERVAL 6 HOUR, NOW() - INTERVAL 6 HOUR, NULL);

-- Chain G: assigned to a technician who has not accepted yet
INSERT INTO work_request (request_id, request_type, title, description, priority, status, category, sender_id, receiver_id, receiver_org_id, parent_id, asset_id, estimated_cost, resolution_note, created_at, updated_at, resolved_at) VALUES
 (19, 'SUPPORT', 'External monitor flickers', 'The second monitor flickers and goes black every few minutes.', 'MEDIUM', 'ESCALATED', 'HARDWARE', 3, 1, 1, NULL, 2, NULL, NULL, NOW() - INTERVAL 2 DAY, NOW() - INTERVAL 1 DAY, NULL),
 (20, 'SERVICE', 'External monitor flickers', 'The second monitor flickers and goes black every few minutes.', 'MEDIUM', 'ASSIGNED', 'HARDWARE', 1, 5, 5, 19, 2, NULL, NULL, NOW() - INTERVAL 1 DAY, NOW() - INTERVAL 10 HOUR, NULL),
 (21, 'ASSIGNMENT', 'Assignment: External monitor flickers', 'Test the cable, dock and monitor.', 'MEDIUM', 'ASSIGNED', 'HARDWARE', 5, 6, 6, 20, 2, NULL, NULL, NOW() - INTERVAL 10 HOUR, NOW() - INTERVAL 10 HOUR, NULL);

INSERT INTO request_history (request_id, user_id, action, note, created_at) VALUES
 (1,  2, 'SUBMITTED',   'Request submitted to IT Department', NOW() - INTERVAL 9 DAY),
 (1,  1, 'ESCALATED',   'Escalated to TechServe IT Solutions - Service Desk', NOW() - INTERVAL 9 DAY),
 (2,  1, 'CREATED',     'Service request created from support request #1', NOW() - INTERVAL 9 DAY),
 (2,  5, 'ASSIGNED',    'Assigned to Erin Walsh', NOW() - INTERVAL 8 DAY),
 (3,  6, 'ACCEPTED',    'Assignment accepted', NOW() - INTERVAL 8 DAY),
 (3,  6, 'STARTED',     'Work started', NOW() - INTERVAL 8 DAY),
 (4,  6, 'SUBMITTED',   'Parts approval requested: $129.99', NOW() - INTERVAL 8 DAY),
 (4,  1, 'APPROVED',    'Approved, within the hardware budget.', NOW() - INTERVAL 7 DAY),
 (2,  6, 'RESOLVED',    'Replaced battery with an OEM part; battery health now 100%.', NOW() - INTERVAL 7 DAY),
 (5,  2, 'CONFIRMED',   'Works perfectly now, thank you!', NOW() - INTERVAL 6 DAY),
 (2,  2, 'CLOSED',      'Closed after the employee confirmed the fix', NOW() - INTERVAL 6 DAY),
 (6,  3, 'SUBMITTED',   'Request submitted to IT Department', NOW() - INTERVAL 4 DAY),
 (6,  1, 'ESCALATED',   'Escalated to TechServe IT Solutions - Service Desk', NOW() - INTERVAL 3 DAY),
 (7,  1, 'CREATED',     'Service request created from support request #6', NOW() - INTERVAL 3 DAY),
 (7,  5, 'ASSIGNED',    'Assigned to Frank Osei', NOW() - INTERVAL 3 DAY),
 (8,  7, 'ACCEPTED',    'Assignment accepted', NOW() - INTERVAL 2 DAY),
 (8,  7, 'STARTED',     'Work started', NOW() - INTERVAL 2 DAY),
 (9,  7, 'SUBMITTED',   'Parts approval requested: $89.00', NOW() - INTERVAL 1 DAY),
 (10, 4, 'SUBMITTED',   'Request submitted to IT Department', NOW() - INTERVAL 1 DAY),
 (10, 1, 'ESCALATED',   'Escalated to TechServe IT Solutions - Service Desk', NOW() - INTERVAL 20 HOUR),
 (11, 1, 'CREATED',     'Service request created from support request #10', NOW() - INTERVAL 20 HOUR),
 (12, 2, 'SUBMITTED',   'Request submitted to IT Department', NOW() - INTERVAL 5 HOUR),
 (13, 3, 'SUBMITTED',   'Request submitted to IT Department', NOW() - INTERVAL 3 HOUR),
 (14, 4, 'SUBMITTED',   'Request submitted to IT Department', NOW() - INTERVAL 6 DAY),
 (14, 1, 'RESOLVED',    'Reset the password and re-registered MFA. Prompts have stopped.', NOW() - INTERVAL 5 DAY),
 (15, 2, 'SUBMITTED',   'Request submitted to IT Department', NOW() - INTERVAL 3 DAY),
 (15, 1, 'ESCALATED',   'Escalated to TechServe IT Solutions - Service Desk', NOW() - INTERVAL 2 DAY),
 (16, 1, 'CREATED',     'Service request created from support request #15', NOW() - INTERVAL 2 DAY),
 (16, 5, 'ASSIGNED',    'Assigned to Erin Walsh', NOW() - INTERVAL 2 DAY),
 (17, 6, 'ACCEPTED',    'Assignment accepted', NOW() - INTERVAL 1 DAY),
 (17, 6, 'STARTED',     'Work started', NOW() - INTERVAL 1 DAY),
 (16, 6, 'RESOLVED',    'Re-provisioned the Exchange ActiveSync profile and cleared the device quarantine.', NOW() - INTERVAL 6 HOUR),
 (19, 3, 'SUBMITTED',   'Request submitted to IT Department', NOW() - INTERVAL 2 DAY),
 (19, 1, 'ESCALATED',   'Escalated to TechServe IT Solutions - Service Desk', NOW() - INTERVAL 1 DAY),
 (20, 1, 'CREATED',     'Service request created from support request #19', NOW() - INTERVAL 1 DAY),
 (20, 5, 'ASSIGNED',    'Assigned to Erin Walsh', NOW() - INTERVAL 10 HOUR);
