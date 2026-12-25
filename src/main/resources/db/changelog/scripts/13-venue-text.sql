-- House numbers like "12a" and zip codes with a leading zero are text.
ALTER TABLE venue MODIFY COLUMN street_number VARCHAR(10) NULL;
ALTER TABLE venue MODIFY COLUMN zip VARCHAR(10) NULL;
ALTER TABLE venue MODIFY COLUMN addition VARCHAR(255) NULL;
