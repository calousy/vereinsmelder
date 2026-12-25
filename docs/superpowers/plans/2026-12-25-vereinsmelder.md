# Vereinsmelder Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task.

**Goal:** Clubs register and withdraw teams themselves, with an audit trail, approval and line-up cards.

**Architecture:** Rules live in transactional services that take the acting `User` and throw
`MeldungException` (German message); views only display. The history is an append-only table with name snapshots.

**Tech Stack:** Java 21, Spring Boot 4.2, Vaadin Flow 25.3 (Lumo), Liquibase, MariaDB; tests on H2 in MariaDB mode.

**Spec:** `docs/superpowers/specs/2026-12-25-vereinsmelder-design.md`

## Global Constraints
- UI copy in German; time zone Europe/Berlin through an injected `Clock`.
- Existing Liquibase change sets stay untouched; `08-*` is added.
- Player names never leave the server for anyone but the club's approved users and admins.

## Review Focus
- Team 1 withdrawn, then a new one registered: no two active teams share a name (Task 1).
- Withdrawing the same team twice (stale tab): one history entry, friendly message (Task 1).
- Profile saved from a stale tab must not restore revoked roles (Task 2).
- A line-up containing another club's player is rejected (Task 3).
- Player removed after being put on a card: the card keeps them (Task 3).

### Task 1: Registration rules and history
**Files:** `08-history-players.sql`, `data/entity/RegistrationEvent.java`, `data/service/{MelderService,RegistrationEventRepository,TeamRepository}.java`, test `data/service/MelderServiceTest.java`
**Produces:** `Team melden(UUID competitionId, UUID clubId, User actor)`, `void abmelden(UUID teamId, User actor)`,
`List<RegistrationEvent> verlauf(UUID competitionId, User viewer)`, `boolean kannMelden(Competition, Club, User)`
- [x] Failing tests: deadline, exact team, name reuse, foreign club, unapproved user, history visibility
- [x] Implement, run `mvn test`, commit

### Task 2: Approval
**Files:** `User.java`, `UserService.java`, `RegistrationView`, `MyClub`, `EditUserDialog`, `UserSettingsView`, test `UserServiceTest.java`
**Produces:** `boolean User.isAdmin()`, `boolean User.isApprovedFor(Club)`, `User updateProfile(UUID, String first, String last, String email)`
- [x] Failing tests: new user not approved, approved by MANAGER/SUPERMANAGER, stale profile keeps roles
- [x] Implement, run tests, commit

### Task 3: Players and line-up cards
**Files:** `Player.java`, `PlayerRepository.java`, `PlayerService.java`, `LineupService.java`, tests for both services
**Produces:** `PlayerService.list(Club, User)`, `save(Player, User)`, `remove(UUID, User)`;
`LineupService.speichern(UUID teamId, Set<UUID> playerIds, User)`, `teams(UUID competitionId)`, `kannBearbeiten(Team, User)`
- [x] Failing tests: foreign player, removed player stays, after competition day, duplicate pass number
- [x] Implement, run tests, commit

### Task 4: Pass list import
**Files:** `data/passlist/{PassListSource,PassListEntry,DatabricksPassListSource,PassListImportService}.java`, `Club.passListName`, tests `PassListImportServiceTest.java`, `DatabricksPassListSourceTest.java`
**Produces:** `ImportResult PassListImportService.importieren(User admin)`; `List<PassListEntry> PassListSource.load()`; `boolean isConfigured()`
- [x] Failing tests: name matching and alias, unknown club reported, missing player hidden, manual player adopted, empty list changes nothing, incomplete or failed response throws
- [x] Implement, run tests, commit

### Task 5: Screens
**Files:** `CompetitionView`, `LineupDialog`, `PlayersView` (tab in `MyClub`), `StartkartenView` (print, admin), `MainLayout`
- [x] Build, then drive the app in a browser as visitor, club and admin against MariaDB; commit
