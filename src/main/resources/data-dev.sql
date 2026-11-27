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
--
-- The last names are in upper case, like the ones the creation form stores. The emails keep
-- their lower case, which is what the usual email providers do.
--
-- The hire date of Alice LAITUE is the day of her first assignment: she was hired to work in
-- the restaurant of Lille - Vieux-Lille, where she begins her career.
INSERT INTO employee (last_name, first_name, email, hire_date, is_admin, password)
VALUES ('MCROY', 'Ronald', 'ronald.mcroy@wacdo.fr', DATE '2019-03-12', TRUE,
        '$2a$10$m39cvqncmLbmP9SWKEeps.eM5elefvx1XfZfcH099AfPqNxrOWhiy');
INSERT INTO employee (last_name, first_name, email, hire_date, is_admin, password)
VALUES ('LAITUE', 'Alice', 'alice.laitue@wacdo.fr', DATE '2019-05-13', FALSE,
        '$2a$10$Ob2RSbl2ob.JZpBCOhqeeeARFiKOx73ShtiXlrL04.HMOYXSOILya');
INSERT INTO employee (last_name, first_name, email, hire_date, is_admin, password)
VALUES ('PATATE', 'Pierre', 'pierre.patate@wacdo.fr', DATE '2026-01-10', FALSE, NULL);
INSERT INTO employee (last_name, first_name, email, hire_date, is_admin, password)
VALUES ('FRITE', 'Julie', 'julie.frite@wacdo.fr', DATE '2022-06-20', FALSE,
        '$2a$10$Ob2RSbl2ob.JZpBCOhqeeeARFiKOx73ShtiXlrL04.HMOYXSOILya');

-- The rest of the team, to give the listing enough rows to paginate. They come after the four
-- above, which keep their ids because the assignments refer to them by id (1, 2 and 4).
-- None of them has a password: they are staff without access to the application.
INSERT INTO employee (last_name, first_name, email, hire_date, is_admin, password) VALUES
    ('DURAND', 'Camille', 'camille.durand@wacdo.fr', DATE '2021-03-15', FALSE, NULL),
    ('MOREAU', 'Lucas', 'lucas.moreau@wacdo.fr', DATE '2020-09-01', FALSE, NULL),
    ('LEFEBVRE', 'Emma', 'emma.lefebvre@wacdo.fr', DATE '2022-05-23', FALSE, NULL),
    ('FONTAINE', 'Hugo', 'hugo.fontaine@wacdo.fr', DATE '2018-11-12', FALSE, NULL),
    ('GIRARD', 'Chloé', 'chloe.girard@wacdo.fr', DATE '2024-01-08', FALSE, NULL),
    ('ROUSSEAU', 'Théo', 'theo.rousseau@wacdo.fr', DATE '2023-06-19', FALSE, NULL),
    ('MERCIER', 'Manon', 'manon.mercier@wacdo.fr', DATE '2021-10-04', FALSE, NULL),
    ('BLANC', 'Nathan', 'nathan.blanc@wacdo.fr', DATE '2022-02-28', FALSE, NULL),
    ('CHEVALIER', 'Léa', 'lea.chevalier@wacdo.fr', DATE '2020-07-06', FALSE, NULL),
    ('GAUTHIER', 'Antoine', 'antoine.gauthier@wacdo.fr', DATE '2023-12-11', FALSE, NULL);

-- The collaborator who is available today, but already scheduled for later: he shows the
-- planned state of an assignment, and the availability the application reads.
--
-- He comes last, so that the assignments referring to the collaborators by their identifier
-- keep the identifiers they have.
INSERT INTO employee (last_name, first_name, email, hire_date, is_admin, password)
VALUES ('VACQUIN', 'Sylvie', 'sylvie.vacquin@wacdo.fr', DATE '2025-09-15', FALSE, NULL);

-- Current assignments
--
-- Two of them end in the future: the administrator prepared the rotation in advance, and the
-- collaborator leaves the restaurant on that day. He is still in post until then, and he is
-- available from that day on.
--
-- The end dates are relative, so that the demonstration holds whatever the day it runs. The
-- syntax is the one of H2, and this file is only loaded by the development profile.
INSERT INTO assignment (start_date, end_date, employee_id, restaurant_id, job_position_id)
VALUES (DATE '2024-01-01', NULL, 1, 1, 2);
INSERT INTO assignment (start_date, end_date, employee_id, restaurant_id, job_position_id)
VALUES (DATE '2025-02-01', DATEADD('DAY', -1, DATEADD('MONTH', 2, CURRENT_DATE)), 2, 2, 1);
INSERT INTO assignment (start_date, end_date, employee_id, restaurant_id, job_position_id)
VALUES (DATE '2023-09-01', DATEADD('DAY', -1, DATEADD('MONTH', 3, CURRENT_DATE)), 4, 3, 3);

