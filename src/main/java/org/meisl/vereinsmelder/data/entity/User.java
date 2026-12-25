package org.meisl.vereinsmelder.data.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;

import java.util.Set;
import jakarta.persistence.*;

import lombok.Getter;
import lombok.Setter;
import org.meisl.vereinsmelder.data.Role;

@Entity
@Table(name = "application_user")
@Getter
@Setter
public class User extends AbstractEntity {

    private String username;
    private String firstname;
    private String lastname;
    private String email;
    @JsonIgnore
    private String hashedPassword;
    @CollectionTable(name = "user_roles", joinColumns = @JoinColumn(name = "user_id"))
    @ElementCollection(fetch = FetchType.EAGER)
    @Enumerated(value = EnumType.STRING)
    private Set<Role> roles;
    @Lob
    @Column(length = 1000000)
    private byte[] profilePicture;

    @ManyToOne
    private Club managerOf;

    public String getName() {
        return lastname + ", " + firstname;
    }

    /** "Hans Huber", or the username if no name was entered. */
    public String getFullName() {
        String name = ((firstname == null ? "" : firstname) + " " + (lastname == null ? "" : lastname)).strip();
        return name.isEmpty() ? username : name;
    }

    public boolean isAdmin() {
        return roles != null && roles.contains(Role.ADMIN);
    }

    /** Whether this user may act for the club: it is their club and somebody approved them. */
    public boolean isApprovedFor(Club club) {
        return club != null && club.equals(managerOf) && roles != null
                && (roles.contains(Role.MANAGER) || roles.contains(Role.SUPERMANAGER));
    }

}
