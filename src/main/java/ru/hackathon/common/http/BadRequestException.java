package ru.hackathon.common.http;

<<<<<<< HEAD
public class BadRequestException extends RuntimeException {

    private final String code;

    public BadRequestException(String message) {
        this("BAD_REQUEST", message);
    }

=======
public final class BadRequestException extends RuntimeException {
    private final String code;

>>>>>>> origin/master
    public BadRequestException(String code, String message) {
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
