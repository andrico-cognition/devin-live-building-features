-- Codes are stored in upper case. amount is a percentage for PERCENT and pounds for FIXED.
-- valid_from and valid_to are inclusive; NULL means no limit.
INSERT INTO discount_codes (code, type, amount, valid_from, valid_to) VALUES
    ('WELCOME10', 'PERCENT', 10.00, NULL,         NULL),
    ('SAVE5',     'FIXED',    5.00, NULL,         NULL),
    ('SPRING15',  'PERCENT', 15.00, '2026-03-01', '2026-05-31');
