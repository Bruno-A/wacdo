-- Demo data set for the development profile only.
-- Loaded by application-dev.properties (spring.sql.init.data-locations).
-- The production profile sets spring.sql.init.mode=never, so this file is never applied there.

-- Job positions
INSERT INTO job_position (title) VALUES ('Équipier polyvalent');
INSERT INTO job_position (title) VALUES ('Manager de Restaurant');
INSERT INTO job_position (title) VALUES ('Responsable de Quart');

-- Restaurants
--
-- The three first ones are the historical demo set: the assignments below refer to them by
-- id (1, 2 and 3), so they must keep their position.
INSERT INTO restaurant (name, address, postal_code, city)
VALUES ('WacDO Paris - Bastille', '12 Rue de la Roquette', '75011', 'Paris');
INSERT INTO restaurant (name, address, postal_code, city)
VALUES ('WacDO Bordeaux - Lac', '5 Quai des Chartrons', '33000', 'Bordeaux');
INSERT INTO restaurant (name, address, postal_code, city)
VALUES ('WacDO Lille - Vieux-Lille', '3 Place du Général de Gaulle', '59000', 'Lille');

-- The rest of the network, to give the listings enough rows to paginate.
INSERT INTO restaurant (name, address, postal_code, city) VALUES
    ('WacDO Aix-en-Provence - Cours Mirabeau', '40 Cours Mirabeau', '13100', 'Aix-en-Provence'),
    ('WacDO Amiens - Saint-Leu', '14 Rue de la République', '80000', 'Amiens'),
    ('WacDO Angers - Château', '5 Place Michel Debré', '49000', 'Angers'),
    ('WacDO Brest - Recouvrance', '11 Rue du Commandant Drogou', '29200', 'Brest'),
    ('WacDO Caen - Saint-Pierre', '12 Rue Saint-Pierre', '14000', 'Caen'),
    ('WacDO Dijon - Darcy', '8 Place Darcy', '21000', 'Dijon'),
    ('WacDO Le Havre - Vieux-Port', '3 Quai de Southampton', '76600', 'Le Havre'),
    ('WacDO Limoges - Halles', '6 Place Saint-Pierre', '87000', 'Limoges'),
    ('WacDO Lyon - Presqu''Île', '4 Place Bellecour', '69002', 'Lyon'),
    ('WacDO Marseille - Vieux-Port', '18 Quai des Belges', '13001', 'Marseille'),
    ('WacDO Montpellier - Écusson', '5 Place de la Comédie', '34000', 'Montpellier'),
    ('WacDO Nantes - Graslin', '2 Place du Graslin', '44000', 'Nantes'),
    ('WacDO Nice - Promenade', '45 Avenue Jean Médecin', '06000', 'Nice'),
    ('WacDO Orléans - Cathédrale', '3 Place de la République', '45000', 'Orléans'),
    ('WacDO Perpignan - Saint-Jacques', '18 Rue de la République', '66000', 'Perpignan'),
    ('WacDO Reims - Cathédrale', '12 Place du Cardinal Luçon', '51100', 'Reims'),
    ('WacDO Rennes - Thabor', '20 Rue Le Bastard', '35000', 'Rennes'),
    ('WacDO Rouen - Vieux-Marché', '30 Place du Vieux Marché', '76000', 'Rouen'),
    ('WacDO Strasbourg - Grande Île', '9 Place du Marché aux Cochons de Lait', '67000', 'Strasbourg'),
    ('WacDO Toulouse - Capitole', '7 Place du Capitole', '31000', 'Toulouse'),
    ('WacDO Tours - Plumereau', '9 Place Plumereau', '37000', 'Tours');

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

-- The rest of the team, to give the listing enough rows to paginate. They come after the four
-- above, which keep their ids because the assignments refer to them by id (1, 2 and 4).
-- None of them has a password: they are staff without access to the application.
INSERT INTO employee (last_name, first_name, email, hire_date, is_admin, password) VALUES
    ('Durand', 'Camille', 'camille.durand@wacdo.fr', DATE '2021-03-15', FALSE, NULL),
    ('Moreau', 'Lucas', 'lucas.moreau@wacdo.fr', DATE '2020-09-01', FALSE, NULL),
    ('Lefebvre', 'Emma', 'emma.lefebvre@wacdo.fr', DATE '2022-05-23', FALSE, NULL),
    ('Fontaine', 'Hugo', 'hugo.fontaine@wacdo.fr', DATE '2018-11-12', FALSE, NULL),
    ('Girard', 'Chloé', 'chloe.girard@wacdo.fr', DATE '2024-01-08', FALSE, NULL),
    ('Rousseau', 'Théo', 'theo.rousseau@wacdo.fr', DATE '2023-06-19', FALSE, NULL),
    ('Mercier', 'Manon', 'manon.mercier@wacdo.fr', DATE '2021-10-04', FALSE, NULL),
    ('Blanc', 'Nathan', 'nathan.blanc@wacdo.fr', DATE '2022-02-28', FALSE, NULL),
    ('Chevalier', 'Léa', 'lea.chevalier@wacdo.fr', DATE '2020-07-06', FALSE, NULL),
    ('Gauthier', 'Antoine', 'antoine.gauthier@wacdo.fr', DATE '2023-12-11', FALSE, NULL);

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

-- Technical timestamps
--
-- The rows above are inserted with plain SQL, so the persistence layer does not manage their
-- audit timestamps: they are filled here. The application fills them on its own for every row
-- it creates.
UPDATE restaurant SET created_at = CURRENT_TIMESTAMP, updated_at = CURRENT_TIMESTAMP;
UPDATE employee SET created_at = CURRENT_TIMESTAMP, updated_at = CURRENT_TIMESTAMP;
UPDATE job_position SET created_at = CURRENT_TIMESTAMP, updated_at = CURRENT_TIMESTAMP;
UPDATE assignment SET created_at = CURRENT_TIMESTAMP, updated_at = CURRENT_TIMESTAMP;
