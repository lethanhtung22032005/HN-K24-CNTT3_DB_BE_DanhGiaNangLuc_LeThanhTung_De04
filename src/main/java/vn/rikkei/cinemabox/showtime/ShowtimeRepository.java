package vn.rikkei.cinemabox.showtime;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ShowtimeRepository extends JpaRepository<Showtime, Long> {
    @Query("""
    select s from Showtime s
    JOIN fetch s.room
    WHERE s.movie.id = :movieId
    order by s.startTime asc
""")
    List<Showtime> findByMovieIdOrderByStartTimeAsc(Long movieId);
}
