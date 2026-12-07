-- Baseline data every environment provides, like the public demo: reference data the application needs and enough
-- employees for a second page in the employee list (50 per page). Tests create and delete their own data on top.

INSERT INTO ohrm_employment_status (name)
VALUES ('Full-Time Permanent'),
       ('Full-Time Contract'),
       ('Full-Time Probation'),
       ('Part-Time Contract'),
       ('Part-Time Internship'),
       ('Freelance');

-- SEED-001 to SEED-060; every third one is Full-Time Permanent.
INSERT INTO hs_hr_employee (employee_id, emp_firstname, emp_lastname, emp_status)
WITH RECURSIVE seq AS (SELECT 1 AS n UNION ALL SELECT n + 1 FROM seq WHERE n < 60)
SELECT CONCAT('SEED-', LPAD(n, 3, '0')),
       'Seed',
       CONCAT('Employee', LPAD(n, 3, '0')),
       IF(n % 3 = 0, (SELECT id FROM ohrm_employment_status WHERE name = 'Full-Time Permanent'), NULL)
FROM seq;
