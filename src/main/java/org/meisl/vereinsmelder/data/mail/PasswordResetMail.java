package org.meisl.vereinsmelder.data.mail;

/** Somebody asked for a new password. */
public record PasswordResetMail(String address, String name, String token) {

    /** The token must not end up in a log. */
    @Override
    public String toString() {
        return "PasswordResetMail";
    }
}
