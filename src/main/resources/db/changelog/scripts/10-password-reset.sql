CREATE TABLE password_reset (
  user_id char(36) NOT NULL,
   token_hash char(64) NOT NULL,
   created_at datetime NOT NULL,
   CONSTRAINT pk_password_reset PRIMARY KEY (user_id),
   CONSTRAINT uq_password_reset_token UNIQUE (token_hash),
   CONSTRAINT FK_PASSWORD_RESET_ON_USER FOREIGN KEY (user_id) REFERENCES application_user (id) ON DELETE CASCADE
);
