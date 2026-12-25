-- Reporting now needs the MANAGER role: everybody who could report before keeps that right.
INSERT INTO user_roles (user_id, roles)
SELECT u.id, 'MANAGER' FROM application_user u
WHERE u.manager_of_id IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM user_roles r WHERE r.user_id = u.id AND r.roles IN ('MANAGER', 'SUPERMANAGER'));

-- Script 03 created this club twice: move everything to one of them.
UPDATE team SET club_id = (SELECT MIN(id) FROM club WHERE name = 'TSV Obertaufkirchen')
WHERE club_id IN (SELECT id FROM club WHERE name = 'TSV Obertaufkirchen');
UPDATE registration_event SET club_id = (SELECT MIN(id) FROM club WHERE name = 'TSV Obertaufkirchen')
WHERE club_id IN (SELECT id FROM club WHERE name = 'TSV Obertaufkirchen');
UPDATE application_user SET manager_of_id = (SELECT MIN(id) FROM club WHERE name = 'TSV Obertaufkirchen')
WHERE manager_of_id IN (SELECT id FROM club WHERE name = 'TSV Obertaufkirchen');
DELETE FROM club WHERE name = 'TSV Obertaufkirchen'
  AND id <> (SELECT keep_id FROM (SELECT MIN(id) AS keep_id FROM club WHERE name = 'TSV Obertaufkirchen') k);

ALTER TABLE club ADD pass_list_name VARCHAR(255) NULL;
UPDATE club SET pass_list_name = 'DJK-SV Niedertaufkirchen' WHERE name = 'DJK Niedertaufkirchen';
UPDATE club SET pass_list_name = 'ESV Hacklthal' WHERE name = 'ESV Hackltal';
UPDATE club SET pass_list_name = 'RfV Walkersaich' WHERE name = 'VfR Walkersaich';
