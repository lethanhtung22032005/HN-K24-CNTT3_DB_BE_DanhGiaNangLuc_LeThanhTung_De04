-- F2. Doanh thu theo ngày chiếu (xem đề). Viết MỘT câu SELECT bên dưới, kết thúc bằng dấu ;
select
    DATE(ms.start_time) as ngay,
    COUNT(b.id) as so_luot_dat,
    SUM(b.total_amount) as doanh_thu
from bookings b
join movie_showtimes ms on b.movie_showtime_id = ms.id
where b.status = 'CONFIRMED'
group by DATE(ms.start_time)
order by ngay;
