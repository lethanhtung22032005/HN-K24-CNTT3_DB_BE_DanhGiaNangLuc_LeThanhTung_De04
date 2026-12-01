package vn.rikkei.cinemabox.common;

/** Tham số/đầu vào không hợp lệ nhưng không thuộc Bean Validation. -> 400 BAD_REQUEST. */
public class BadRequestException extends RuntimeException {

    public BadRequestException(String message) {
        super(message);
    }
}
