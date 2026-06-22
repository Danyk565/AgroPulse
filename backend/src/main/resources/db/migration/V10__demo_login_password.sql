-- V10: assign a real, known bcrypt password to the demo agronomist accounts so the
-- end-to-end login flow works. The V9 seed used a placeholder hash that matched no password.
--
-- Login:    ivanov  (or petrova)
-- Password: AgroPulse2026
-- Hash:     bcrypt, cost 10

UPDATE users
SET password_hash = '$2b$10$S3mNLueMCqE4Kwg9UbwpO.z29tgRkxtXLMY2AJqTo0jVN09a5k0bK'
WHERE login IN ('ivanov', 'petrova');
