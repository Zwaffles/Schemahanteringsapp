package se.ltu.grupp10.schema.timeedit;

public class TimeEditException extends RuntimeException {

    public TimeEditException(String message) {
        super(message);
    }

    public TimeEditException(String message, Throwable cause) {
        super(message, cause);
    }
}