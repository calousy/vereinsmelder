# Mail and Password Reset Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task.

**Goal:** Password reset by mail and confirmations for registrations.
**Architecture:** Services publish events; a listener sends mail asynchronously after commit through `MailService`.
**Tech Stack:** spring-boot-starter-mail, existing stack.
**Spec:** `docs/superpowers/specs/2026-12-25-mail-und-passwort-design.md`

## Review Focus
- Mail server down: registration still succeeds. - Link used twice, expired, or replaced: refused.
- Unknown account or account without address: same answer, no mail. - Refused registration: no mail.
- Two accounts with the same address: no exception, no mail.

### Task 1: Confirmations
**Files:** `data/mail/{MailService,RegistrationMailListener,RegistrationMail}.java`, `MelderService`, test `RegistrationMailTest`
- [x] Failing tests: recipients, content, no mail after rollback, mail failure harmless
- [x] Implement, run tests

### Task 2: Password reset
**Files:** `10-password-reset.sql`, `PasswordReset(Repository).java`, `PasswordResetService.java`, `PasswordForgottenView`, `NewPasswordView`, test `PasswordResetServiceTest`
**Produces:** `void anfordern(String login)`, `boolean istGueltig(String token)`, `void einloesen(String token, String newPassword)`
- [x] Failing tests: single use, expiry, cooldown, unknown account, invalidation
- [x] Implement, run tests, then check in a browser against MariaDB and a local mail server
