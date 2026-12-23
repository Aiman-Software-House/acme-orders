-- Dev seed data: 20 customers, 30 products, 60 orders across statuses and MYT date boundaries.

INSERT INTO customers (name, email, phone, created_at) VALUES
('Aiman Hakim',       'aiman.hakim@example.my',       '+60123456701', '2026-09-01T02:00:00Z'),
('Nurul Aisyah',      'nurul.aisyah@example.my',      '+60123456702', '2026-09-02T03:15:00Z'),
('Haziq Danial',      'haziq.danial@example.my',      NULL,           '2026-09-03T04:30:00Z'),
('Siti Sarah',        'siti.sarah@example.my',        '+60123456704', '2026-09-04T05:00:00Z'),
('Muhammad Faris',    'faris.m@example.my',           '+60123456705', '2026-09-05T06:10:00Z'),
('Tan Wei Ming',      'weiming.tan@example.my',       '+60132221106', '2026-09-06T07:20:00Z'),
('Lim Mei Ling',      'meiling.lim@example.my',       NULL,           '2026-09-07T08:00:00Z'),
('Chong Jia Jun',     'jiajun.chong@example.my',      '+60132221108', '2026-09-08T09:05:00Z'),
('Wong Kar Wai',      'karwai.wong@example.my',       '+60132221109', '2026-09-09T10:30:00Z'),
('Lee Xin Yi',        'xinyi.lee@example.my',         '+60132221110', '2026-09-10T11:00:00Z'),
('Arjun Nair',        'arjun.nair@example.my',        '+60174443311', '2026-09-11T01:45:00Z'),
('Priya Devi',        'priya.devi@example.my',        NULL,           '2026-09-12T02:20:00Z'),
('Kavitha Raj',       'kavitha.raj@example.my',       '+60174443313', '2026-09-13T03:40:00Z'),
('Suresh Kumar',      'suresh.kumar@example.my',      '+60174443314', '2026-09-14T04:15:00Z'),
('Farah Nabilah',     'farah.nabilah@example.my',     '+60195556615', '2026-09-15T05:50:00Z'),
('Amirul Ashraf',     'amirul.ashraf@example.my',     '+60195556616', '2026-09-16T06:30:00Z'),
('Izzah Syahirah',    'izzah.s@example.my',           NULL,           '2026-09-17T07:10:00Z'),
('Daniel Ong',        'daniel.ong@example.my',        '+60167778818', '2026-09-18T08:45:00Z'),
('Hanna Sofea',       'hanna.sofea@example.my',       '+60167778819', '2026-09-19T09:15:00Z'),
('Zulhilmi Rashid',   'zulhilmi.r@example.my',        '+60167778820', '2026-09-20T10:00:00Z');

INSERT INTO products (sku, name, price_myr, stock_qty, active) VALUES
('KOP-001', 'Kopi O Kosong Pack (20s)',         19.99, 120, TRUE),
('TEH-002', 'Teh Tarik Premix Tin',              7.45, 200, TRUE),
('SNK-003', 'Keropok Lekor Chips',               3.33, 300, TRUE),
('KAY-004', 'Gula Melaka Kaya Jar 250g',        12.50,  85, TRUE),
('SAM-005', 'Sambal Bilis Crispy 200g',         16.80,  95, TRUE),
('MIE-006', 'Penang Prawn Mee Paste',            9.99, 140, TRUE),
('RND-007', 'Beef Rendang Cooking Paste',       11.45, 110, TRUE),
('LAK-008', 'Sarawak Laksa Paste 200g',         13.33,  90, TRUE),
('BTK-009', 'Hand-Printed Batik Tote Bag',      48.00,  40, TRUE),
('MUG-010', 'Kopitiam Ceramic Mug',             24.90,  75, TRUE),
('CHW-011', 'White Coffee Ipoh Old Town (15s)', 22.99, 100, TRUE),
('CHU-012', 'Hainanese Cham Powder',            18.45,  80, TRUE),
('BIS-013', 'Cream Crackers Family Tin',        14.20, 130, TRUE),
('NTL-014', 'Milo-Style Malt Drink 400g',       15.75, 150, TRUE),
('KLP-015', 'Pandan Coconut Cookies',            8.33, 180, TRUE),
('DRN-016', 'Freeze-Dried Durian Bites',        29.99,  60, TRUE),
('MNG-017', 'Dried Harumanis Mango Strips',     19.45,  70, TRUE),
('SGR-018', 'Organic Gula Melaka Blocks',       10.60, 110, TRUE),
('SOY-019', 'Sweet Soy Sauce Kecap Manis',       6.95, 160, TRUE),
('CHL-020', 'Kampar Spicy Chilli Oil',          17.33,  88, TRUE),
('RIC-021', 'Bario Highland Rice 1kg',          26.50,  65, TRUE),
('NDL-022', 'Kolo Mee Dried Noodles (5s)',       7.99, 210, TRUE),
('TEA-023', 'Cameron Highlands Black Tea',      21.45,  90, TRUE),
('COF-024', 'Liberica Single-Origin Beans',     38.90,  50, TRUE),
('JLY-025', 'Calamansi Lime Cordial 500ml',     12.33, 115, TRUE),
('PND-026', 'Pandan Extract Bottle 60ml',        5.45, 220, TRUE),
('BTR-027', 'Salted Egg Fish Skin Pack',        23.99,  70, TRUE),
('PNT-028', 'Roasted Garlic Peanuts',            4.85, 250, TRUE),
('GFT-029', 'KL Heritage Gift Box',             65.00,  30, TRUE),
('OLD-030', 'Seasonal Mooncake Tin (2025)',     58.00,   0, FALSE);

