package exceptions;

public class NonExistentGameException extends RuntimeException {
    public NonExistentGameException(String message) {
        super(message);
    }
}

