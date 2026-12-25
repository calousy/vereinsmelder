package org.meisl.vereinsmelder.data.service;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.meisl.vereinsmelder.data.Role;
import org.meisl.vereinsmelder.data.entity.Club;
import org.meisl.vereinsmelder.data.entity.User;
import org.meisl.vereinsmelder.data.service.exception.EmailExistsException;
import org.meisl.vereinsmelder.data.service.exception.MeldungException;
import org.meisl.vereinsmelder.data.service.exception.UsernameExistsException;
import org.meisl.vereinsmelder.data.service.exception.WrongPasswordException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private final UserRepository repository;
    private final PasswordResetRepository passwordResets;

    public PasswordEncoder passwordEncoder;

    @Autowired
    public UserService(UserRepository repository, PasswordEncoder passwordEncoder,
                       PasswordResetRepository passwordResets) {
        this.passwordResets = passwordResets;
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
    }

    public Optional<User> get(UUID id) {
        return repository.findById(id);
    }

    public User update(User entity) {
        return repository.save(entity);
    }

    /** Changes only what users may change themselves; roles and club stay as stored. */
    @Transactional
    public User updateProfile(UUID id, String firstname, String lastname, String email) {
        User stored = repository.findById(id).orElseThrow();
        stored.setFirstname(firstname);
        stored.setLastname(lastname);
        String newEmail = email == null ? "" : email.strip();
        if (!newEmail.equalsIgnoreCase(stored.getEmail() == null ? "" : stored.getEmail())) {
            if (!newEmail.isEmpty() && repository.findAllByEmail(newEmail).stream().anyMatch(u -> !u.equals(stored))) {
                throw new MeldungException("Diese E-Mail-Adresse wird schon von einem anderen Konto benutzt.");
            }
            passwordResets.removeByUserId(id);
        }
        stored.setEmail(newEmail.isEmpty() ? null : newEmail);
        return stored;
    }

    public User register(User entity, String password)
            throws EmailExistsException, UsernameExistsException {
        entity.setHashedPassword(passwordEncoder.encode(password));
        Optional<User> byUsername = repository.findByUsername(entity.getUsername());
        if (byUsername.isPresent()) {
            throw new UsernameExistsException(entity.getUsername());
        }
        Optional<User> byEmail = repository.findByEmail(entity.getEmail());
        if (byEmail.isPresent()) {
            throw new EmailExistsException(entity.getEmail());
        }
        return update(entity);
    }

    /** Changes only the password hash; roles and everything else stay as stored. */
    @Transactional
    public User changePassword(UUID id, String oldPassword, String newPassword) throws WrongPasswordException {
        if (newPassword.isEmpty()) {
            throw new IllegalArgumentException("Neues Passwort darf nicht leer sein");
        }
        User stored = repository.findById(id).orElseThrow();
        if (!passwordEncoder.matches(oldPassword, stored.getHashedPassword())) {
            throw new WrongPasswordException();
        }
        stored.setHashedPassword(passwordEncoder.encode(newPassword));
        passwordResets.removeByUserId(id);
        return stored;
    }

    public void delete(UUID id) {
        repository.deleteById(id);
    }

    public Page<User> list(Pageable pageable) {
        return repository.findAll(pageable);
    }

    public int count() {
        return (int) repository.count();
    }

    public Page<User> findByClub(Club club, Pageable pageable) {
        return repository.findByManagerOf(club, pageable);
    }

    public User toggleRole(User entity, Role role) {
        Set<Role> roles = entity.getRoles();
        boolean hasRole = roles.contains(role);
        if (hasRole) {
            roles.remove(role);
        } else {
            roles.add(role);
        }
        return update(entity);
    }

}
