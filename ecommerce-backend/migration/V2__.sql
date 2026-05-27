CREATE TABLE addresses
(
    id             UUID         NOT NULL,
    user_id        UUID         NOT NULL,
    full_name      VARCHAR(200) NOT NULL,
    phone          VARCHAR(20),
    street         VARCHAR(500) NOT NULL,
    city           VARCHAR(100) NOT NULL,
    state_province VARCHAR(100),
    postal_code    VARCHAR(20),
    country        VARCHAR(100) NOT NULL,
    is_default     BOOLEAN      NOT NULL,
    created_at     TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    CONSTRAINT pk_addresses PRIMARY KEY (id)
);

CREATE TABLE cart_items
(
    id         UUID    NOT NULL,
    user_id    UUID    NOT NULL,
    variant_id UUID    NOT NULL,
    quantity   INTEGER NOT NULL,
    added_at   TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    CONSTRAINT pk_cart_items PRIMARY KEY (id)
);

CREATE TABLE categories
(
    id          UUID         NOT NULL,
    parent_id   UUID,
    name        VARCHAR(200) NOT NULL,
    slug        VARCHAR(200) NOT NULL,
    description TEXT,
    image_url   VARCHAR(500),
    sort_order  INTEGER      NOT NULL,
    is_active   BOOLEAN      NOT NULL,
    created_at  TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated_at  TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    CONSTRAINT pk_categories PRIMARY KEY (id)
);

CREATE TABLE conversations
(
    id              UUID        NOT NULL,
    created_at      TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated_at      TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    customer_id     UUID        NOT NULL,
    agent_id        UUID,
    status          VARCHAR(20) NOT NULL,
    subject         VARCHAR(300),
    order_id        UUID,
    last_message_at TIMESTAMP WITHOUT TIME ZONE,
    customer_unread INTEGER     NOT NULL,
    agent_unread    INTEGER     NOT NULL,
    closed_at       TIMESTAMP WITHOUT TIME ZONE,
    CONSTRAINT pk_conversations PRIMARY KEY (id)
);

CREATE TABLE coupons
(
    id                  UUID           NOT NULL,
    code                VARCHAR(50)    NOT NULL,
    description         VARCHAR(300),
    discount_type       VARCHAR(20)    NOT NULL,
    discount_value      DECIMAL(10, 2) NOT NULL,
    min_order_amount    DECIMAL(12, 2),
    max_discount_amount DECIMAL(12, 2),
    usage_limit         INTEGER,
    usage_count         INTEGER        NOT NULL,
    is_active           BOOLEAN        NOT NULL,
    starts_at           TIMESTAMP WITHOUT TIME ZONE,
    expires_at          TIMESTAMP WITHOUT TIME ZONE,
    created_at          TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    CONSTRAINT pk_coupons PRIMARY KEY (id)
);

CREATE TABLE messages
(
    id              UUID        NOT NULL,
    conversation_id UUID        NOT NULL,
    sender_id       UUID        NOT NULL,
    content         TEXT,
    message_type    VARCHAR(20) NOT NULL,
    file_url        VARCHAR(500),
    file_name       VARCHAR(200),
    is_read         BOOLEAN     NOT NULL,
    read_at         TIMESTAMP WITHOUT TIME ZONE,
    created_at      TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    CONSTRAINT pk_messages PRIMARY KEY (id)
);

CREATE TABLE notifications
(
    id             UUID         NOT NULL,
    user_id        UUID         NOT NULL,
    type           VARCHAR(40)  NOT NULL,
    title          VARCHAR(200) NOT NULL,
    body           TEXT,
    is_read        BOOLEAN      NOT NULL,
    reference_id   UUID,
    reference_type VARCHAR(50),
    created_at     TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    CONSTRAINT pk_notifications PRIMARY KEY (id)
);

CREATE TABLE order_items
(
    id           UUID           NOT NULL,
    order_id     UUID           NOT NULL,
    variant_id   UUID,
    product_name VARCHAR(300)   NOT NULL,
    variant_info VARCHAR(200),
    sku          VARCHAR(100),
    quantity     INTEGER        NOT NULL,
    unit_price   DECIMAL(12, 2) NOT NULL,
    total_price  DECIMAL(12, 2) NOT NULL,
    image_url    VARCHAR(500),
    CONSTRAINT pk_order_items PRIMARY KEY (id)
);

