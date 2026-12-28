-- THE SHINNING | PostgreSQL schema (standalone source file)
-- CREATED BY SHAMS SAMARA
-- Derived from backend/app/models.py using SQLAlchemy PostgreSQL DDL.
-- Database is created by POSTGRES_DB=shinning in compose.yaml.
-- This file defines the TABLES and INDEXES only; it does not insert demo users.
-- It runs once automatically through /docker-entrypoint-initdb.d when the Docker
-- PostgreSQL data volume is new and empty. Existing volumes are NOT reset.
-- FastAPI also uses Base.metadata.create_all() for compatibility with existing installs.
-- Re-running the file on a compatible existing schema is non-destructive;
-- this is a baseline schema, NOT a migrations or alter-existing-tables system.

BEGIN;

-- users
CREATE TABLE IF NOT EXISTS users (
	id VARCHAR(36) NOT NULL, 
	name VARCHAR(120) NOT NULL, 
	email VARCHAR(255) NOT NULL, 
	role VARCHAR(12) NOT NULL, 
	passhash VARCHAR(255) NOT NULL, 
	active BOOLEAN NOT NULL, 
	PRIMARY KEY (id)
);

CREATE UNIQUE INDEX IF NOT EXISTS ix_users_email ON users (email);
CREATE INDEX IF NOT EXISTS ix_users_role ON users (role);

-- addresses
CREATE TABLE IF NOT EXISTS addresses (
	id VARCHAR(36) NOT NULL, 
	user_id VARCHAR(36) NOT NULL, 
	label VARCHAR(80) NOT NULL, 
	value VARCHAR(600) NOT NULL, 
	is_default BOOLEAN NOT NULL, 
	PRIMARY KEY (id), 
	FOREIGN KEY(user_id) REFERENCES users (id)
);

CREATE INDEX IF NOT EXISTS ix_addresses_user_id ON addresses (user_id);

-- orders
CREATE TABLE IF NOT EXISTS orders (
	id VARCHAR(36) NOT NULL, 
	user_id VARCHAR(36) NOT NULL, 
	seller_id VARCHAR(36) NOT NULL, 
	total NUMERIC(12, 2) NOT NULL, 
	payment VARCHAR(20) NOT NULL, 
	address VARCHAR(600) NOT NULL, 
	status VARCHAR(16) NOT NULL, 
	timestamp BIGINT NOT NULL, 
	PRIMARY KEY (id), 
	FOREIGN KEY(user_id) REFERENCES users (id), 
	FOREIGN KEY(seller_id) REFERENCES users (id)
);

CREATE INDEX IF NOT EXISTS ix_orders_seller_id ON orders (seller_id);
CREATE INDEX IF NOT EXISTS ix_orders_user_id ON orders (user_id);

-- products
CREATE TABLE IF NOT EXISTS products (
	id VARCHAR(36) NOT NULL, 
	seller_id VARCHAR(36) NOT NULL, 
	title VARCHAR(180) NOT NULL, 
	description TEXT NOT NULL, 
	category VARCHAR(60) NOT NULL, 
	price NUMERIC(12, 2) NOT NULL, 
	old_price NUMERIC(12, 2) NOT NULL, 
	stock INTEGER NOT NULL, 
	emoji VARCHAR(16) NOT NULL, 
	image_path VARCHAR(255) NOT NULL, 
	payments VARCHAR(255) NOT NULL, 
	state VARCHAR(12) NOT NULL, 
	rejection_reason TEXT NOT NULL, 
	PRIMARY KEY (id), 
	FOREIGN KEY(seller_id) REFERENCES users (id)
);

CREATE INDEX IF NOT EXISTS ix_products_seller_id ON products (seller_id);
CREATE INDEX IF NOT EXISTS ix_products_state ON products (state);

-- cart_items
CREATE TABLE IF NOT EXISTS cart_items (
	id VARCHAR(36) NOT NULL, 
	user_id VARCHAR(36) NOT NULL, 
	product_id VARCHAR(36) NOT NULL, 
	qty INTEGER NOT NULL, 
	PRIMARY KEY (id), 
	UNIQUE (user_id, product_id), 
	FOREIGN KEY(user_id) REFERENCES users (id), 
	FOREIGN KEY(product_id) REFERENCES products (id)
);

CREATE INDEX IF NOT EXISTS ix_cart_items_user_id ON cart_items (user_id);

-- order_lines
CREATE TABLE IF NOT EXISTS order_lines (
	id VARCHAR(36) NOT NULL, 
	order_id VARCHAR(36) NOT NULL, 
	product_id VARCHAR(36) NOT NULL, 
	name VARCHAR(180) NOT NULL, 
	price NUMERIC(12, 2) NOT NULL, 
	qty INTEGER NOT NULL, 
	PRIMARY KEY (id), 
	FOREIGN KEY(order_id) REFERENCES orders (id)
);

CREATE INDEX IF NOT EXISTS ix_order_lines_order_id ON order_lines (order_id);

-- reviews
CREATE TABLE IF NOT EXISTS reviews (
	id VARCHAR(36) NOT NULL, 
	product_id VARCHAR(36) NOT NULL, 
	user_id VARCHAR(36) NOT NULL, 
	stars INTEGER NOT NULL, 
	comment TEXT NOT NULL, 
	PRIMARY KEY (id), 
	UNIQUE (product_id, user_id), 
	FOREIGN KEY(product_id) REFERENCES products (id), 
	FOREIGN KEY(user_id) REFERENCES users (id)
);

CREATE INDEX IF NOT EXISTS ix_reviews_product_id ON reviews (product_id);
CREATE INDEX IF NOT EXISTS ix_reviews_user_id ON reviews (user_id);

COMMIT;
