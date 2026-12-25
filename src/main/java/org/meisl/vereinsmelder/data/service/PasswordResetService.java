package org.meisl.vereinsmelder.data.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import org.meisl.vereinsmelder.data.entity.PasswordReset;
import org.meisl.vereinsmelder.data.entity.User;
import org.meisl.vereinsmelder.data.mail.MailService;
import org.meisl.vereinsmelder.data.mail.PasswordResetMail;
import org.meisl.vereinsmelder.data.service.exception.MeldungException;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Lets users who forgot their password choose a new one through a link sent by mail. */
@Service
public class PasswordResetService {

    static final Duration VALID = Duration.ofHours(1);
    static final Duration COOLDOWN = Duration.ofMinutes(5);

    private final UserRepository users;
    private final PasswordResetRepository resets;
    private final PasswordEncoder passwordEncoder;
    private final MailService mails;
    private final ApplicationEventPublisher events;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

    public PasswordResetService(UserRepository users, PasswordResetRepository resets, PasswordEncoder passwordEncoder,
                                MailService mails, ApplicationEventPublisher events, Clock clock) {
        this.users = users;
        this.resets = resets;
        this.passwordEncoder = passwordEncoder;
        this.mails = mails;
        this.events = events;
        this.clock = clock;
    }

    public boolean isConfigured() {
        return mails.isConfigured();
    }

    /** Does not tell whether the account exists; callers must not either. */
    @Transactional
    public void anfordern(String login) {
        Optional<User> found = isConfigured() && login != null && !login.isBlank()
                ? find(login.strip()) : Optional.empty();
        if (found.isEmpty() || found.get().getEmail() == null || found.get().getEmail().isBlank()) {
            return;
        }
        User user = found.get();
        LocalDateTime now = LocalDateTime.now(clock);
        PasswordReset reset = resets.findById(user.getId()).orElseGet(PasswordReset::new);
        if (reset.getCreatedAt() != null && reset.getCreatedAt().plus(COOLDOWN).isAfter(now)) {
            return;
        }
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        reset.setUserId(user.getId());
        reset.setTokenHash(hash(token));
        reset.setCreatedAt(now);
        resets.save(reset);
        events.publishEvent(new PasswordResetMail(user.getEmail(), user.getFullName(), token));
    }

    public boolean istGueltig(String token) {
        return offen(token).isPresent();
    }

    @Transactional
    public void einloesen(String token, String newPassword) {
        if (newPassword == null || newPassword.isEmpty()) {
            throw new MeldungException("Neues Passwort darf nicht leer sein.");
        }
        PasswordReset reset = offen(token).orElseThrow(PasswordResetService::ungueltig);
        if (resets.removeByUserId(reset.getUserId()) != 1) {
            throw ungueltig();
        }
        users.findById(reset.getUserId()).orElseThrow().setHashedPassword(passwordEncoder.encode(newPassword));
    }

    private static MeldungException ungueltig() {
        return new MeldungException("Dieser Link ist abgelaufen oder wurde schon benutzt.");
    }

    private Optional<PasswordReset> offen(String token) {
        return resets.findByTokenHash(hash(token))
                .filter(reset -> reset.getCreatedAt().plus(VALID).isAfter(LocalDateTime.now(clock)));
    }

    private Optional<User> find(String login) {
        Optional<User> byUsername = users.findByUsername(login);
        if (byUsername.isPresent()) {
            return byUsername;
        }
        List<User> byEmail = users.findAllByEmail(login);
        return byEmail.size() == 1 ? Optional.of(byEmail.getFirst()) : Optional.empty();
    }

    private static String hash(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
