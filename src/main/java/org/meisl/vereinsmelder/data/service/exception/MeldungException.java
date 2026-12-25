package org.meisl.vereinsmelder.data.service.exception;

/** A rule forbids the action. The message is meant for the user. */
public class MeldungException extends RuntimeException {
    public MeldungException(String message) {
        super(message);
    }
}
