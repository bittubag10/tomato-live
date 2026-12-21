ALTER TABLE users
    ADD COLUMN email VARCHAR(320),
    ADD COLUMN password_hash VARCHAR(100);

CREATE UNIQUE INDEX uq_users_email_lower
    ON users (LOWER(email))
    WHERE email IS NOT NULL;
