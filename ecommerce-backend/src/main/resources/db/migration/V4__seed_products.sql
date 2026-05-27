-- =============================================================
-- SEED PRODUITS EXEMPLES
-- Objectif : Populer le catalogue avec des données par défaut.
-- =============================================================

DO $$
DECLARE
    cat_electronique_id UUID;
    cat_vetements_id UUID;
    cat_maison_id UUID;
    
    prod1_id UUID := uuid_generate_v4();
    prod2_id UUID := uuid_generate_v4();
    prod3_id UUID := uuid_generate_v4();
BEGIN
    SELECT id INTO cat_electronique_id FROM categories WHERE slug = 'electronique' LIMIT 1;
    SELECT id INTO cat_vetements_id FROM categories WHERE slug = 'vetements-homme' LIMIT 1;
    SELECT id INTO cat_maison_id FROM categories WHERE slug = 'maison' LIMIT 1;

    -- Produit 1 : Électronique (Smartphone)
    IF cat_electronique_id IS NOT NULL THEN
        INSERT INTO products (id, category_id, name, slug, description, short_desc, base_price, compare_price, cost_price, brand, main_image_url, is_active, is_featured, created_at, updated_at)
        VALUES (
            prod1_id, cat_electronique_id, 'Smartphone Pro X12', 'smartphone-pro-x12', 
            'Le dernier Smartphone haut de gamme équipé d''un écran OLED fluide 120Hz, et d''un appareil photo ultra précis 108MP.', 'Smartphone ultra performant.', 
            3500000, 3800000, 2500000, 'TechBrand', 'https://images.unsplash.com/photo-1598327105666-5b89351cb315?auto=format&fit=crop&q=80&w=600', TRUE, TRUE, NOW(), NOW()
        );
        
        -- Variantes Smartphone
        INSERT INTO product_variants (product_id, sku, color, stock_quantity, low_stock_threshold, price_override)
        VALUES (prod1_id, 'SMX12-BLK-128', 'Noir 128Go', 15, 5, NULL),
               (prod1_id, 'SMX12-WHT-256', 'Blanc 256Go', 8, 5, 3600000);
               
        -- Images Smartphone
        INSERT INTO product_images (product_id, url, alt_text, is_primary)
        VALUES (prod1_id, 'https://images.unsplash.com/photo-1598327105666-5b89351cb315?auto=format&fit=crop&q=80&w=600', 'Face avant', TRUE);
    END IF;

    -- Produit 2 : Vêtements Homme (T-shirt)
    IF cat_vetements_id IS NOT NULL THEN
        INSERT INTO products (id, category_id, name, slug, description, short_desc, base_price, brand, main_image_url, is_active, is_featured, created_at, updated_at)
        VALUES (
            prod2_id, cat_vetements_id, 'T-shirt Basique en Coton Bio', 'tshirt-basique-coton-bio', 
            'Un T-shirt ultra doux 100% coton naturel. Confort absolu pour votre journée, avec une coupe moderne.', 'Indispensable garde-robe en coton bio.', 
            45000, 'EcoWear', 'https://images.unsplash.com/photo-1521572163474-6864f9cf17ab?auto=format&fit=crop&q=80&w=600', TRUE, FALSE, NOW(), NOW()
        );
        
        -- Variantes T-shirt (incluant une alerte de stock bas)
        INSERT INTO product_variants (product_id, sku, color, size, stock_quantity)
        VALUES (prod2_id, 'TSHIRT-BLK-M', 'Noir', 'M', 50),
               (prod2_id, 'TSHIRT-BLK-L', 'Noir', 'L', 30),
               (prod2_id, 'TSHIRT-WHT-M', 'Blanc', 'M', 2); -- Stock faible pour l'alerte
               
        -- Images T-Shirt
        INSERT INTO product_images (product_id, url, alt_text, is_primary)
        VALUES (prod2_id, 'https://images.unsplash.com/photo-1521572163474-6864f9cf17ab?auto=format&fit=crop&q=80&w=600', 'T-shirt Basique', TRUE);
    END IF;

    -- Produit 3 : Maison (Canapé Scandinave)
    IF cat_maison_id IS NOT NULL THEN
        INSERT INTO products (id, category_id, name, slug, description, short_desc, base_price, compare_price, brand, main_image_url, is_active, is_featured, created_at, updated_at)
        VALUES (
            prod3_id, cat_maison_id, 'Canapé Scandinave 3 Places', 'canape-scandinave-3-places', 
            'Magnifique canapé au design épuré, confortable et moderne. Parfait pour rehausser votre salon avec élégance.', 'Canapé 3 places minimaliste.', 
            1200000, 1500000, 'HomeStyl', 'https://images.unsplash.com/photo-1555041469-a586c61ea9bc?auto=format&fit=crop&q=80&w=600', TRUE, TRUE, NOW(), NOW()
        );
        
        -- Variantes Canapé (inclut un stock à 0)
        INSERT INTO product_variants (product_id, sku, color, stock_quantity, price_override)
        VALUES (prod3_id, 'CAN-SCAN-GRIS', 'Gris', 10, NULL),
               (prod3_id, 'CAN-SCAN-BLEU', 'Bleu', 0, 1300000); -- Rupture de stock
               
        -- Images Canapé
        INSERT INTO product_images (product_id, url, alt_text, is_primary)
        VALUES (prod3_id, 'https://images.unsplash.com/photo-1555041469-a586c61ea9bc?auto=format&fit=crop&q=80&w=600', 'Canapé Gris Frontal', TRUE);
    END IF;

END $$;
