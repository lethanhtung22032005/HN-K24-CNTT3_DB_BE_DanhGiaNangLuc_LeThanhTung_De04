-- I3. Vé đã xác nhận của các suất ngày 05/12/2026 (xem đề). Viết MỘT câu SELECT bên dưới, kết thúc bằng dấu ;
select b.id as booking_id, b.full_name, m.title, s.showtime as start_time, t.quantity
from bookings b
join tickets t on b.id = t.booking_id
join showtimes s on t.showtime_id = s.id
join movies m on s.movie_id = m.id
where t.status = 'confirmed' and s.showtime >= '2026-12-05 00:00:00' and s.showtime < '2026-12-06 00:00:00'
order by s.showtime asc, b.id asc;