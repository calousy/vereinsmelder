CREATE TABLE registration_event (
  id char(36) NOT NULL DEFAULT UUID(),
   competition_id char(36) NOT NULL,
   club_id char(36) NOT NULL,
   team_id char(36) NOT NULL,
   team_name VARCHAR(255) NULL,
   type VARCHAR(20) NOT NULL,
   happened_at datetime(6) NULL,
   actor_name VARCHAR(255) NULL,
   by_admin boolean NOT NULL DEFAULT False,
   CONSTRAINT pk_registration_event PRIMARY KEY (id)
);

CREATE INDEX ix_registration_event_competition ON registration_event (competition_id, happened_at);

INSERT INTO registration_event (competition_id, club_id, team_id, team_name, type, happened_at)
SELECT competition_id, club_id, id, name, 'REGISTERED', registered FROM team
WHERE competition_id IS NOT NULL AND club_id IS NOT NULL;

INSERT INTO registration_event (competition_id, club_id, team_id, team_name, type, happened_at)
SELECT competition_id, club_id, id, name, 'WITHDRAWN', updated FROM team
WHERE competition_id IS NOT NULL AND club_id IS NOT NULL AND enabled = False;

CREATE TABLE player (
  id char(36) NOT NULL DEFAULT UUID(),
   club_id char(36) NOT NULL,
   firstname VARCHAR(255) NOT NULL,
   lastname VARCHAR(255) NOT NULL,
   pass_number VARCHAR(50) NOT NULL,
   active boolean NOT NULL DEFAULT True,
   from_pass_list boolean NOT NULL DEFAULT False,
   CONSTRAINT pk_player PRIMARY KEY (id),
   CONSTRAINT FK_PLAYER_ON_CLUB FOREIGN KEY (club_id) REFERENCES club (id)
);

CREATE TABLE team_player (
   team_id char(36) NOT NULL,
   player_id char(36) NOT NULL,
   CONSTRAINT pk_team_player PRIMARY KEY (team_id, player_id),
   CONSTRAINT FK_TEAM_PLAYER_ON_TEAM FOREIGN KEY (team_id) REFERENCES team (id),
   CONSTRAINT FK_TEAM_PLAYER_ON_PLAYER FOREIGN KEY (player_id) REFERENCES player (id)
);
