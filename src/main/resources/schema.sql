CREATE TABLE IF NOT EXISTS input_products (
    id        BIGINT AUTO_INCREMENT PRIMARY KEY,
    name      VARCHAR(255) NOT NULL,
    price     DECIMAL(19, 2) NOT NULL,
    quantity  INT NOT NULL
);

CREATE TABLE IF NOT EXISTS output_products (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(255) NOT NULL,
    total_value DECIMAL(19, 2) NOT NULL,
    created_at  TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);