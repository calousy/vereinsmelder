CREATE TABLE player_account (
  user_id char(36) NOT NULL,
   pass_number varchar(50) NOT NULL,
   player_id char(36) NULL,
   CONSTRAINT pk_player_account PRIMARY KEY (user_id),
   CONSTRAINT uq_player_account_player UNIQUE (player_id),
   CONSTRAINT FK_PLAYER_ACCOUNT_ON_USER FOREIGN KEY (user_id) REFERENCES application_user (id) ON DELETE CASCADE,
   CONSTRAINT FK_PLAYER_ACCOUNT_ON_PLAYER FOREIGN KEY (player_id) REFERENCES player (id)
);

CREATE TABLE lineup_application (
  id char(36) NOT NULL,
   competition_id char(36) NOT NULL,
   player_id char(36) NOT NULL,
   created_at datetime NOT NULL,
   CONSTRAINT pk_lineup_application PRIMARY KEY (id),
   CONSTRAINT uq_lineup_application UNIQUE (competition_id, player_id),
   CONSTRAINT FK_LINEUP_APPLICATION_ON_COMPETITION FOREIGN KEY (competition_id) REFERENCES competition (id) ON DELETE CASCADE,
   CONSTRAINT FK_LINEUP_APPLICATION_ON_PLAYER FOREIGN KEY (player_id) REFERENCES player (id)
);
