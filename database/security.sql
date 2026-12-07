
USE tripdb;


CREATE OR REPLACE VIEW User_public AS
  SELECT user_id, first_name, last_name, email, created_at
  FROM `User`;


DROP USER IF EXISTS 'tripapp'@'localhost';
DROP USER IF EXISTS 'tripapp'@'127.0.0.1';
DROP USER IF EXISTS 'tripreport'@'localhost';
DROP USER IF EXISTS 'tripreport'@'127.0.0.1';
DROP ROLE IF EXISTS trip_app_role;
DROP ROLE IF EXISTS trip_report_role;


CREATE ROLE trip_app_role;


GRANT SELECT, INSERT, UPDATE, DELETE ON tripdb.Trip           TO trip_app_role;
GRANT SELECT, INSERT, UPDATE, DELETE ON tripdb.Joins          TO trip_app_role;
GRANT SELECT, INSERT, UPDATE, DELETE ON tripdb.Itinerary      TO trip_app_role;
GRANT SELECT, INSERT, UPDATE, DELETE ON tripdb.Itinerary_item TO trip_app_role;
GRANT SELECT, INSERT, UPDATE, DELETE ON tripdb.Expense        TO trip_app_role;
GRANT SELECT, INSERT, UPDATE, DELETE ON tripdb.Shares         TO trip_app_role;
GRANT SELECT, INSERT, UPDATE, DELETE ON tripdb.Charges        TO trip_app_role;
GRANT SELECT, INSERT, UPDATE, DELETE ON tripdb.User_phone     TO trip_app_role;


GRANT SELECT, INSERT, UPDATE ON tripdb.`User` TO trip_app_role;
GRANT SELECT ON tripdb.User_public TO trip_app_role;


GRANT SELECT, INSERT ON tripdb.City TO trip_app_role;
GRANT SELECT ON tripdb.Place      TO trip_app_role;
GRANT SELECT ON tripdb.Category   TO trip_app_role;
GRANT SELECT ON tripdb.Classifies TO trip_app_role;


GRANT SELECT ON tripdb.Expense_audit TO trip_app_role;


GRANT EXECUTE ON PROCEDURE tripdb.create_trip TO trip_app_role;


CREATE ROLE trip_report_role;
GRANT SELECT ON tripdb.Trip           TO trip_report_role;
GRANT SELECT ON tripdb.Itinerary      TO trip_report_role;
GRANT SELECT ON tripdb.Itinerary_item TO trip_report_role;
GRANT SELECT ON tripdb.Expense        TO trip_report_role;
GRANT SELECT ON tripdb.Shares         TO trip_report_role;
GRANT SELECT ON tripdb.City           TO trip_report_role;
GRANT SELECT ON tripdb.Place          TO trip_report_role;
GRANT SELECT ON tripdb.User_public    TO trip_report_role;


CREATE USER 'tripapp'@'localhost' IDENTIFIED BY 'tripapp_dev_pw';
CREATE USER 'tripapp'@'127.0.0.1' IDENTIFIED BY 'tripapp_dev_pw';
GRANT trip_app_role TO 'tripapp'@'localhost';
GRANT trip_app_role TO 'tripapp'@'127.0.0.1';
SET DEFAULT ROLE trip_app_role FOR 'tripapp'@'localhost';
SET DEFAULT ROLE trip_app_role FOR 'tripapp'@'127.0.0.1';

CREATE USER 'tripreport'@'localhost' IDENTIFIED BY 'tripreport_dev_pw';
CREATE USER 'tripreport'@'127.0.0.1' IDENTIFIED BY 'tripreport_dev_pw';
GRANT trip_report_role TO 'tripreport'@'localhost';
GRANT trip_report_role TO 'tripreport'@'127.0.0.1';
SET DEFAULT ROLE trip_report_role FOR 'tripreport'@'localhost';
SET DEFAULT ROLE trip_report_role FOR 'tripreport'@'127.0.0.1';



