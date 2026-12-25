package org.meisl.vereinsmelder.data.service.exception;

public class WrongPasswordException extends Exception {
    public WrongPasswordException() {
        super("Altes Passwort falsch");
    }
}
