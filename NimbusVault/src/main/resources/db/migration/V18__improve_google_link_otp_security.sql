
-- Increase OTP column size to store BCrypt hashes.
ALTER TABLE google_link_otps
ALTER COLUMN otp TYPE VARCHAR(100);

-- Track failed OTP verification attempts.
ALTER TABLE google_link_otps
ADD COLUMN attempts INTEGER NOT NULL DEFAULT 0;

-- Invalidate existing plaintext OTPs during the security upgrade.
UPDATE google_link_otps
SET used = TRUE
WHERE used = FALSE;

-- Improve lookup performance.
CREATE INDEX idx_google_link_otp_lookup
ON google_link_otps (user_id, google_id, used, created_at);
