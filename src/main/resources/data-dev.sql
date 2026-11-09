-- Demo data set for the development profile only.
-- Loaded by application-dev.properties (spring.sql.init.data-locations).
-- The production profile sets spring.sql.init.mode=never, so this file is never applied there.

-- Job positions
INSERT INTO job_position (title) VALUES ('Équipier polyvalent');
INSERT INTO job_position (title) VALUES ('Manager de Restaurant');
INSERT INTO job_position (title) VALUES ('Responsable de Quart');

-- Restaurants
INSERT INTO restaurant (name, address, postal_code, city)
VALUES ('WacDO Paris - Bastille', '12 Rue de la Roquette', '75011', 'Paris');
INSERT INTO restaurant (name, address, postal_code, city)
VALUES ('WacDO Bordeaux - Lac', '5 Quai des Chartrons', '33000', 'Bordeaux');
INSERT INTO restaurant (name, address, postal_code, city)
VALUES ('WacDO Lille - Vieux-Lille', '3 Place du Général de Gaulle', '59000', 'Lille');

-- Collaborators. Passwords are BCrypt hashes of "wacdo" / "collaborateur".
INSERT INTO employee (last_name, first_name, email, hire_date, is_admin, password)
VALUES ('McRoy', 'Ronald', 'ronald.mcroy@wacdo.fr', DATE '2019-03-12', TRUE,
        '$2a$10$m39cvqncmLbmP9SWKEeps.eM5elefvx1XfZfcH099AfPqNxrOWhiy');
INSERT INTO employee (last_name, first_name, email, hire_date, is_admin, password)
VALUES ('Laitue', 'Alice', 'alice.laitue@wacdo.fr', DATE '2023-11-05', FALSE,
        '$2a$10$Ob2RSbl2ob.JZpBCOhqeeeARFiKOx73ShtiXlrL04.HMOYXSOILya');
INSERT INTO employee (last_name, first_name, email, hire_date, is_admin, password)
VALUES ('Patate', 'Pierre', 'pierre.patate@wacdo.fr', DATE '2026-01-10', FALSE, NULL);
INSERT INTO employee (last_name, first_name, email, hire_date, is_admin, password)
VALUES ('Frite', 'Julie', 'julie.frite@wacdo.fr', DATE '2022-06-20', FALSE,
        '$2a$10$Ob2RSbl2ob.JZpBCOhqeeeARFiKOx73ShtiXlrL04.HMOYXSOILya');

-- Current assignments (end_date IS NULL)
INSERT INTO assignment (start_date, end_date, employee_id, restaurant_id, job_position_id)
VALUES (DATE '2024-01-01', NULL, 1, 1, 2);
INSERT INTO assignment (start_date, end_date, employee_id, restaurant_id, job_position_id)
VALUES (DATE '2025-02-01', NULL, 2, 2, 1);
INSERT INTO assignment (start_date, end_date, employee_id, restaurant_id, job_position_id)
VALUES (DATE '2023-09-01', NULL, 4, 3, 3);

-- Past assignment (history)
INSERT INTO assignment (start_date, end_date, employee_id, restaurant_id, job_position_id)
VALUES (DATE '2022-06-20', DATE '2024-12-31', 2, 1, 1);
