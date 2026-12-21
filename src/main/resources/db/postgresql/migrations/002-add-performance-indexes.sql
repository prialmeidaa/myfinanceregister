CREATE INDEX IF NOT EXISTS idx_statement_date
    ON statement (date DESC);

CREATE INDEX IF NOT EXISTS idx_statement_account_date
    ON statement (account_id, date DESC);

CREATE INDEX IF NOT EXISTS idx_statement_destination_account_date
    ON statement (destination_account_id, date DESC);

CREATE INDEX IF NOT EXISTS idx_statement_category
    ON statement (category_id);

CREATE INDEX IF NOT EXISTS idx_statement_series_index
    ON statement (series_id, series_index);

CREATE INDEX IF NOT EXISTS idx_account_description
    ON account (description);
