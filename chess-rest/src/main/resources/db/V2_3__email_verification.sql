ALTER TABLE user_security
    ADD COLUMN email_verified         BOOLEAN                  NOT NULL DEFAULT false, -- whether the email was ever confirmed
    ADD COLUMN verification_code_hash VARCHAR(255)             NULL,                   -- hash of the last code sent by email
    ADD COLUMN verification_sent_at   TIMESTAMP WITH TIME ZONE NULL,                   -- when that code was created
    ADD COLUMN verification_attempts  INTEGER                  NOT NULL DEFAULT 0;     -- wrong tries of that code

-- verification_token is no longer used. It was cleared on activation, so an account that is not
-- enabled and still has one was never verified; any other was, or was disabled on purpose.
UPDATE user_security
SET email_verified = enabled OR verification_token IS NULL OR login_date IS NOT NULL;

-- Names and emails are looked up ignoring case, so two that differ only in case must not coexist
CREATE UNIQUE INDEX uq_users_username_upper ON users (UPPER(username));
CREATE UNIQUE INDEX uq_users_email_upper ON users (UPPER(email));
