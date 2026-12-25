package org.meisl.vereinsmelder.data.passlist;

public class PassListException extends RuntimeException {
    public PassListException(String message) {
        super(message);
    }

    public PassListException(String message, Throwable cause) {
        super(message, cause);
    }
}
