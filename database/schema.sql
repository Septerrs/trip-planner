DROP DATABASE IF EXISTS tripdb;
CREATE DATABASE tripdb CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE tripdb;
-- =====================================================================
-- PEOPLE & TRIPS
-- =====================================================================

CREATE TABLE `User` (
  user_id       INT          NOT NULL AUTO_INCREMENT,
  first_name    VARCHAR(50)  NOT NULL,
  last_name     VARCHAR(50)  NOT NULL,
  email         VARCHAR(100) NOT NULL,
  password_hash VARCHAR(255) NOT NULL,            -- bcrypt hash (was char(64) SHA-256)
  created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (user_id),
  UNIQUE KEY uq_user_email (email),
  CONSTRAINT chk_user_email CHECK (email LIKE '%_@_%._%')
) ENGINE=InnoDB;

CREATE TABLE User_phone (
  phone   VARCHAR(20) NOT NULL,
  user_id INT         NOT NULL,
  PRIMARY KEY (phone),
  KEY idx_phone_user (user_id),
  CONSTRAINT fk_phone_user FOREIGN KEY (user_id) REFERENCES `User` (user_id)
    ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB;

CREATE TABLE Trip (
  trip_id     INT          NOT NULL AUTO_INCREMENT,
  trip_name   VARCHAR(100) NOT NULL,
  description TEXT         DEFAULT NULL,
  start_date  DATE         NOT NULL,
  end_date    DATE         NOT NULL,
  created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (trip_id),
  CONSTRAINT chk_trip_dates CHECK (end_date >= start_date)
) ENGINE=InnoDB;

-- Who is on which trip. Two roles: 'owner' (trip creator) and 'member'.
-- owner_of_trip holds the trip_id only on the owner's row (NULL for members);
-- the UNIQUE key on it guarantees each trip has at most ONE owner.
CREATE TABLE Joins (
  user_id       INT         NOT NULL,
  trip_id       INT         NOT NULL,
  role          VARCHAR(20) NOT NULL DEFAULT 'member',
  owner_of_trip INT AS (IF(role = 'owner', trip_id, NULL)) PERSISTENT,
  PRIMARY KEY (user_id, trip_id),
  KEY idx_joins_trip (trip_id),
  UNIQUE KEY uq_one_owner_per_trip (owner_of_trip),
  CONSTRAINT fk_joins_user FOREIGN KEY (user_id) REFERENCES `User` (user_id)
    ON DELETE CASCADE ON UPDATE CASCADE,
  -- (no ON UPDATE CASCADE here: MariaDB does not allow it on a column that
  --  a generated column depends on; trip ids never change anyway)
  CONSTRAINT fk_joins_trip FOREIGN KEY (trip_id) REFERENCES Trip (trip_id)
    ON DELETE CASCADE,
  CONSTRAINT chk_joins_role CHECK (role IN ('owner', 'member'))
) ENGINE=InnoDB;

-- =====================================================================
-- PLACES (reference data - read-only for the app)
-- =====================================================================

CREATE TABLE City (
  city_id   INT          NOT NULL AUTO_INCREMENT,
  city_name VARCHAR(100) NOT NULL,
  region    VARCHAR(100) DEFAULT NULL,
  country   VARCHAR(100) NOT NULL,
  PRIMARY KEY (city_id),
  UNIQUE KEY uq_city (city_name, region, country)
) ENGINE=InnoDB;

CREATE TABLE Place (
  place_id    INT           NOT NULL AUTO_INCREMENT,
  name        VARCHAR(150)  NOT NULL,
  description TEXT          DEFAULT NULL,
  place_type  VARCHAR(30)   NOT NULL,
  price_range VARCHAR(4)    DEFAULT NULL,
  rating      DECIMAL(2,1)  DEFAULT NULL,
  street      VARCHAR(150)  DEFAULT NULL,
  postal_code VARCHAR(20)   DEFAULT NULL,
  city_id     INT           NOT NULL,
  PRIMARY KEY (place_id),
  KEY idx_place_city (city_id),
  CONSTRAINT fk_place_city FOREIGN KEY (city_id) REFERENCES City (city_id)
    ON UPDATE CASCADE,
  CONSTRAINT chk_place_type CHECK (place_type IN
    ('restaurant', 'attraction', 'hotel', 'museum', 'park', 'shop', 'nightlife', 'transport')),
  CONSTRAINT chk_place_price  CHECK (price_range IN ('$', '$$', '$$$', '$$$$')),
  CONSTRAINT chk_place_rating CHECK (rating BETWEEN 0.0 AND 5.0)
) ENGINE=InnoDB;

CREATE TABLE Category (
  category_id   INT         NOT NULL AUTO_INCREMENT,
  category_type VARCHAR(50) NOT NULL,
  PRIMARY KEY (category_id),
  UNIQUE KEY uq_category_type (category_type)
) ENGINE=InnoDB;

-- Tags on places (many-to-many between Category and Place)
CREATE TABLE Classifies (
  category_id INT NOT NULL,
  place_id    INT NOT NULL,
  PRIMARY KEY (category_id, place_id),
  KEY idx_classifies_place (place_id),
  CONSTRAINT fk_classifies_category FOREIGN KEY (category_id) REFERENCES Category (category_id)
    ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT fk_classifies_place FOREIGN KEY (place_id) REFERENCES Place (place_id)
    ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB;

-- =====================================================================
-- PLANNING
-- =====================================================================

-- One city stop within a trip
CREATE TABLE Itinerary (
  itinerary_id   INT  NOT NULL AUTO_INCREMENT,
  arrival_date   DATE NOT NULL,
  departure_date DATE NOT NULL,
  notes          TEXT DEFAULT NULL,
  trip_id        INT  NOT NULL,
  city_id        INT  NOT NULL,
  PRIMARY KEY (itinerary_id),
  KEY idx_itinerary_trip (trip_id),
  KEY idx_itinerary_city (city_id),
  CONSTRAINT fk_itinerary_trip FOREIGN KEY (trip_id) REFERENCES Trip (trip_id)
    ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT fk_itinerary_city FOREIGN KEY (city_id) REFERENCES City (city_id)
    ON UPDATE CASCADE,
  CONSTRAINT chk_itinerary_dates CHECK (departure_date >= arrival_date)
) ENGINE=InnoDB;

-- One scheduled activity in a city stop (weak entity: key = itinerary_id + item_no)
CREATE TABLE Itinerary_item (
  itinerary_id   INT         NOT NULL,
  item_no        INT         NOT NULL,
  item_type      VARCHAR(20) NOT NULL,
  scheduled_date DATE        NOT NULL,
  start_time     TIME        DEFAULT NULL,
  end_time       TIME        DEFAULT NULL,
  notes          TEXT        DEFAULT NULL,
  place_id       INT         DEFAULT NULL,
  place_name     VARCHAR(150) DEFAULT NULL,
  PRIMARY KEY (itinerary_id, item_no),
  KEY idx_item_place (place_id),
  CONSTRAINT fk_item_itinerary FOREIGN KEY (itinerary_id) REFERENCES Itinerary (itinerary_id)
    ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT fk_item_place FOREIGN KEY (place_id) REFERENCES Place (place_id)
    ON DELETE SET NULL ON UPDATE CASCADE,
  CONSTRAINT chk_item_type CHECK (item_type IN
    ('meal', 'activity', 'sightseeing', 'lodging', 'transport', 'shopping', 'other')),
  CONSTRAINT chk_item_times CHECK (end_time IS NULL OR start_time IS NULL OR end_time > start_time)
) ENGINE=InnoDB;

-- =====================================================================
-- MONEY
-- =====================================================================

-- Something one member (user_id) paid for on a trip
CREATE TABLE Expense (
  expense_id       INT           NOT NULL AUTO_INCREMENT,
  description      VARCHAR(255)  DEFAULT NULL,
  amount           DECIMAL(10,2) NOT NULL,
  expense_date     DATE          NOT NULL,
  expense_category VARCHAR(30)   DEFAULT NULL,
  expense_location VARCHAR(150)  DEFAULT NULL,
  user_id          INT           NOT NULL,     -- who paid
  trip_id          INT           NOT NULL,
  PRIMARY KEY (expense_id),
  KEY idx_expense_user (user_id),
  KEY idx_expense_trip (trip_id),
  CONSTRAINT fk_expense_user FOREIGN KEY (user_id) REFERENCES `User` (user_id)
    ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT fk_expense_trip FOREIGN KEY (trip_id) REFERENCES Trip (trip_id)
    ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT chk_expense_amount CHECK (amount > 0),
  CONSTRAINT chk_expense_category CHECK (expense_category IN
    ('food', 'lodging', 'transport', 'activities', 'shopping', 'other'))
) ENGINE=InnoDB;

-- How each expense is split: one row per person
CREATE TABLE Shares (
  user_id      INT           NOT NULL,
  expense_id   INT           NOT NULL,
  share_amount DECIMAL(10,2) NOT NULL,
  PRIMARY KEY (user_id, expense_id),
  KEY idx_shares_expense (expense_id),
  CONSTRAINT fk_shares_user FOREIGN KEY (user_id) REFERENCES `User` (user_id)
    ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT fk_shares_expense FOREIGN KEY (expense_id) REFERENCES Expense (expense_id)
    ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT chk_share_amount CHECK (share_amount >= 0)
) ENGINE=InnoDB;

-- Optional link from an expense to the catalog place it was spent at
CREATE TABLE Charges (
  expense_id INT NOT NULL,
  place_id   INT NOT NULL,
  PRIMARY KEY (expense_id),
  KEY idx_charges_place (place_id),
  CONSTRAINT fk_charges_expense FOREIGN KEY (expense_id) REFERENCES Expense (expense_id)
    ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT fk_charges_place FOREIGN KEY (place_id) REFERENCES Place (place_id)
    ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB;



CREATE TABLE Expense_audit (
  audit_id        INT           NOT NULL AUTO_INCREMENT,
  expense_id      INT           NOT NULL,
  trip_id         INT           NOT NULL,
  action          VARCHAR(10)   NOT NULL,        
  old_amount      DECIMAL(10,2) DEFAULT NULL,
  new_amount      DECIMAL(10,2) DEFAULT NULL,
  old_description VARCHAR(255)  DEFAULT NULL,
  new_description VARCHAR(255)  DEFAULT NULL,
  app_user_id     INT           DEFAULT NULL,    
  db_user         VARCHAR(100)  NOT NULL,       
  changed_at      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (audit_id),
  KEY idx_audit_expense (expense_id),
  KEY idx_audit_trip (trip_id),
  CONSTRAINT chk_audit_action CHECK (action IN ('UPDATE', 'DELETE'))
) ENGINE=InnoDB;



DELIMITER //

-- Rule 1: a city stop's dates must fall within its trip's dates
CREATE TRIGGER trg_itinerary_dates_ins
BEFORE INSERT ON Itinerary
FOR EACH ROW
BEGIN
  IF EXISTS (SELECT 1 FROM Trip t
             WHERE t.trip_id = NEW.trip_id
               AND (NEW.arrival_date < t.start_date OR NEW.departure_date > t.end_date)) THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'City stop dates must be within the trip dates.';
  END IF;
END //

CREATE TRIGGER trg_itinerary_dates_upd
BEFORE UPDATE ON Itinerary
FOR EACH ROW
BEGIN
  IF EXISTS (SELECT 1 FROM Trip t
             WHERE t.trip_id = NEW.trip_id
               AND (NEW.arrival_date < t.start_date OR NEW.departure_date > t.end_date)) THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'City stop dates must be within the trip dates.';
  END IF;
END //

-- Rule 2: a trip's dates cannot shrink so that existing stops or expenses fall outside
CREATE TRIGGER trg_trip_dates_upd
BEFORE UPDATE ON Trip
FOR EACH ROW
BEGIN
  IF EXISTS (SELECT 1 FROM Itinerary i
             WHERE i.trip_id = NEW.trip_id
               AND (i.arrival_date < NEW.start_date OR i.departure_date > NEW.end_date)) THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'New trip dates would leave some city stops outside the trip.';
  END IF;
  IF EXISTS (SELECT 1 FROM Expense e
             WHERE e.trip_id = NEW.trip_id
               AND (e.expense_date < NEW.start_date OR e.expense_date > NEW.end_date)) THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'New trip dates would leave some expenses outside the trip.';
  END IF;
END //

-- Rule 3: an expense date must fall within its trip's dates
CREATE TRIGGER check_expense_date
BEFORE INSERT ON Expense
FOR EACH ROW
BEGIN
  IF NEW.expense_date < (SELECT start_date FROM Trip WHERE trip_id = NEW.trip_id)
     OR NEW.expense_date > (SELECT end_date FROM Trip WHERE trip_id = NEW.trip_id) THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'Expense date must be within the trip dates.';
  END IF;
END //

CREATE TRIGGER check_expense_date_upd
BEFORE UPDATE ON Expense
FOR EACH ROW
BEGIN
  IF NEW.expense_date < (SELECT start_date FROM Trip WHERE trip_id = NEW.trip_id)
     OR NEW.expense_date > (SELECT end_date FROM Trip WHERE trip_id = NEW.trip_id) THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'Expense date must be within the trip dates.';
  END IF;
END //

-- Rule 4: only members of the trip can be given a share of its expense
CREATE TRIGGER check_share_member
BEFORE INSERT ON Shares
FOR EACH ROW
BEGIN
  IF NOT EXISTS (SELECT 1 FROM Expense e
                 JOIN Joins j ON e.trip_id = j.trip_id
                 WHERE e.expense_id = NEW.expense_id
                   AND j.user_id = NEW.user_id) THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'This user is not a member of the trip for this expense.';
  END IF;
END //

CREATE TRIGGER check_share_member_upd
BEFORE UPDATE ON Shares
FOR EACH ROW
BEGIN
  IF NOT EXISTS (SELECT 1 FROM Expense e
                 JOIN Joins j ON e.trip_id = j.trip_id
                 WHERE e.expense_id = NEW.expense_id
                   AND j.user_id = NEW.user_id) THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'This user is not a member of the trip for this expense.';
  END IF;
END //

-- Rule 5 (security / audit trail): log every change and deletion of an expense
CREATE TRIGGER trg_expense_audit_upd
AFTER UPDATE ON Expense
FOR EACH ROW
BEGIN
  INSERT INTO Expense_audit (expense_id, trip_id, action, old_amount, new_amount,
                             old_description, new_description, app_user_id, db_user)
  VALUES (OLD.expense_id, OLD.trip_id, 'UPDATE', OLD.amount, NEW.amount,
          OLD.description, NEW.description, @app_user_id, USER());
END //

CREATE TRIGGER trg_expense_audit_del
AFTER DELETE ON Expense
FOR EACH ROW
BEGIN
  INSERT INTO Expense_audit (expense_id, trip_id, action, old_amount, new_amount,
                             old_description, new_description, app_user_id, db_user)
  VALUES (OLD.expense_id, OLD.trip_id, 'DELETE', OLD.amount, NULL,
          OLD.description, NULL, @app_user_id, USER());
END //



CREATE PROCEDURE create_trip(
  IN  p_trip_name   VARCHAR(100),
  IN  p_description TEXT,
  IN  p_start_date  DATE,
  IN  p_end_date    DATE,
  IN  p_user_id     INT,
  OUT p_trip_id     INT
)
BEGIN
  INSERT INTO Trip (trip_name, description, start_date, end_date)
  VALUES (p_trip_name, p_description, p_start_date, p_end_date);

  SET p_trip_id = LAST_INSERT_ID();

  INSERT INTO Joins (user_id, trip_id, role)
  VALUES (p_user_id, p_trip_id, 'owner');
END //

DELIMITER ;