CREATE TABLE order_status_history
(
    id         UUID        NOT NULL,
    order_id   UUID        NOT NULL,
    changed_by UUID,
    old_status VARCHAR(20),
    new_status VARCHAR(20) NOT NULL,
    note       TEXT,
    created_at TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    CONSTRAINT pk_order_status_history PRIMARY KEY (id)
);

CREATE TABLE orders
(
    id               UUID           NOT NULL,
    created_at       TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated_at       TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    customer_id      UUID           NOT NULL,
    address_id       UUID,
    handled_by       UUID,
    order_number     VARCHAR(30)    NOT NULL,
    status           VARCHAR(20)    NOT NULL,
    subtotal         DECIMAL(12, 2) NOT NULL,
    shipping_cost    DECIMAL(12, 2) NOT NULL,
    discount_amount  DECIMAL(12, 2) NOT NULL,
    tax_amount       DECIMAL(12, 2) NOT NULL,
    total_amount     DECIMAL(12, 2) NOT NULL,
    coupon_id        UUID,
    coupon_code      VARCHAR(50),
    shipping_address JSONB,
    notes            TEXT,
    cancelled_reason TEXT,
    shipped_at       TIMESTAMP WITHOUT TIME ZONE,
    delivered_at     TIMESTAMP WITHOUT TIME ZONE,
    CONSTRAINT pk_orders PRIMARY KEY (id)
);

CREATE TABLE payments
(
    id             UUID           NOT NULL,
    order_id       UUID           NOT NULL,
    provider       VARCHAR(20)    NOT NULL,
    transaction_id VARCHAR(200),
    amount         DECIMAL(12, 2) NOT NULL,
    currency       VARCHAR(10)    NOT NULL,
    status         VARCHAR(20)    NOT NULL,
    failure_reason VARCHAR(300),
    metadata       JSONB,
    refund_amount  DECIMAL(12, 2),
    refunded_at    TIMESTAMP WITHOUT TIME ZONE,
    paid_at        TIMESTAMP WITHOUT TIME ZONE,
    created_at     TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated_at     TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    CONSTRAINT pk_payments PRIMARY KEY (id)
);

CREATE TABLE product_images
(
    id         UUID         NOT NULL,
    product_id UUID         NOT NULL,
    url        VARCHAR(500) NOT NULL,
    alt_text   VARCHAR(200),
    sort_order INTEGER      NOT NULL,
    is_primary BOOLEAN      NOT NULL,
    created_at TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    CONSTRAINT pk_product_images PRIMARY KEY (id)
);

CREATE TABLE product_tags
(
    product_id UUID NOT NULL,
    tag        VARCHAR(80)
);

CREATE TABLE product_variants
(
    id                  UUID         NOT NULL,
    product_id          UUID         NOT NULL,
    sku                 VARCHAR(100) NOT NULL,
    color               VARCHAR(80),
    size                VARCHAR(80),
    material            VARCHAR(100),
    weight_grams        INTEGER,
    price_override      DECIMAL(12, 2),
    stock_quantity      INTEGER      NOT NULL,
    low_stock_threshold INTEGER      NOT NULL,
    image_url           VARCHAR(500),
    barcode             VARCHAR(100),
    is_active           BOOLEAN      NOT NULL,
    created_at          TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated_at          TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    CONSTRAINT pk_product_variants PRIMARY KEY (id)
);

CREATE TABLE products
(
    id             UUID           NOT NULL,
    created_at     TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated_at     TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    category_id    UUID,
    name           VARCHAR(300)   NOT NULL,
    slug           VARCHAR(300)   NOT NULL,
    description    TEXT,
    short_desc     VARCHAR(500),
    base_price     DECIMAL(12, 2) NOT NULL,
    compare_price  DECIMAL(12, 2),
    cost_price     DECIMAL(12, 2),
    brand          VARCHAR(150),
    main_image_url VARCHAR(500),
    is_active      BOOLEAN        NOT NULL,
    is_featured    BOOLEAN        NOT NULL,
    avg_rating     DECIMAL(3, 2),
    review_count   INTEGER        NOT NULL,
    total_sold     INTEGER        NOT NULL,
    meta_title     VARCHAR(200),
    meta_desc      VARCHAR(400),
    CONSTRAINT pk_products PRIMARY KEY (id)
);

