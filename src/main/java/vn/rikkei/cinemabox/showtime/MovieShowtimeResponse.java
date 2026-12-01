package vn.rikkei.cinemabox.showtime;

import java.time.LocalDateTime;

/**
 * DTO cho một suất chiếu của phim. startTime được Jackson ghi mặc định theo ISO
 * (yyyy-MM-ddTHH:mm:ss) nên không dùng @JsonFormat để tránh sai định dạng đề.
 */
public record MovieShowtimeResponse(
        Long id,
        String roomName,
        LocalDateTime startTime,
        Long price,
        Integer availableSeats) {

    public static MovieShowtimeResponse from(Showtime s) {
        return new MovieShowtimeResponse(
                s.getId(),
                s.getRoom().getName(),
                s.getStartTime(),
                s.getPrice(),
                s.getAvailableSeats());
    }
}
