package ru.hackathon.common.http;

<<<<<<< HEAD
public class ConflictException extends RuntimeException {

    private final String code;

    public ConflictException(String message) {
        this("CONFLICT", message);
    }

=======
public final class ConflictException extends RuntimeException {
    private final String code;

>>>>>>> origin/master
    public ConflictException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String code() {
        return code;
    }
<<<<<<< HEAD
}
=======
}
>>>>>>> origin/master
