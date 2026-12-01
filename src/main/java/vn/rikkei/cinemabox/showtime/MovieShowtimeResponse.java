package vn.rikkei.cinemabox.showtime;

import com.fasterxml.jackson.annotation.JsonFormat;
import vn.rikkei.cinemabox.movie.Movie;

import java.time.LocalDateTime;

public record MovieShowtimeResponse(
    Long id,
    String roomName,
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime startTime,
    Long price,
    Integer availableSeats
) {
    public static MovieShowtimeResponse from(Showtime s) {
        return new MovieShowtimeResponse(
            s.getId(),
            s.getRoom().getName(),
            s.getStartTime(),
            s.getPrice(),
            s.getAvailableSeats()
        );
    }
}