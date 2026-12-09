-- Runs once, when the database volume is created. The tests read the database with this user, which can change
-- nothing. The orangehrm database does not exist yet: the OrangeHRM installer creates it later.
CREATE USER 'qa_reader'@'%' IDENTIFIED BY 'reader-local';
GRANT SELECT ON orangehrm.* TO 'qa_reader'@'%';
