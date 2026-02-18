-- Create databases and service users for local development.
-- Each service uses its own DB and user (auth/auth, user/user, etc.).

CREATE DATABASE IF NOT EXISTS auth_db;
CREATE DATABASE IF NOT EXISTS user_db;
CREATE DATABASE IF NOT EXISTS order_db;
CREATE DATABASE IF NOT EXISTS product_db;
CREATE DATABASE IF NOT EXISTS payment_db;
CREATE DATABASE IF NOT EXISTS notification_db;

CREATE USER IF NOT EXISTS 'auth'@'%' IDENTIFIED BY 'auth';
CREATE USER IF NOT EXISTS 'user'@'%' IDENTIFIED BY 'user';
CREATE USER IF NOT EXISTS 'order'@'%' IDENTIFIED BY 'order';
CREATE USER IF NOT EXISTS 'product'@'%' IDENTIFIED BY 'product';
CREATE USER IF NOT EXISTS 'payment'@'%' IDENTIFIED BY 'payment';
CREATE USER IF NOT EXISTS 'notification'@'%' IDENTIFIED BY 'notification';

GRANT ALL PRIVILEGES ON auth_db.* TO 'auth'@'%';
GRANT ALL PRIVILEGES ON user_db.* TO 'user'@'%';
GRANT ALL PRIVILEGES ON order_db.* TO 'order'@'%';
GRANT ALL PRIVILEGES ON product_db.* TO 'product'@'%';
GRANT ALL PRIVILEGES ON payment_db.* TO 'payment'@'%';
GRANT ALL PRIVILEGES ON notification_db.* TO 'notification'@'%';

FLUSH PRIVILEGES;
