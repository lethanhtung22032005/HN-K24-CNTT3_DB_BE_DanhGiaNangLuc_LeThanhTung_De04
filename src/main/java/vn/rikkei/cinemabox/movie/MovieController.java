package vn.rikkei.cinemabox.movie;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.rikkei.cinemabox.showtime.MovieShowtimeResponse;
import vn.rikkei.cinemabox.showtime.MovieShowtimeService;

/** API mẫu. Làm các endpoint khác theo đúng cách tổ chức này: controller -> service -> repository, trả DTO. */
@RestController
@RequestMapping("/api/movies")
public class MovieController {

    private final MovieService movieService;
    private final MovieShowtimeService movieShowtimeService;

    public MovieController(MovieService movieService, MovieShowtimeService movieShowtimeService) {
        this.movieService = movieService;
        this.movieShowtimeService = movieShowtimeService;
    }

    /** GET /api/movies/1 */
    @GetMapping("/{id}")
    public MovieResponse getById(@PathVariable Long id) {
        return movieService.getById(id);
    }

    /** GET /api/movies  hoặc  GET /api/movies?genre=ACTION */
    @GetMapping
    public List<MovieResponse> list(@RequestParam(required = false) String genre) {
        return movieService.list(genre);
    }

    /** GET /api/movies/1/showtimes */
    @GetMapping("/{id}/showtimes")
    public List<MovieShowtimeResponse> showtimes(@PathVariable Long id) {
        return movieShowtimeService.listByMovie(id);
    }

}

