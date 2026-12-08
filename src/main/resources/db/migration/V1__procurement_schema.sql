CREATE TABLE app_users (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY, version BIGINT NOT NULL DEFAULT 0,
 username VARCHAR(60) NOT NULL UNIQUE, display_name VARCHAR(120) NOT NULL,
 password_hash VARCHAR(255) NOT NULL, role VARCHAR(30) NOT NULL,
 department VARCHAR(100) NOT NULL, enabled BOOLEAN NOT NULL
) ENGINE=InnoDB;
CREATE TABLE items (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY, version BIGINT NOT NULL DEFAULT 0,
 sku VARCHAR(40) NOT NULL UNIQUE, name VARCHAR(120) NOT NULL, unit VARCHAR(30) NOT NULL,
 minimum_stock INT NOT NULL CHECK (minimum_stock >= 0)
) ENGINE=InnoDB;
CREATE TABLE suppliers (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY, version BIGINT NOT NULL DEFAULT 0,
 name VARCHAR(120) NOT NULL UNIQUE, contact VARCHAR(120) NOT NULL, approved BOOLEAN NOT NULL
) ENGINE=InnoDB;
CREATE TABLE supply_requests (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY, version BIGINT NOT NULL DEFAULT 0,
 item_id BIGINT NOT NULL, requester_id BIGINT NOT NULL, approver_id BIGINT,
 quantity INT NOT NULL CHECK (quantity > 0), issued_quantity INT NOT NULL DEFAULT 0,
 department VARCHAR(100) NOT NULL, reason VARCHAR(500) NOT NULL, decision_reason VARCHAR(500),
 status VARCHAR(30) NOT NULL, urgency VARCHAR(30) NOT NULL, needed_by DATE NOT NULL,
 created_at DATETIME(6) NOT NULL,
 CHECK (issued_quantity >= 0 AND issued_quantity <= quantity),
 FOREIGN KEY (item_id) REFERENCES items(id), FOREIGN KEY (requester_id) REFERENCES app_users(id),
 FOREIGN KEY (approver_id) REFERENCES app_users(id), INDEX idx_request_status (status, created_at)
) ENGINE=InnoDB;
CREATE TABLE quotations (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY, version BIGINT NOT NULL DEFAULT 0,
 request_id BIGINT NOT NULL, supplier_id BIGINT NOT NULL, reference VARCHAR(80) NOT NULL,
 quantity INT NOT NULL CHECK (quantity > 0), unit_price DECIMAL(14,2) NOT NULL CHECK (unit_price > 0),
 delivery_date DATE NOT NULL, valid_until DATE NOT NULL, terms VARCHAR(1000) NOT NULL,
 created_at DATETIME(6) NOT NULL,
 FOREIGN KEY (request_id) REFERENCES supply_requests(id), FOREIGN KEY (supplier_id) REFERENCES suppliers(id),
 UNIQUE KEY uq_supplier_quote (supplier_id, reference), INDEX idx_quote_request (request_id)
) ENGINE=InnoDB;
CREATE TABLE purchase_orders (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY, version BIGINT NOT NULL DEFAULT 0,
 request_id BIGINT NOT NULL UNIQUE, quotation_id BIGINT NOT NULL, supplier_id BIGINT NOT NULL,
 item_id BIGINT NOT NULL, buyer_id BIGINT NOT NULL, quantity INT NOT NULL CHECK (quantity > 0),
 accepted_quantity INT NOT NULL DEFAULT 0, rejected_quantity INT NOT NULL DEFAULT 0,
 unit_price DECIMAL(14,2) NOT NULL CHECK (unit_price > 0), promised_date DATE NOT NULL,
 completed_on DATE, selection_reason VARCHAR(500) NOT NULL, created_at DATETIME(6) NOT NULL,
 CHECK (accepted_quantity >= 0 AND accepted_quantity <= quantity), CHECK (rejected_quantity >= 0),
 FOREIGN KEY (request_id) REFERENCES supply_requests(id), FOREIGN KEY (quotation_id) REFERENCES quotations(id),
 FOREIGN KEY (supplier_id) REFERENCES suppliers(id), FOREIGN KEY (item_id) REFERENCES items(id),
 FOREIGN KEY (buyer_id) REFERENCES app_users(id), INDEX idx_order_supplier_completion (supplier_id, completed_on)
) ENGINE=InnoDB;
CREATE TABLE deliveries (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY, version BIGINT NOT NULL DEFAULT 0,
 purchase_order_id BIGINT NOT NULL, received_by_id BIGINT NOT NULL, submission_key VARCHAR(60) NOT NULL UNIQUE,
 accepted INT NOT NULL CHECK (accepted >= 0), rejected INT NOT NULL CHECK (rejected >= 0),
 batch_number VARCHAR(80) NOT NULL, expires_on DATE NOT NULL, inspection_note VARCHAR(500) NOT NULL,
 received_at DATETIME(6) NOT NULL, CHECK (accepted + rejected > 0),
 FOREIGN KEY (purchase_order_id) REFERENCES purchase_orders(id), FOREIGN KEY (received_by_id) REFERENCES app_users(id)
) ENGINE=InnoDB;
CREATE TABLE stock_batches (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY, version BIGINT NOT NULL DEFAULT 0,
 item_id BIGINT NOT NULL, delivery_id BIGINT UNIQUE, batch_number VARCHAR(80) NOT NULL,
 expires_on DATE NOT NULL, initial_quantity INT NOT NULL CHECK (initial_quantity > 0),
 available_quantity INT NOT NULL,
 CHECK (available_quantity >= 0 AND available_quantity <= initial_quantity),
 FOREIGN KEY (item_id) REFERENCES items(id), FOREIGN KEY (delivery_id) REFERENCES deliveries(id),
 INDEX idx_stock_fefo (item_id, expires_on, id)
) ENGINE=InnoDB;
CREATE TABLE stock_issues (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY, version BIGINT NOT NULL DEFAULT 0,
 request_id BIGINT NOT NULL, batch_id BIGINT NOT NULL, issued_by_id BIGINT NOT NULL,
 quantity INT NOT NULL CHECK (quantity > 0), issued_at DATETIME(6) NOT NULL,
 FOREIGN KEY (request_id) REFERENCES supply_requests(id), FOREIGN KEY (batch_id) REFERENCES stock_batches(id),
 FOREIGN KEY (issued_by_id) REFERENCES app_users(id)
) ENGINE=InnoDB;
CREATE TABLE invoices (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY, version BIGINT NOT NULL DEFAULT 0,
 purchase_order_id BIGINT NOT NULL, supplier_id BIGINT NOT NULL, reference VARCHAR(80) NOT NULL,
 quantity INT NOT NULL CHECK (quantity > 0), unit_price DECIMAL(14,2) NOT NULL CHECK (unit_price > 0),
 total_amount DECIMAL(14,2) NOT NULL CHECK (total_amount > 0), status VARCHAR(30) NOT NULL,
 findings VARCHAR(1000) NOT NULL, approved_by_id BIGINT, created_at DATETIME(6) NOT NULL,
 FOREIGN KEY (purchase_order_id) REFERENCES purchase_orders(id), FOREIGN KEY (supplier_id) REFERENCES suppliers(id),
 FOREIGN KEY (approved_by_id) REFERENCES app_users(id), UNIQUE KEY uq_supplier_invoice (supplier_id, reference),
 INDEX idx_invoice_order_status (purchase_order_id, status)
) ENGINE=InnoDB;
CREATE TABLE audit_events (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY, version BIGINT NOT NULL DEFAULT 0,
 actor VARCHAR(60) NOT NULL, action VARCHAR(60) NOT NULL, target VARCHAR(60) NOT NULL,
 detail VARCHAR(1000) NOT NULL, occurred_at DATETIME(6) NOT NULL
) ENGINE=InnoDB;
CREATE TABLE comparison_runs (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY, version BIGINT NOT NULL DEFAULT 0,
 request_id BIGINT NOT NULL, actor VARCHAR(60) NOT NULL, mode VARCHAR(40) NOT NULL,
 model_name VARCHAR(120) NOT NULL, evidence_json LONGTEXT NOT NULL, explanation_json LONGTEXT NOT NULL,
 created_at DATETIME(6) NOT NULL, FOREIGN KEY (request_id) REFERENCES supply_requests(id)
) ENGINE=InnoDB;
