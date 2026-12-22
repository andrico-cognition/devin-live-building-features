CREATE TABLE discount_codes (
    code        VARCHAR(32)    PRIMARY KEY,
    type        VARCHAR(16)    NOT NULL,
    amount      DECIMAL(10, 2) NOT NULL,
    valid_from  DATE,
    valid_to    DATE
);

ALTER TABLE orders ADD COLUMN discount_code VARCHAR(32);
ALTER TABLE orders ADD COLUMN discount DECIMAL(10, 2) DEFAULT 0 NOT NULL;
