package org.meisl.vereinsmelder.data.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.meisl.vereinsmelder.data.Role;
import org.meisl.vereinsmelder.data.entity.User;
import org.meisl.vereinsmelder.data.service.exception.WrongPasswordException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class UserServicePasswordTest {

    @Autowired
    UserService userService;
    @Autowired
    UserRepository users;
    @Autowired
    PasswordEncoder passwordEncoder;

    private User user;

    @BeforeEach
    void createUser() {
        User entity = new User();
        entity.setUsername(UUID.randomUUID().toString());
        entity.setHashedPassword(passwordEncoder.encode("alt"));
        entity.setRoles(new HashSet<>(Set.of(Role.USER, Role.MANAGER)));
        user = users.save(entity);
    }

    @Test
    void wrongOldPasswordIsRefused() {
        assertThatThrownBy(() -> userService.changePassword(user.getId(), "falsch", "neu"))
                .isInstanceOf(WrongPasswordException.class);
        assertThat(stored().getHashedPassword()).isEqualTo(user.getHashedPassword());
    }

    @Test
    void newPasswordInPlaceOfTheOldOneIsRefused() {
        assertThatThrownBy(() -> userService.changePassword(user.getId(), "neu", "neu"))
                .isInstanceOf(WrongPasswordException.class);
    }

    @Test
    void emptyNewPasswordIsRefused() {
        assertThatThrownBy(() -> userService.changePassword(user.getId(), "alt", ""))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(stored().getHashedPassword()).isEqualTo(user.getHashedPassword());
    }

    @Test
    void rightOldPasswordChangesTheHash() throws Exception {
        userService.changePassword(user.getId(), "alt", "neu");
        assertThat(passwordEncoder.matches("neu", stored().getHashedPassword())).isTrue();
        assertThat(passwordEncoder.matches("alt", stored().getHashedPassword())).isFalse();
    }

    @Test
    void rolesRevokedMeanwhileStayRevoked() throws Exception {
        userService.toggleRole(stored(), Role.MANAGER);
        userService.changePassword(user.getId(), "alt", "neu");
        assertThat(passwordEncoder.matches("neu", stored().getHashedPassword())).isTrue();
        assertThat(stored().getRoles()).containsExactly(Role.USER);
    }

    private User stored() {
        return users.findById(user.getId()).orElseThrow();
    }
}
