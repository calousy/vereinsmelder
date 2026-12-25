package org.meisl.vereinsmelder.data.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.meisl.vereinsmelder.data.DataTest;
import org.meisl.vereinsmelder.data.Role;
import org.meisl.vereinsmelder.data.entity.Club;
import org.meisl.vereinsmelder.data.entity.User;
import org.springframework.beans.factory.annotation.Autowired;

class UserServiceTest extends DataTest {

    @Autowired
    UserService userService;

    @Test
    void approvalNeedsClubAndRole() {
        Club club = club("SV Mehring");
        assertThat(user(club, Role.USER).isApprovedFor(club)).isFalse();
        assertThat(user(club, Role.MANAGER).isApprovedFor(club)).isTrue();
        assertThat(user(club, Role.SUPERMANAGER).isApprovedFor(club)).isTrue();
        assertThat(user(club("TSV Polling"), Role.MANAGER).isApprovedFor(club)).isFalse();
        assertThat(user(null, Role.MANAGER).isApprovedFor(null)).isFalse();
        assertThat(new User().isApprovedFor(club)).isFalse();
    }

    @Test
    void savingTheProfileKeepsTheRolesStoredMeanwhile() {
        User stale = user(club("SV Mehring"), Role.MANAGER);
        userService.toggleRole(users.findById(stale.getId()).orElseThrow(), Role.MANAGER);
        userService.updateProfile(stale.getId(), "Resi", "Huber", "resi@example.org");
        User stored = users.findById(stale.getId()).orElseThrow();
        assertThat(stored.getRoles()).isEmpty();
        assertThat(stored.getFirstname()).isEqualTo("Resi");
    }
}
