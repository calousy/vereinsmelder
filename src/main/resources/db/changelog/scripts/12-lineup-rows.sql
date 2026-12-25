CREATE TABLE lineup (
  team_id char(36) NOT NULL,
   row_nr int NOT NULL,
   player_id char(36) NOT NULL,
   CONSTRAINT pk_lineup PRIMARY KEY (team_id, row_nr),
   CONSTRAINT FK_LINEUP_ON_TEAM FOREIGN KEY (team_id) REFERENCES team (id),
   CONSTRAINT FK_LINEUP_ON_PLAYER FOREIGN KEY (player_id) REFERENCES player (id)
);

-- Nobody was named captain so far: fill rows 3 to 6 first, a fifth player goes to row 2.
INSERT INTO lineup (team_id, row_nr, player_id)
SELECT n.team_id, CASE WHEN n.nr <= 4 THEN n.nr + 2 ELSE 7 - n.nr END, n.player_id
FROM (SELECT tp.team_id, tp.player_id,
             ROW_NUMBER() OVER (PARTITION BY tp.team_id ORDER BY p.lastname, p.firstname, p.id) AS nr
      FROM team_player tp JOIN player p ON p.id = tp.player_id) n;

DROP TABLE team_player;
