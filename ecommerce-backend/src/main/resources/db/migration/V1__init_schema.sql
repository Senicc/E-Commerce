
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";
CREATE EXTENSION IF NOT EXISTS "pg_trgm";
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";
CREATE EXTENSION IF NOT EXISTS "pg_trgm";


CREATE TYPE user_role AS ENUM ('ADMIN', 'CAISSIER', 'CLIENT');

CREATE TYPE order_status AS ENUM (
    'PENDING',
    'CONFIRMED',
    'PROCESSING',
    'SHIPPED',
    'DELIVERED',
    'CANCELLED',
    'REFUNDED'
);

CREATE TYPE payment_status AS ENUM (
    'PENDING',
    'COMPLETED',
    'FAILED',
    'REFUNDED',
    'CANCELLED'
);

CREATE TYPE payment_provider AS ENUM (
    'STRIPE',
    'PAYPAL',
    'CASH',
    'BANK_TRANSFER'
);

CREATE TYPE conversation_status AS ENUM (
    'OPEN',
    'PENDING',
    'RESOLVED',
    'CLOSED'
);

CREATE TYPE message_type AS ENUM (
    'TEXT',
    'IMAGE',
    'FILE',
    'SYSTEM'
);

CREATE TYPE notification_type AS ENUM (
    'ORDER_PLACED',
    'ORDER_CONFIRMED',
    'ORDER_SHIPPED',
    'ORDER_DELIVERED',
    'ORDER_CANCELLED',
    'MESSAGE_RECEIVED',
    'REVIEW_APPROVED',
    'PAYMENT_SUCCESS',
    'PAYMENT_FAILED',
    'LOW_STOCK'
);

