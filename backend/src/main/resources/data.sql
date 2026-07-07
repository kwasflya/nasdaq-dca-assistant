INSERT IGNORE INTO app_user (id, username, nickname, email, admin_flag, enabled)
VALUES (1, 'admin', '家庭账户', 'your-email@example.com', 1, 1);

INSERT IGNORE INTO market_symbol (id, symbol, symbol_name, market_timezone, data_source, enabled)
VALUES (1, 'QQQ', 'Invesco QQQ Trust', 'America/New_York', 'ALPHA_VANTAGE', 1);
UPDATE market_symbol SET data_source = 'ALPHA_VANTAGE' WHERE symbol = 'QQQ';

INSERT IGNORE INTO fund_watch_config (id, user_id, fund_code, fund_name, daily_amount, fee_rate, confirm_days, alert_enabled)
VALUES (1, 1, '161130', '易方达纳斯达克100ETF联接人民币A', 50.0000, 0.001500, 1, 1);

INSERT IGNORE INTO alert_rule (user_id, threshold_rate, add_amount, cooldown_days, enabled)
VALUES
(1, 0.050000, 50.0000, 7, 1),
(1, 0.100000, 100.0000, 7, 1),
(1, 0.150000, 200.0000, 7, 1),
(1, 0.200000, 300.0000, 7, 1),
(1, 0.300000, 500.0000, 7, 1);

INSERT IGNORE INTO fund_nav (fund_code, nav_date, unit_nav, accumulated_nav, estimated_nav, data_source)
VALUES
('161130', '2026-06-25', 3.1020, 3.1020, 3.1020, 'LOCAL_ESTIMATE'),
('161130', '2026-06-26', 3.1180, 3.1180, 3.1180, 'LOCAL_ESTIMATE'),
('161130', '2026-06-29', 3.1310, 3.1310, 3.1310, 'LOCAL_ESTIMATE'),
('161130', '2026-06-30', 3.1390, 3.1390, 3.1390, 'LOCAL_ESTIMATE'),
('161130', '2026-07-01', 3.0870, 3.0870, 3.0870, 'LOCAL_ESTIMATE'),
('161130', '2026-07-02', 3.0280, 3.0280, 3.0280, 'LOCAL_ESTIMATE'),
('161130', '2026-07-06', 2.9820, 2.9820, 2.9820, 'LOCAL_ESTIMATE');
UPDATE fund_nav SET data_source = 'LOCAL_ESTIMATE' WHERE data_source = 'MOCK';