-- Past assignment (history)
--
-- The assignment of Alice LAITUE in the restaurant of Paris - Bastille: she left it at the end
-- of 2024, before her current assignment in Bordeaux - Lac.
INSERT INTO assignment (start_date, end_date, employee_id, restaurant_id, job_position_id)
VALUES (DATE '2022-06-20', DATE '2024-12-31', 2, 1, 1);

-- The career of Alice LAITUE
--
-- She is the collaborator of the demo set whose parcours is visible: the three rotations
-- below tell his career before her current assignment, and they give the screen of the own
-- assignments a history to show. The periods follow each other without overlapping: nobody
-- is in two places at the same time.
INSERT INTO assignment (start_date, end_date, employee_id, restaurant_id, job_position_id) VALUES
    (DATE '2019-05-13', DATE '2020-01-03', 2, 3, 1),
    (DATE '2020-01-06', DATE '2021-02-26', 2, 2, 3),
    (DATE '2021-03-01', DATE '2022-06-19', 2, 3, 1);

-- The team in post of the restaurant of Paris - Bastille
--
-- The ten collaborators without a password, who are the staff of the demo set, all work in that
-- restaurant. The team holds eleven collaborators, so the listing of the team spans two pages
-- and the pagination is exercised rather than merely implemented.
--
-- The start dates follow the hire date of the collaborator, and a rotation ends the day before
-- the assignment that replaces it: nobody is in two places at the same time.
INSERT INTO assignment (start_date, end_date, employee_id, restaurant_id, job_position_id) VALUES
    (DATE '2024-02-05', NULL, 12, 1, 1),
    (DATE '2024-04-15', NULL, 13, 1, 3),
    (DATE '2024-06-03', NULL, 5, 1, 3),
    (DATE '2024-09-16', NULL, 8, 1, 1),
    (DATE '2024-11-04', NULL, 14, 1, 1),
    (DATE '2025-01-06', NULL, 9, 1, 2),
    (DATE '2025-03-17', NULL, 7, 1, 1),
    (DATE '2025-05-12', NULL, 11, 1, 3),
    (DATE '2025-08-04', NULL, 6, 1, 1),
    (DATE '2025-10-20', NULL, 10, 1, 3);

-- The assignments that have not started yet
--
-- The collaborators are not in post, and they are available until the day their assignment
-- starts. Two of them have an account, and they are the ones who show the "Affectations à venir"
-- section of the screen of the own assignments.
--
-- Each one starts the day after the assignment he leaves ends: nobody is in two places at the
-- same time. The start dates are relative, so that the demonstration holds whatever the day it
-- runs.
INSERT INTO assignment (start_date, end_date, employee_id, restaurant_id, job_position_id)
VALUES (DATEADD('MONTH', 2, CURRENT_DATE), NULL, 2,
        (SELECT id FROM restaurant WHERE name = 'WacDO Nantes - Graslin'), 1);
INSERT INTO assignment (start_date, end_date, employee_id, restaurant_id, job_position_id)
VALUES (DATEADD('MONTH', 3, CURRENT_DATE), NULL, 4,
        (SELECT id FROM restaurant WHERE name = 'WacDO Tours - Plumereau'), 3);
INSERT INTO assignment (start_date, end_date, employee_id, restaurant_id, job_position_id)
VALUES (DATEADD('MONTH', 3, CURRENT_DATE), NULL, 15,
        (SELECT id FROM restaurant WHERE name = 'WacDO Lille - Vieux-Lille'), 3);

-- Past assignments of that restaurant (history)
--
-- The rotations of the team: a collaborator who changed job position, or who was replaced in
-- his position.
INSERT INTO assignment (start_date, end_date, employee_id, restaurant_id, job_position_id) VALUES
    (DATE '2019-03-01', DATE '2024-09-10', 8, 1, 3),
    (DATE '2020-08-03', DATE '2024-04-10', 13, 1, 1),
    (DATE '2021-01-04', DATE '2025-07-31', 6, 1, 3),
    (DATE '2021-04-01', DATE '2024-05-31', 5, 1, 1);

-- Technical timestamps
--
-- The rows above are inserted with plain SQL, so the persistence layer does not manage their
-- audit timestamps: they are filled here. The application fills them on its own for every row
-- it creates.
UPDATE restaurant SET created_at = CURRENT_TIMESTAMP, updated_at = CURRENT_TIMESTAMP;
UPDATE employee SET created_at = CURRENT_TIMESTAMP, updated_at = CURRENT_TIMESTAMP;
UPDATE job_position SET created_at = CURRENT_TIMESTAMP, updated_at = CURRENT_TIMESTAMP;
UPDATE assignment SET created_at = CURRENT_TIMESTAMP, updated_at = CURRENT_TIMESTAMP;
