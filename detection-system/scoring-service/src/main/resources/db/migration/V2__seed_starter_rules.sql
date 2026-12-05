-- Starter rules. Default (confirm): codes, expressions and weights are placeholders for the fraud team to tune.
-- Variables: amount, txnCount1h, txnCount24h, amountSum24h, newDevice, foreignCountry, accountAgeDays, channel
INSERT INTO rules (code, description, expression, weight, action, updated_by) VALUES
('HIGH_VELOCITY_1H', 'More than 5 prior transactions in the last hour',
    'txnCount1h > 5', 0.35, 'SCORE', 'seed'),
('HIGH_VELOCITY_24H', 'More than 20 prior transactions in the last 24 hours',
    'txnCount24h > 20', 0.25, 'SCORE', 'seed'),
('NEW_DEVICE_HIGH_AMOUNT', 'Unseen device and amount above 1000',
    'newDevice and amount > 1000', 0.40, 'REVIEW', 'seed'),
('FOREIGN_COUNTRY', 'Transaction country differs from account country',
    'foreignCountry == true', 0.20, 'SCORE', 'seed'),
('NEW_ACCOUNT_HIGH_AMOUNT', 'Account younger than 7 days and amount above 500',
    'accountAgeDays != null and accountAgeDays < 7 and amount > 500', 0.30, 'SCORE', 'seed'),
('VERY_HIGH_AMOUNT', 'Single amount above 10000',
    'amount > 10000', 0.50, 'REVIEW', 'seed');
