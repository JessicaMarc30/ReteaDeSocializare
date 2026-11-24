TRUNCATE friendships, users RESTART IDENTITY CASCADE;

INSERT INTO users (first_name, last_name) VALUES
('Ana', 'Pop'),
('Bogdan', 'Ionescu'),
('Mihaela', 'Mezei'),
('Sebastian', 'Martin'),
('Elena', 'Radu'),
('Florin', 'Stan'),
('Alin', 'Cotoc'),
('Horia', 'Vlad'),
('Ioana', 'Albu'),
('Jessica', 'Marc'),
('Rares', 'Marita'),
('Mara', 'Merlusca'),
('Alexandru', 'Dipsan'),
('Mihai', 'Florea'),
('Mihail', 'Nemes'),
('Maria', 'Marc');

INSERT INTO friendships (id1, id2, friends_from) VALUES
(1, 2,  now()),
(1, 3,  now()),
(1, 4,  now()),
(1, 5,  now()),
(1, 6,  now()),
(1, 7,  now()),
(1, 8,  now()),
(2, 3,  now()),
(5, 9,  now()),
(5, 11, now()),
(9, 10, now()),
(13, 14, now());