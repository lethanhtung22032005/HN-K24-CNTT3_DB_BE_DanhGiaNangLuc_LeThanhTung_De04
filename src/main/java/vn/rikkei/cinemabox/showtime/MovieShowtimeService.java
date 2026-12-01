package vn.rikkei.cinemabox.showtime;

import java.util.List;

public class MovieShowtimeService {
    private final ShowtimeRepository ShowtimeRepository;

    public MovieShowtimeService(ShowtimeRepository movieShowtimeRepository) {
        this.ShowtimeRepository = movieShowtimeRepository;
    }

    public MovieShowtimeResponse getById(Long id) {
        Showtime s = ShowtimeRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy xuất chiếu: " + id));
        return MovieShowtimeResponse.from(s);
    }
}
