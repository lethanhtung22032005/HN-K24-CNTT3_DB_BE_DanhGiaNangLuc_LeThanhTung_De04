-- F3. Phòng có nhiều suất chiếu (xem đề). Viết MỘT câu SELECT bên dưới, kết thúc bằng dấu ;
select
    r.name as room_name,
    count(ms.id) as so_suat,
    sum(ms.available_seats) as tong_ghe_trong
from movie_showtimes ms
join rooms r on ms.room_id = r.id
group by r.name
having count(ms.id) >= 3
order by so_suat desc, room_name asc;