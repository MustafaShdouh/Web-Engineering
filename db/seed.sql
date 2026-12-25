-- LabRes : initial data (owner S1). Run after schema.sql:  psql -d labres -f db/seed.sql
-- The ids follow the insertion order: schema.sql has just recreated the sequences.

INSERT INTO faculty (name) VALUES
    ('Engineering'),
    ('Science'),
    ('Information Technology');

INSERT INTO department (faculty_id, name) VALUES
    (1, 'Computer Engineering'),
    (1, 'Electrical Engineering'),
    (2, 'Physics'),
    (2, 'Chemistry'),
    (3, 'Software Engineering'),
    (3, 'Computer Science');

-- The single settings row, with the defaults of schema.sql.
INSERT INTO system_settings (id) VALUES (1);

INSERT INTO resource_category (resource_type, name) VALUES
    ('LABORATORY', 'Teaching Lab'),
    ('LABORATORY', 'Research Lab'),
    ('COMPUTER_WORKSTATION', 'High-Performance Workstation'),
    ('SCIENTIFIC_EQUIPMENT', 'Measurement'),
    ('MEETING_ROOM', 'Seminar Room');

-- System administrator: admin@university.edu / ChangeMe!2026 (BCrypt cost 12, from Passwords.hash).
INSERT INTO app_user (full_name, email, password_hash, university_id, faculty_id, department_id, role) VALUES
    ('System Administrator', 'admin@university.edu',
     '$2a$12$iTDvCeuhtwzJOCtxdYikWOr/wHGh7lSlMr1gQVO5DwFDmT50Y.msO', 'ADMIN-0001', 3, 5, 'SYS_ADMIN');
