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

-- Leave: the module stays locked until a leave period is defined. These statements do what Leave > Configure >
-- Leave Period does on its first save: a period from 1 January, the "defined" flag and the Leave menu items.
INSERT INTO ohrm_leave_period_history (leave_period_start_month, leave_period_start_day, created_at)
VALUES (1, 1, CURDATE());

INSERT INTO hs_hr_config (name, value)
VALUES ('leave_period_defined', 'Yes');

UPDATE ohrm_menu_item
SET status = 1
WHERE id IN (SELECT id
             FROM (SELECT item.id
                   FROM ohrm_menu_item item
                            JOIN ohrm_screen screen ON screen.id = item.screen_id
                            JOIN ohrm_module module ON module.id = screen.module_id
                   WHERE module.name = 'leave'
                   UNION
                   SELECT item.parent_id
                   FROM ohrm_menu_item item
                            JOIN ohrm_screen screen ON screen.id = item.screen_id
                            JOIN ohrm_module module ON module.id = screen.module_id
                   WHERE module.name = 'leave'
                     AND item.parent_id IS NOT NULL) AS leave_items);

INSERT INTO ohrm_leave_type (name)
VALUES ('CAN - Bereavement'),
       ('CAN - FMLA'),
       ('CAN - Personal'),
       ('CAN - Vacation'),
       ('US - Bereavement'),
       ('US - FMLA'),
       ('US - Personal'),
       ('US - Vacation');

-- Full-day holidays that come back every year, so leave dates must skip them as on the demo.
INSERT INTO ohrm_holiday (description, date, recurring, length)
VALUES ('New Year''s Day', '2026-01-01', 1, 0),
       ('Independence Day', '2026-07-04', 1, 0),
       ('Christmas Day', '2026-12-25', 1, 0),
       ('Boxing Day', '2026-12-26', 1, 0);
