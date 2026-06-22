-- V12: учётная запись администратора для управления пользователями и журналом аудита.
-- Логин: admin   Пароль: AgroPulse2026   (bcrypt, cost 10)

INSERT INTO users (id, login, full_name, email, password_hash, role, status)
VALUES (gen_random_uuid(), 'admin', 'Администратор Системы', 'admin@agropulse.local',
        '$2b$10$S3mNLueMCqE4Kwg9UbwpO.z29tgRkxtXLMY2AJqTo0jVN09a5k0bK', 'ADMIN', 'ACTIVE')
ON CONFLICT (login) DO NOTHING;