CREATE TABLE refresh_tokens
(
    id          UUID         NOT NULL,
    user_id     UUID         NOT NULL,
    token       VARCHAR(500) NOT NULL,
    device_info VARCHAR(300),
    ip_address  VARCHAR(45),
    expires_at  TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    revoked     BOOLEAN      NOT NULL,
    created_at  TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    CONSTRAINT pk_refresh_tokens PRIMARY KEY (id)
);

CREATE TABLE reviews
(
    id            UUID     NOT NULL,
    product_id    UUID     NOT NULL,
    user_id       UUID     NOT NULL,
    order_id      UUID,
    rating        SMALLINT NOT NULL,
    title         VARCHAR(200),
    body          TEXT,
    is_verified   BOOLEAN  NOT NULL,
    is_approved   BOOLEAN  NOT NULL,
    helpful_count INTEGER  NOT NULL,
    created_at    TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated_at    TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    CONSTRAINT pk_reviews PRIMARY KEY (id)
);

CREATE TABLE users
(
    id                   UUID         NOT NULL,
    created_at           TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated_at           TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    first_name           VARCHAR(100) NOT NULL,
    last_name            VARCHAR(100) NOT NULL,
    email                VARCHAR(255) NOT NULL,
    password_hash        VARCHAR(255) NOT NULL,
    phone                VARCHAR(20),
    avatar_url           VARCHAR(500),
    role                 VARCHAR(20)  NOT NULL,
    is_active            BOOLEAN      NOT NULL,
    is_email_verified    BOOLEAN      NOT NULL,
    email_verify_token   VARCHAR(255),
    reset_password_token VARCHAR(255),
    reset_token_expires  TIMESTAMP WITHOUT TIME ZONE,
    last_login_at        TIMESTAMP WITHOUT TIME ZONE,
    CONSTRAINT pk_users PRIMARY KEY (id)
);

CREATE TABLE wishlist_items
(
    id         UUID NOT NULL,
    user_id    UUID NOT NULL,
    product_id UUID NOT NULL,
    added_at   TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    CONSTRAINT pk_wishlist_items PRIMARY KEY (id)
);

ALTER TABLE reviews
    ADD CONSTRAINT uc_947ddc8cb03099706291f62a7 UNIQUE (product_id, user_id, order_id);

ALTER TABLE categories
    ADD CONSTRAINT uc_categories_slug UNIQUE (slug);

ALTER TABLE coupons
    ADD CONSTRAINT uc_coupons_code UNIQUE (code);

ALTER TABLE wishlist_items
    ADD CONSTRAINT uc_e39e4b261733844b67007c8bb UNIQUE (user_id, product_id);

ALTER TABLE cart_items
    ADD CONSTRAINT uc_f1ac1556e654d7f2f65648e7a UNIQUE (user_id, variant_id);

ALTER TABLE orders
    ADD CONSTRAINT uc_orders_order_number UNIQUE (order_number);

ALTER TABLE product_variants
    ADD CONSTRAINT uc_product_variants_sku UNIQUE (sku);

ALTER TABLE products
    ADD CONSTRAINT uc_products_slug UNIQUE (slug);

ALTER TABLE refresh_tokens
    ADD CONSTRAINT uc_refresh_tokens_token UNIQUE (token);

ALTER TABLE users
    ADD CONSTRAINT uc_users_email UNIQUE (email);

ALTER TABLE addresses
    ADD CONSTRAINT FK_ADDRESSES_ON_USER FOREIGN KEY (user_id) REFERENCES users (id);

ALTER TABLE cart_items
    ADD CONSTRAINT FK_CART_ITEMS_ON_USER FOREIGN KEY (user_id) REFERENCES users (id);

ALTER TABLE cart_items
    ADD CONSTRAINT FK_CART_ITEMS_ON_VARIANT FOREIGN KEY (variant_id) REFERENCES product_variants (id);

ALTER TABLE categories
    ADD CONSTRAINT FK_CATEGORIES_ON_PARENT FOREIGN KEY (parent_id) REFERENCES categories (id);

ALTER TABLE conversations
    ADD CONSTRAINT FK_CONVERSATIONS_ON_AGENT FOREIGN KEY (agent_id) REFERENCES users (id);

