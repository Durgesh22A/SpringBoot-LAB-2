-- Optional SQL seed script for PostgreSQL.
-- Run against the campus_lending database after the application creates the tables.
-- Note: Demo users and initial catalog items are also auto-seeded by DataSeeder on first startup.

INSERT INTO categories (name, description, created_at, updated_at) VALUES
    ('Cameras', 'DSLR and mirrorless cameras', NOW(), NOW()),
    ('Microphones', 'Shotgun and lapel microphones', NOW(), NOW()),
    ('Toolkits', 'Electronics and repair toolkits', NOW(), NOW())
ON CONFLICT (name) DO NOTHING;

INSERT INTO equipment_items (name, asset_tag, description, category_id, retired, created_at, updated_at)
SELECT 'Sony A7 IV Camera', 'CAM-001', 'Full-frame mirrorless kit with 28-70mm lens', id, FALSE, NOW(), NOW()
FROM categories WHERE name = 'Cameras'
ON CONFLICT (asset_tag) DO NOTHING;

INSERT INTO equipment_items (name, asset_tag, description, category_id, retired, created_at, updated_at)
SELECT 'Canon EOS R6 II', 'CAM-002', 'Mirrorless camera body with 50mm lens', id, FALSE, NOW(), NOW()
FROM categories WHERE name = 'Cameras'
ON CONFLICT (asset_tag) DO NOTHING;

INSERT INTO equipment_items (name, asset_tag, description, category_id, retired, created_at, updated_at)
SELECT 'Rode NTG4+ Shotgun Mic', 'MIC-001', 'Directional condenser boom microphone', id, FALSE, NOW(), NOW()
FROM categories WHERE name = 'Microphones'
ON CONFLICT (asset_tag) DO NOTHING;

INSERT INTO equipment_items (name, asset_tag, description, category_id, retired, created_at, updated_at)
SELECT 'iFixit Pro Tech Toolkit', 'TLK-001', '64-bit precision electronics repair kit', id, FALSE, NOW(), NOW()
FROM categories WHERE name = 'Toolkits'
ON CONFLICT (asset_tag) DO NOTHING;
