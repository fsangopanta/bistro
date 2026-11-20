DELETE FROM table_occupancies;
DELETE FROM reservations;
DELETE FROM restaurant_tables;

INSERT INTO restaurant_tables (label, capacity) VALUES ('Mesa 1', 2);
INSERT INTO restaurant_tables (label, capacity) VALUES ('Mesa 2', 4);
INSERT INTO restaurant_tables (label, capacity) VALUES ('Mesa 3', 8);
