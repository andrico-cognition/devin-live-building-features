-- Codes are stored in upper case. A null date means no limit on that side.
INSERT INTO discount_codes (code, type, amount, valid_from, valid_to) VALUES
    ('WELCOME10', 'PERCENT', 10.00, NULL, NULL),
    ('SAVE5',     'FIXED',    5.00, NULL, NULL),
    ('SPRING15',  'PERCENT', 15.00, DATE '2026-03-01', DATE '2026-05-31');
