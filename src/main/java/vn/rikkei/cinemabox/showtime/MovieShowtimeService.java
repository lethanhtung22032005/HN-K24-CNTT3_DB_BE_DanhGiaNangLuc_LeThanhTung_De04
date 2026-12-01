package vn.rikkei.cinemabox.showtime;

import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.rikkei.cinemabox.common.ResourceNotFoundException;
import vn.rikkei.cinemabox.movie.MovieRepository;

@Service
@Transactional(readOnly = true)
public class MovieShowtimeService {

    private final ShowtimeRepository showtimeRepository;
    private final MovieRepository movieRepository;

    public MovieShowtimeService(ShowtimeRepository showtimeRepository, MovieRepository movieRepository) {
        this.showtimeRepository = showtimeRepository;
        this.movieRepository = movieRepository;
    }

    /** Trả danh sách suất chiếu của phim; phim không tồn tại -> 404. */
    public List<MovieShowtimeResponse> listByMovie(Long movieId) {
        if (!movieRepository.existsById(movieId)) {
            throw new ResourceNotFoundException("Không tìm thấy phim id=" + movieId);
        }
        return showtimeRepository.findByMovieIdOrderByStartTimeAsc(movieId)
                .stream()
                .map(MovieShowtimeResponse::from)
                .toList();
    }
}
