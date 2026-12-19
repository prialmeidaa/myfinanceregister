ALTER TABLE statement
    ADD COLUMN IF NOT EXISTS consolidated BOOLEAN;

UPDATE statement
SET consolidated = CASE
    WHEN date <= CURRENT_DATE THEN TRUE
    ELSE FALSE
END;

ALTER TABLE statement
    ALTER COLUMN consolidated SET DEFAULT FALSE,
    ALTER COLUMN consolidated SET NOT NULL;
