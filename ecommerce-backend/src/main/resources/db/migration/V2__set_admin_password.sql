-- Ensure the seeded admin account can be used in dev/test.
-- Password: Admin@1234
UPDATE users
SET password_hash = '$2b$12$zmSm0npXkNAYIJ1pcIzrleZMUo4y9VJLt8R8ALEkz7VnkPw63HMaW'
WHERE email = 'admin@ecommerce.mg';