ALTER TABLE conversations
    ADD CONSTRAINT FK_CONVERSATIONS_ON_CUSTOMER FOREIGN KEY (customer_id) REFERENCES users (id);

ALTER TABLE conversations
    ADD CONSTRAINT FK_CONVERSATIONS_ON_ORDER FOREIGN KEY (order_id) REFERENCES orders (id);

ALTER TABLE messages
    ADD CONSTRAINT FK_MESSAGES_ON_CONVERSATION FOREIGN KEY (conversation_id) REFERENCES conversations (id);

ALTER TABLE messages
    ADD CONSTRAINT FK_MESSAGES_ON_SENDER FOREIGN KEY (sender_id) REFERENCES users (id);

ALTER TABLE notifications
    ADD CONSTRAINT FK_NOTIFICATIONS_ON_USER FOREIGN KEY (user_id) REFERENCES users (id);

ALTER TABLE orders
    ADD CONSTRAINT FK_ORDERS_ON_ADDRESS FOREIGN KEY (address_id) REFERENCES addresses (id);

ALTER TABLE orders
    ADD CONSTRAINT FK_ORDERS_ON_COUPON FOREIGN KEY (coupon_id) REFERENCES coupons (id);

ALTER TABLE orders
    ADD CONSTRAINT FK_ORDERS_ON_CUSTOMER FOREIGN KEY (customer_id) REFERENCES users (id);

ALTER TABLE orders
    ADD CONSTRAINT FK_ORDERS_ON_HANDLED_BY FOREIGN KEY (handled_by) REFERENCES users (id);

ALTER TABLE order_items
    ADD CONSTRAINT FK_ORDER_ITEMS_ON_ORDER FOREIGN KEY (order_id) REFERENCES orders (id);

ALTER TABLE order_items
    ADD CONSTRAINT FK_ORDER_ITEMS_ON_VARIANT FOREIGN KEY (variant_id) REFERENCES product_variants (id);

ALTER TABLE order_status_history
    ADD CONSTRAINT FK_ORDER_STATUS_HISTORY_ON_CHANGED_BY FOREIGN KEY (changed_by) REFERENCES users (id);

ALTER TABLE order_status_history
    ADD CONSTRAINT FK_ORDER_STATUS_HISTORY_ON_ORDER FOREIGN KEY (order_id) REFERENCES orders (id);

ALTER TABLE payments
    ADD CONSTRAINT FK_PAYMENTS_ON_ORDER FOREIGN KEY (order_id) REFERENCES orders (id);

ALTER TABLE products
    ADD CONSTRAINT FK_PRODUCTS_ON_CATEGORY FOREIGN KEY (category_id) REFERENCES categories (id);

ALTER TABLE product_images
    ADD CONSTRAINT FK_PRODUCT_IMAGES_ON_PRODUCT FOREIGN KEY (product_id) REFERENCES products (id);

ALTER TABLE product_variants
    ADD CONSTRAINT FK_PRODUCT_VARIANTS_ON_PRODUCT FOREIGN KEY (product_id) REFERENCES products (id);

ALTER TABLE refresh_tokens
    ADD CONSTRAINT FK_REFRESH_TOKENS_ON_USER FOREIGN KEY (user_id) REFERENCES users (id);

ALTER TABLE reviews
    ADD CONSTRAINT FK_REVIEWS_ON_ORDER FOREIGN KEY (order_id) REFERENCES orders (id);

ALTER TABLE reviews
    ADD CONSTRAINT FK_REVIEWS_ON_PRODUCT FOREIGN KEY (product_id) REFERENCES products (id);

ALTER TABLE reviews
    ADD CONSTRAINT FK_REVIEWS_ON_USER FOREIGN KEY (user_id) REFERENCES users (id);

ALTER TABLE wishlist_items
    ADD CONSTRAINT FK_WISHLIST_ITEMS_ON_PRODUCT FOREIGN KEY (product_id) REFERENCES products (id);

ALTER TABLE wishlist_items
    ADD CONSTRAINT FK_WISHLIST_ITEMS_ON_USER FOREIGN KEY (user_id) REFERENCES users (id);

ALTER TABLE product_tags
    ADD CONSTRAINT fk_product_tags_on_product FOREIGN KEY (product_id) REFERENCES products (id);