ALTER TABLE products ADD COLUMN weight_kg NUMERIC(10,3);
ALTER TABLE products ADD COLUMN width_cm INTEGER;
ALTER TABLE products ADD COLUMN height_cm INTEGER;
ALTER TABLE products ADD COLUMN length_cm INTEGER;

UPDATE products SET weight_kg = 3.5, width_cm = 25, height_cm = 20, length_cm = 20 WHERE id = 'PRD-seed-01';
UPDATE products SET weight_kg = 3.2, width_cm = 24, height_cm = 19, length_cm = 19 WHERE id = 'PRD-seed-02';
UPDATE products SET weight_kg = 0.1, width_cm = 10, height_cm = 5, length_cm = 5 WHERE id = 'PRD-seed-03';
UPDATE products SET weight_kg = 0.12, width_cm = 10, height_cm = 5, length_cm = 5 WHERE id = 'PRD-seed-04';
UPDATE products SET weight_kg = 16, width_cm = 30, height_cm = 30, length_cm = 60 WHERE id = 'PRD-seed-05';
UPDATE products SET weight_kg = 19, width_cm = 30, height_cm = 30, length_cm = 65 WHERE id = 'PRD-seed-06';
UPDATE products SET weight_kg = 0.05, width_cm = 6, height_cm = 4, length_cm = 4 WHERE id = 'PRD-seed-07';
UPDATE products SET weight_kg = 0.03, width_cm = 5, height_cm = 4, length_cm = 3 WHERE id = 'PRD-seed-08';
UPDATE products SET weight_kg = 0.15, width_cm = 10, height_cm = 8, length_cm = 5 WHERE id = 'PRD-seed-09';
UPDATE products SET weight_kg = 0.2, width_cm = 10, height_cm = 6, length_cm = 6 WHERE id = 'PRD-seed-10';
UPDATE products SET weight_kg = 15.5, width_cm = 30, height_cm = 30, length_cm = 15 WHERE id = 'PRD-seed-11';
UPDATE products SET weight_kg = 5.2, width_cm = 35, height_cm = 25, length_cm = 10 WHERE id = 'PRD-seed-12';
UPDATE products SET weight_kg = 0.6, width_cm = 25, height_cm = 20, length_cm = 15 WHERE id = 'PRD-seed-13';
UPDATE products SET weight_kg = 0.3, width_cm = 30, height_cm = 15, length_cm = 5 WHERE id = 'PRD-seed-14';
UPDATE products SET weight_kg = 3, width_cm = 50, height_cm = 30, length_cm = 15 WHERE id = 'PRD-seed-15';
UPDATE products SET weight_kg = 0.05, width_cm = 10, height_cm = 5, length_cm = 3 WHERE id = 'PRD-seed-16';

-- Fallback for any product created before this migration without dimensions yet
-- (admin must still fill in real values; this just keeps the NOT NULL constraint satisfiable).
UPDATE products SET weight_kg = 1, width_cm = 20, height_cm = 15, length_cm = 10 WHERE weight_kg IS NULL;

ALTER TABLE products ALTER COLUMN weight_kg SET NOT NULL;
ALTER TABLE products ALTER COLUMN width_cm SET NOT NULL;
ALTER TABLE products ALTER COLUMN height_cm SET NOT NULL;
ALTER TABLE products ALTER COLUMN length_cm SET NOT NULL;