CREATE TABLE users (
    id                  UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    first_name          VARCHAR(100) NOT NULL,
    last_name           VARCHAR(100) NOT NULL,
    email               VARCHAR(255) NOT NULL UNIQUE,
    password_hash       VARCHAR(255) NOT NULL,
    phone               VARCHAR(20),
    avatar_url          VARCHAR(500),
    role                user_role NOT NULL DEFAULT 'CLIENT',
    is_active           BOOLEAN NOT NULL DEFAULT TRUE,
    is_email_verified   BOOLEAN NOT NULL DEFAULT FALSE,
    email_verify_token  VARCHAR(255),
    reset_password_token VARCHAR(255),
    reset_token_expires TIMESTAMP,
    last_login_at       TIMESTAMP,
    created_at          TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE addresses (
    id              UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id         UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    full_name       VARCHAR(200) NOT NULL,
    phone           VARCHAR(20),
    street          VARCHAR(500) NOT NULL,
    city            VARCHAR(100) NOT NULL,
    state_province  VARCHAR(100),
    postal_code     VARCHAR(20),
    country         VARCHAR(100) NOT NULL DEFAULT 'Madagascar',
    is_default      BOOLEAN NOT NULL DEFAULT FALSE,
    created_at      TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE categories (
    id              UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    parent_id       UUID REFERENCES categories(id) ON DELETE SET NULL,
    name            VARCHAR(200) NOT NULL,
    slug            VARCHAR(200) NOT NULL UNIQUE,
    description     TEXT,
    image_url       VARCHAR(500),
    sort_order      INT NOT NULL DEFAULT 0,
    is_active       BOOLEAN NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE products (
    id              UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    category_id     UUID REFERENCES categories(id) ON DELETE SET NULL,
    name            VARCHAR(300) NOT NULL,
    slug            VARCHAR(300) NOT NULL UNIQUE,
    description     TEXT,
    short_desc      VARCHAR(500),
    base_price      DECIMAL(12,2) NOT NULL CHECK (base_price >= 0),
    compare_price   DECIMAL(12,2),               -- prix barré (promo)
    cost_price      DECIMAL(12,2),               -- prix d'achat (interne)
    brand           VARCHAR(150),
    main_image_url  VARCHAR(500),
    is_active       BOOLEAN NOT NULL DEFAULT TRUE,
    is_featured     BOOLEAN NOT NULL DEFAULT FALSE,
    avg_rating      DECIMAL(3,2) DEFAULT 0.00,
    review_count    INT DEFAULT 0,
    total_sold      INT DEFAULT 0,
    meta_title      VARCHAR(200),
    meta_desc       VARCHAR(400),
    created_at      TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE product_variants (
    id                  UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    product_id          UUID NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    sku                 VARCHAR(100) NOT NULL UNIQUE,
    color               VARCHAR(80),
    size                VARCHAR(80),
    material            VARCHAR(100),
    weight_grams        INT,
    price_override      DECIMAL(12,2),            -- null = utilise base_price
    stock_quantity      INT NOT NULL DEFAULT 0 CHECK (stock_quantity >= 0),
    low_stock_threshold INT NOT NULL DEFAULT 5,
    image_url           VARCHAR(500),
    barcode             VARCHAR(100),
    is_active           BOOLEAN NOT NULL DEFAULT TRUE,
    created_at          TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE product_images (
    id          UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    product_id  UUID NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    url         VARCHAR(500) NOT NULL,
    alt_text    VARCHAR(200),
    sort_order  INT NOT NULL DEFAULT 0,
    is_primary  BOOLEAN NOT NULL DEFAULT FALSE,
    created_at  TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE product_tags (
    product_id  UUID NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    tag         VARCHAR(80) NOT NULL,
    PRIMARY KEY (product_id, tag)
);

CREATE TABLE cart_items (
    id          UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id     UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    variant_id  UUID NOT NULL REFERENCES product_variants(id) ON DELETE CASCADE,
    quantity    INT NOT NULL DEFAULT 1 CHECK (quantity > 0),
    added_at    TIMESTAMP NOT NULL DEFAULT NOW(),
    UNIQUE (user_id, variant_id)
);

CREATE TABLE wishlist_items (
    id          UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id     UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    product_id  UUID NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    added_at    TIMESTAMP NOT NULL DEFAULT NOW(),
    UNIQUE (user_id, product_id)
);

-- =============================================================
-- TABLES COUPONS ET PROMOTIONS
-- =============================================================

CREATE TABLE coupons (
    id                  UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    code                VARCHAR(50) NOT NULL UNIQUE,
    description         VARCHAR(300),
    discount_type       VARCHAR(20) NOT NULL CHECK (discount_type IN ('PERCENT', 'FIXED')),
    discount_value      DECIMAL(10,2) NOT NULL CHECK (discount_value > 0),
    min_order_amount    DECIMAL(12,2) DEFAULT 0,
    max_discount_amount DECIMAL(12,2),
    usage_limit         INT,
    usage_count         INT NOT NULL DEFAULT 0,
    is_active           BOOLEAN NOT NULL DEFAULT TRUE,
    starts_at           TIMESTAMP,
    expires_at          TIMESTAMP,
    created_at          TIMESTAMP NOT NULL DEFAULT NOW()
);

-- =============================================================
-- TABLES COMMANDES
-- =============================================================

CREATE TABLE orders (
    id                  UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    customer_id         UUID NOT NULL REFERENCES users(id),
    address_id          UUID REFERENCES addresses(id),
    handled_by          UUID REFERENCES users(id),   -- caissier qui traite
    order_number        VARCHAR(30) NOT NULL UNIQUE,
    status              order_status NOT NULL DEFAULT 'PENDING',
    subtotal            DECIMAL(12,2) NOT NULL,
    shipping_cost       DECIMAL(12,2) NOT NULL DEFAULT 0,
    discount_amount     DECIMAL(12,2) NOT NULL DEFAULT 0,
    tax_amount          DECIMAL(12,2) NOT NULL DEFAULT 0,
    total_amount        DECIMAL(12,2) NOT NULL,
    coupon_id           UUID REFERENCES coupons(id),
    coupon_code         VARCHAR(50),
    shipping_address    JSONB,                        -- snapshot adresse au moment de la commande
    notes               TEXT,
    cancelled_reason    TEXT,
    shipped_at          TIMESTAMP,
    delivered_at        TIMESTAMP,
    created_at          TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE order_items (
    id              UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    order_id        UUID NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
    variant_id      UUID REFERENCES product_variants(id) ON DELETE SET NULL,
    product_name    VARCHAR(300) NOT NULL,    -- snapshot nom produit
    variant_info    VARCHAR(200),             -- snapshot "Rouge / XL"
    sku             VARCHAR(100),
    quantity        INT NOT NULL CHECK (quantity > 0),
    unit_price      DECIMAL(12,2) NOT NULL,
    total_price     DECIMAL(12,2) NOT NULL,
    image_url       VARCHAR(500)
);

CREATE TABLE order_status_history (
    id          UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    order_id    UUID NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
    changed_by  UUID REFERENCES users(id),
    old_status  order_status,
    new_status  order_status NOT NULL,
    note        TEXT,
    created_at  TIMESTAMP NOT NULL DEFAULT NOW()
);

-- =============================================================
-- TABLES PAIEMENTS
-- =============================================================

CREATE TABLE payments (
    id              UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    order_id        UUID NOT NULL REFERENCES orders(id),
    provider        payment_provider NOT NULL,
    transaction_id  VARCHAR(200),
    amount          DECIMAL(12,2) NOT NULL,
    currency        VARCHAR(10) NOT NULL DEFAULT 'MGA',
    status          payment_status NOT NULL DEFAULT 'PENDING',
    failure_reason  VARCHAR(300),
    metadata        JSONB,                   -- données brutes Stripe/PayPal
    refund_amount   DECIMAL(12,2),
    refunded_at     TIMESTAMP,
    paid_at         TIMESTAMP,
    created_at      TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMP NOT NULL DEFAULT NOW()
);

-- =============================================================
-- TABLES MESSAGERIE TEMPS RÉEL
-- =============================================================

CREATE TABLE conversations (
    id                  UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    customer_id         UUID NOT NULL REFERENCES users(id),
    agent_id            UUID REFERENCES users(id),   -- caissier assigné (null si non assigné)
    status              conversation_status NOT NULL DEFAULT 'OPEN',
    subject             VARCHAR(300),
    order_id            UUID REFERENCES orders(id),  -- lié à une commande (optionnel)
    last_message_at     TIMESTAMP,
    customer_unread     INT NOT NULL DEFAULT 0,
    agent_unread        INT NOT NULL DEFAULT 0,
    closed_at           TIMESTAMP,
    created_at          TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE messages (
    id                  UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    conversation_id     UUID NOT NULL REFERENCES conversations(id) ON DELETE CASCADE,
    sender_id           UUID NOT NULL REFERENCES users(id),
    content             TEXT,
    message_type        message_type NOT NULL DEFAULT 'TEXT',
    file_url            VARCHAR(500),
    file_name           VARCHAR(200),
    is_read             BOOLEAN NOT NULL DEFAULT FALSE,
    read_at             TIMESTAMP,
    created_at          TIMESTAMP NOT NULL DEFAULT NOW()
);

-- =============================================================
-- TABLES AVIS CLIENTS
-- =============================================================

CREATE TABLE reviews (
    id              UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    product_id      UUID NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    user_id         UUID NOT NULL REFERENCES users(id),
    order_id        UUID REFERENCES orders(id),
    rating          SMALLINT NOT NULL CHECK (rating BETWEEN 1 AND 5),
    title           VARCHAR(200),
    body            TEXT,
    is_verified     BOOLEAN NOT NULL DEFAULT FALSE,   -- achat vérifié
    is_approved     BOOLEAN NOT NULL DEFAULT FALSE,   -- approuvé par admin
    helpful_count   INT NOT NULL DEFAULT 0,
    created_at      TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMP NOT NULL DEFAULT NOW(),
    UNIQUE (product_id, user_id, order_id)
);



CREATE TABLE notifications (
    id              UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id         UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    type            notification_type NOT NULL,
    title           VARCHAR(200) NOT NULL,
    body            TEXT,
    is_read         BOOLEAN NOT NULL DEFAULT FALSE,
    reference_id    UUID,                            -- id de la commande, message, etc.
    reference_type  VARCHAR(50),                     -- 'ORDER', 'MESSAGE', etc.
    created_at      TIMESTAMP NOT NULL DEFAULT NOW()
);



CREATE TABLE refresh_tokens (
    id          UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id     UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token       VARCHAR(500) NOT NULL UNIQUE,
    device_info VARCHAR(300),
    ip_address  VARCHAR(45),
    expires_at  TIMESTAMP NOT NULL,
    revoked     BOOLEAN NOT NULL DEFAULT FALSE,
    created_at  TIMESTAMP NOT NULL DEFAULT NOW()
);




CREATE INDEX idx_users_email        ON users(email);
CREATE INDEX idx_users_role         ON users(role);


CREATE INDEX idx_categories_slug    ON categories(slug);
CREATE INDEX idx_categories_parent  ON categories(parent_id);


CREATE INDEX idx_products_slug      ON products(slug);
CREATE INDEX idx_products_category  ON products(category_id);
CREATE INDEX idx_products_active    ON products(is_active);
CREATE INDEX idx_products_featured  ON products(is_featured);
CREATE INDEX idx_products_search    ON products USING gin(to_tsvector('french', name || ' ' || COALESCE(description, '')));


CREATE INDEX idx_variants_product   ON product_variants(product_id);
CREATE INDEX idx_variants_sku       ON product_variants(sku);


CREATE INDEX idx_orders_customer    ON orders(customer_id);
CREATE INDEX idx_orders_status      ON orders(status);
CREATE INDEX idx_orders_number      ON orders(order_number);
CREATE INDEX idx_orders_created     ON orders(created_at DESC);


CREATE INDEX idx_payments_order     ON payments(order_id);
CREATE INDEX idx_payments_status    ON payments(status);


CREATE INDEX idx_cart_user          ON cart_items(user_id);


CREATE INDEX idx_conv_customer      ON conversations(customer_id);
CREATE INDEX idx_conv_agent         ON conversations(agent_id);
CREATE INDEX idx_conv_status        ON conversations(status);


CREATE INDEX idx_messages_conv      ON messages(conversation_id);
CREATE INDEX idx_messages_created   ON messages(created_at DESC);


CREATE INDEX idx_notif_user         ON notifications(user_id);
CREATE INDEX idx_notif_unread       ON notifications(user_id) WHERE is_read = FALSE;


CREATE INDEX idx_refresh_user       ON refresh_tokens(user_id);



CREATE OR REPLACE FUNCTION trigger_set_updated_at()
RETURNS TRIGGER AS $$
BEGIN
  NEW.updated_at = NOW();
  RETURN NEW;
END;
$$ LANGUAGE plpgsql;

DO $$
DECLARE
  t TEXT;
BEGIN
  FOREACH t IN ARRAY ARRAY[
    'users','categories','products','product_variants',
    'orders','payments','conversations','reviews'
  ]
  LOOP
    EXECUTE format('
      CREATE TRIGGER set_updated_at
      BEFORE UPDATE ON %I
      FOR EACH ROW EXECUTE FUNCTION trigger_set_updated_at();
    ', t);
  END LOOP;
END;
$$;

CREATE SEQUENCE order_number_seq START 10000;

CREATE OR REPLACE FUNCTION generate_order_number()
RETURNS TRIGGER AS $$
BEGIN
  NEW.order_number := 'ORD-' || TO_CHAR(NOW(), 'YYYYMM') || '-' || LPAD(nextval('order_number_seq')::TEXT, 5, '0');
  RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_order_number
BEFORE INSERT ON orders
FOR EACH ROW
WHEN (NEW.order_number IS NULL OR NEW.order_number = '')
EXECUTE FUNCTION generate_order_number();

CREATE OR REPLACE FUNCTION update_product_rating()
RETURNS TRIGGER AS $$
BEGIN
  UPDATE products
  SET
    avg_rating   = (SELECT ROUND(AVG(rating)::NUMERIC, 2) FROM reviews WHERE product_id = NEW.product_id AND is_approved = TRUE),
    review_count = (SELECT COUNT(*) FROM reviews WHERE product_id = NEW.product_id AND is_approved = TRUE)
  WHERE id = NEW.product_id;
  RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_update_rating
AFTER INSERT OR UPDATE ON reviews
FOR EACH ROW EXECUTE FUNCTION update_product_rating();

INSERT INTO users (first_name, last_name, email, password_hash, role, is_active, is_email_verified)
VALUES (
  'Super', 'Admin',
  'admin@ecommerce.mg',
  '$2a$12$LQv3c1yqBWVHxkd0LHAkCOYz6TtxMQJqhN8/LewdBPj4J/HS.iK8i',
  'ADMIN', TRUE, TRUE
);

-- Catégories de base
INSERT INTO categories (name, slug, sort_order) VALUES
  ('Vêtements',     'vetements',     1),
  ('Électronique',  'electronique',  2),
  ('Alimentation',  'alimentation',  3),
  ('Maison',        'maison',        4),
  ('Sport',         'sport',         5),
  ('Beauté',        'beaute',        6);

-- Sous-catégories Vêtements
WITH parent AS (SELECT id FROM categories WHERE slug = 'vetements')
INSERT INTO categories (parent_id, name, slug, sort_order)
SELECT parent.id, name, slug, sort_order FROM parent,
(VALUES
  ('Homme',  'vetements-homme',  1),
  ('Femme',  'vetements-femme',  2),
  ('Enfant', 'vetements-enfant', 3)
) AS sub(name, slug, sort_order);
