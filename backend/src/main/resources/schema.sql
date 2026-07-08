CREATE TABLE IF NOT EXISTS app_user (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(64) NOT NULL,
    nickname VARCHAR(64) NOT NULL,
    email VARCHAR(128) NOT NULL,
    password_hash VARCHAR(128),
    admin_flag TINYINT NOT NULL DEFAULT 0,
    enabled TINYINT NOT NULL DEFAULT 1,
    last_login_at DATETIME,
    last_login_ip VARCHAR(64),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_user_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS futures_quote_snapshot (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    symbol VARCHAR(32) NOT NULL,
    short_name VARCHAR(128),
    exchange_name VARCHAR(64),
    exchange_timezone_name VARCHAR(64),
    regular_market_time BIGINT,
    regular_market_price DECIMAL(18, 6) NOT NULL,
    previous_close DECIMAL(18, 6) NOT NULL,
    day_high DECIMAL(18, 6),
    day_low DECIMAL(18, 6),
    day_open DECIMAL(18, 6),
    volume BIGINT,
    fifty_two_week_high DECIMAL(18, 6),
    fifty_two_week_low DECIMAL(18, 6),
    day_change DECIMAL(18, 6),
    day_change_rate DECIMAL(10, 6),
    drawdown_from_high DECIMAL(10, 6),
    rebound_from_low DECIMAL(10, 6),
    day_amplitude DECIMAL(10, 6),
    fetch_status VARCHAR(32) NOT NULL,
    error_message VARCHAR(512),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_futures_symbol_created (symbol, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS email_config (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    smtp_host VARCHAR(128) NOT NULL,
    smtp_port INT NOT NULL,
    username VARCHAR(128) NOT NULL,
    password_cipher VARCHAR(512) NOT NULL,
    tls_enabled TINYINT NOT NULL DEFAULT 1,
    sender VARCHAR(128) NOT NULL,
    enabled TINYINT NOT NULL DEFAULT 1,
    last_test_status VARCHAR(32),
    last_test_message VARCHAR(512),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_email_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS fund_watch_config (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    fund_code VARCHAR(32) NOT NULL,
    fund_name VARCHAR(128) NOT NULL,
    daily_amount DECIMAL(18, 4) NOT NULL,
    fee_rate DECIMAL(10, 6) NOT NULL DEFAULT 0,
    confirm_days INT NOT NULL DEFAULT 1,
    alert_enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_fund_user_code (user_id, fund_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS alert_rule (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    threshold_rate DECIMAL(10, 6) NOT NULL,
    add_amount DECIMAL(18, 4) NOT NULL,
    cooldown_days INT NOT NULL DEFAULT 7,
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_alert_user_threshold (user_id, threshold_rate)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS market_symbol (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    symbol VARCHAR(32) NOT NULL,
    symbol_name VARCHAR(128) NOT NULL,
    market_timezone VARCHAR(64) NOT NULL,
    data_source VARCHAR(32) NOT NULL,
    enabled TINYINT NOT NULL DEFAULT 1,
    UNIQUE KEY uk_market_symbol (symbol)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS market_daily_price (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    symbol VARCHAR(32) NOT NULL,
    trade_date DATE NOT NULL,
    open_price DECIMAL(18, 6) NOT NULL,
    high_price DECIMAL(18, 6) NOT NULL,
    low_price DECIMAL(18, 6) NOT NULL,
    close_price DECIMAL(18, 6) NOT NULL,
    volume BIGINT NOT NULL DEFAULT 0,
    data_source VARCHAR(32) NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_price_symbol_date (symbol, trade_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS fund_nav (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    fund_code VARCHAR(32) NOT NULL,
    nav_date DATE NOT NULL,
    unit_nav DECIMAL(18, 6) NOT NULL,
    accumulated_nav DECIMAL(18, 6),
    estimated_nav DECIMAL(18, 6),
    data_source VARCHAR(32) NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_nav_code_date (fund_code, nav_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS drawdown_snapshot (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    symbol VARCHAR(32) NOT NULL,
    trade_date DATE NOT NULL,
    window_type VARCHAR(32) NOT NULL,
    peak_price DECIMAL(18, 6) NOT NULL,
    current_price DECIMAL(18, 6) NOT NULL,
    drawdown_rate DECIMAL(10, 6) NOT NULL,
    trigger_threshold DECIMAL(10, 6),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_snapshot (symbol, trade_date, window_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS investment_projection (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    fund_code VARCHAR(32) NOT NULL,
    trade_date DATE NOT NULL,
    daily_amount DECIMAL(18, 4) NOT NULL,
    add_amount DECIMAL(18, 4) NOT NULL,
    estimated_nav DECIMAL(18, 6) NOT NULL,
    base_shares DECIMAL(18, 6) NOT NULL,
    add_shares DECIMAL(18, 6) NOT NULL,
    extra_profit_to_peak DECIMAL(18, 4) NOT NULL,
    annualized_profit_3y DECIMAL(18, 4) NOT NULL,
    annualized_profit_5y DECIMAL(18, 4) NOT NULL,
    annualized_profit_10y DECIMAL(18, 4) NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS alert_event (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    fund_code VARCHAR(32) NOT NULL,
    symbol VARCHAR(32) NOT NULL,
    trade_date DATE NOT NULL,
    threshold_rate DECIMAL(10, 6) NOT NULL,
    drawdown_rate DECIMAL(10, 6) NOT NULL,
    add_amount DECIMAL(18, 4) NOT NULL,
    mail_status VARCHAR(32) NOT NULL,
    error_message VARCHAR(512),
    idempotent_key VARCHAR(160) NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_alert_idempotent (idempotent_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS mail_send_log (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    mail_type VARCHAR(32) NOT NULL,
    from_email VARCHAR(128) NOT NULL,
    to_email VARCHAR(128) NOT NULL,
    subject VARCHAR(256) NOT NULL,
    content TEXT NOT NULL,
    send_status VARCHAR(32) NOT NULL,
    error_message VARCHAR(1024),
    sent_at DATETIME,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_mail_log_user_created (user_id, created_at),
    KEY idx_mail_log_status_created (send_status, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
