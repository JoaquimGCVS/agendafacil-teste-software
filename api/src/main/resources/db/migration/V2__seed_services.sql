INSERT INTO services (id, name, description, price, duration_minutes) VALUES
    (1, 'Corte de cabelo', 'Corte masculino ou feminino', 50.00, 30),
    (2, 'Barba', 'Aparar e modelar a barba', 35.00, 30),
    (3, 'Corte + Barba', 'Combo de corte de cabelo e barba', 80.00, 60),
    (4, 'Coloração', 'Coloração completa dos fios', 150.00, 90);

ALTER TABLE services ALTER COLUMN id RESTART WITH 5;