-- 60 orders generated deterministically with timestamps spanning Oct 31 - Dec 22 2026
-- including 00:00 - 08:00 MYT (16:00 - 23:59 UTC previous day) and month boundaries.
DO $$
DECLARE
    i INT;
    v_customer_id BIGINT;
    v_status TEXT;
    v_created TIMESTAMPTZ;
    v_order_id BIGINT;
    v_p1 BIGINT;
    v_p2 BIGINT;
    v_q1 INT;
    v_q2 INT;
    v_price1 NUMERIC(12,2);
    v_price2 NUMERIC(12,2);
    v_subtotal NUMERIC(12,2);
    v_tax NUMERIC(12,2);
    v_total NUMERIC(12,2);
    v_method TEXT;
    v_statuses TEXT[] := ARRAY['DRAFT','PLACED','PAID','SHIPPED','DELIVERED','CANCELLED'];
    v_methods  TEXT[] := ARRAY['CARD','FPX','EWALLET'];
    v_ref_prices NUMERIC(12,2)[] := ARRAY[19.99, 7.45, 3.33];
    v_times TIMESTAMPTZ[] := ARRAY[
        '2026-10-31T16:15:00Z', -- 2026-11-01 00:15 MYT (month boundary + early MYT)
        '2026-10-31T18:30:00Z', -- 2026-11-01 02:30 MYT
        '2026-10-31T22:45:00Z', -- 2026-11-01 06:45 MYT
        '2026-11-30T16:05:00Z', -- 2026-12-01 00:05 MYT (month boundary + early MYT)
        '2026-11-30T19:20:00Z', -- 2026-12-01 03:20 MYT
        '2026-11-30T23:50:00Z', -- 2026-12-01 07:50 MYT
        '2026-12-14T17:10:00Z', -- 2026-12-15 01:10 MYT
        '2026-12-14T20:00:00Z', -- 2026-12-15 04:00 MYT
        '2026-12-15T16:40:00Z', -- 2026-12-16 00:40 MYT
        '2026-12-16T21:15:00Z'  -- 2026-12-17 05:15 MYT
    ];
BEGIN
    FOR i IN 1..60 LOOP
        v_customer_id := ((i - 1) % 20) + 1;
        v_status := v_statuses[((i - 1) % 6) + 1];

        IF i <= 10 THEN
            v_created := v_times[i];
        ELSIF i <= 25 THEN
            v_created := ('2026-10-28T02:00:00Z'::timestamptz) + ((i - 10) * INTERVAL '11 hours');
        ELSIF i <= 45 THEN
            v_created := ('2026-11-20T16:30:00Z'::timestamptz) + ((i - 25) * INTERVAL '14 hours');
        ELSE
            v_created := ('2026-12-14T03:00:00Z'::timestamptz) + ((i - 45) * INTERVAL '12 hours');
        END IF;

        IF i % 3 = 1 THEN
            v_p1 := 1; -- 19.99
            v_p2 := 2; -- 7.45
        ELSIF i % 3 = 2 THEN
            v_p1 := 2; -- 7.45
            v_p2 := 3; -- 3.33
        ELSE
            v_p1 := ((i - 1) % 27) + 1;
            v_p2 := ((i + 4) % 27) + 1;
        END IF;

        v_q1 := 3 + (i % 5);        -- 3..7
        v_q2 := 3 + ((i + 2) % 5);  -- 3..7

        SELECT price_myr INTO v_price1 FROM products WHERE id = v_p1;
        SELECT price_myr INTO v_price2 FROM products WHERE id = v_p2;

        v_subtotal := ROUND((v_price1 * v_q1) + (v_price2 * v_q2), 2);
        v_tax := ROUND(v_subtotal * 0.08, 2);
        v_total := ROUND(v_subtotal + v_tax, 2);

        INSERT INTO orders (customer_id, status, subtotal, tax, total, created_at, updated_at)
        VALUES (v_customer_id, v_status, v_subtotal, v_tax, v_total, v_created, v_created + INTERVAL '15 minutes')
        RETURNING id INTO v_order_id;

        INSERT INTO order_items (order_id, product_id, quantity, unit_price)
        VALUES (v_order_id, v_p1, v_q1, v_price1),
               (v_order_id, v_p2, v_q2, v_price2);

        v_method := v_methods[((i - 1) % 3) + 1];

        IF v_status IN ('PAID', 'SHIPPED', 'DELIVERED') THEN
            INSERT INTO payments (order_id, amount, method, status, provider_ref, created_at)
            VALUES (v_order_id, v_total, v_method, 'SUCCEEDED', 'FAKE-SEED-' || LPAD(i::text, 4, '0'), v_created + INTERVAL '10 minutes');
        ELSIF v_status = 'PLACED' AND i % 12 = 2 THEN
            INSERT INTO payments (order_id, amount, method, status, provider_ref, created_at)
            VALUES (v_order_id, FLOOR(v_total) + 0.13, v_method, 'FAILED', 'FAKE-FAIL-' || LPAD(i::text, 4, '0'), v_created + INTERVAL '8 minutes');
        END IF;
    END LOOP;
END $$;
