# Bài làm CinemaBox – Database + Backend

Họ tên: ....................................
Mã sinh viên: ....................................
Lớp: ....................................

## Pha 1 (không dùng AI)

Tự đánh dấu phần đã xong trước mốc 1 (chỉ để GV tham khảo, không thay cho kết quả chấm):

- [ ] I1  - [ ] I2  - [ ] I3  - [ ] Endpoint GET /api/movies/{id}/showtimes
- [ ] F1  - [ ] F2  - [ ] F3  - [ ] API khách hàng (tạo, xem, danh sách, validate, lỗi)

Ghi chú (nếu có): Sinh viên tự đánh dấu theo đúng mốc đã commit/push thực tế. Toàn bộ
mã nguồn tương ứng đã có trong repository; phần nào làm ở Pha 2 được ghi rõ trong
nhật ký AI bên dưới.

## Pha 2 (được dùng AI)

### Cách bạn chống bán vượt số ghế khi nhiều người đặt cùng lúc

Tôi dùng **khoá bi quan** (pessimistic write lock) trên dòng `showtimes` tương ứng:
`ShowtimeRepository.findByIdForUpdate()` gắn `@Lock(PESSIMISTIC_WRITE)` nên câu lệnh
sinh ra `SELECT ... FOR UPDATE`. Mỗi giao dịch đặt vé giữ khoá dòng suất chiếu từ lúc
kiểm tra `available_seats` đến khi trừ ghế và ghi vé, vì vậy các request vào cùng một
suất chiếu được tuần tự hoá: request sau luôn đọc được số ghế đã cập nhật của request
trước, không thể cùng lúc thấy "còn đủ" rồi bán vượt. Tôi chọn khoá bi quan thay vì
`UPDATE ... WHERE available_seats >= ?` vì cách này giữ nguyên logic đọc–kiểm tra–trừ
trong một transaction dễ đọc và hoàn tác gọn khi thanh toán lỗi. Tôi thêm ràng buộc
`CHECK (available_seats >= 0)` trong `schema.sql` làm lưới an toàn ở tầng CSDL. Đã
kiểm chứng bằng test đồng thời: 12 luồng cùng đặt 1 ghế vào suất còn 8 ghế, kết quả
đúng 8 thành công, 4 bị `409 NOT_ENOUGH_SEATS`, ghế còn lại = 0 và không âm.

### Cách bạn hoàn tác khi thanh toán lỗi

Toàn bộ việc đặt vé nằm trong một phương thức `@Transactional`: kiểm tra ghế → trừ
`available_seats` → gọi `PaymentGateway.charge(...)` → lưu `Booking` CONFIRMED. Tôi
cố ý **trừ ghế trước khi gọi thanh toán** để chứng minh cơ chế rollback thật. Khi cổng
từ chối, `FakePaymentGateway` ném `PaymentFailedException` (một `RuntimeException`),
Spring đánh dấu transaction rollback nên thay đổi `available_seats` bị huỷ và không có
dòng `bookings` CONFIRMED nào được ghi. `GlobalExceptionHandler` bắt
`PaymentFailedException` và trả `402 PAYMENT_FAILED`. Đã kiểm chứng bằng test
`thanhToanBiTuChoi_duLieuDuocHoanTac` (đặt 5 vé ở suất giá 250.000đ → 1.250.000đ vượt
hạn mức 1.000.000đ): sau lỗi, số ghế đúng bằng ban đầu và số vé CONFIRMED không đổi.

### Test bạn đã viết (tên lớp, tên test, mỗi test kiểm tra điều gì)

Lớp `src/test/java/vn/rikkei/cinemabox/booking/BookingServiceTest.java`:

| Test | Kiểm tra |
|---|---|
| `datVeHopLe_truGhe_traVeDungTien_vaCoPaymentRef` | Đặt 2 vé hợp lệ: trả CONFIRMED, có `paymentRef`, `totalAmount = giá × số vé`, trừ đúng số ghế và tăng đúng 1 vé CONFIRMED. |
| `khachGold_duocGiam5PhanTram` | Khách GOLD được giảm 5%, `totalAmount = giá × số vé × 95 / 100` (làm tròn xuống). |
| `thanhToanBiTuChoi_duLieuDuocHoanTac` | Cổng từ chối (số tiền > 1.000.000đ) ném `PaymentFailedException`; số ghế và số vé CONFIRMED được hoàn tác như trước khi đặt. |
| `khongDuGhe_nemNotEnoughSeats_vaKhongDoiDuLieu` | Suất không đủ ghế ném `NotEnoughSeatsException`, không thay đổi `available_seats`. |
| `datDongThoi_motSuatChieu_khongBanVuotSoGhe` | Nhiều luồng cùng đặt một suất: bán đúng bằng số ghế ban đầu, phần dư bị từ chối, ghế cuối = 0, tổng vé CONFIRMED khớp. |
| `huyVe_traLaiGhe_vaChuyenCancelled` | Huỷ vé CONFIRMED: trả lại đúng số ghế và chuyển trạng thái sang CANCELLED. |

### Nhật ký dùng AI

| # | Bạn hỏi AI điều gì | AI gợi ý gì | Bạn giữ / sửa / bỏ, vì sao |
|---|---|---|---|
| 1 | **Prompt chuyển pha:** "Đã xong 4.1–4.2 ở Pha 1, giờ sang Pha 2 mức AI-2; rà soát mã và hướng dẫn làm 4.3 đặt vé an toàn khi nhiều người đặt cùng lúc." | AI nêu 2 hướng: (a) khoá bi quan `SELECT ... FOR UPDATE` trên dòng `showtimes`; (b) `UPDATE showtimes SET available_seats = available_seats - ? WHERE id = ? AND available_seats >= ?` rồi kiểm tra số dòng. | **Giữ (a)**, **bỏ (b)**: (a) giữ được logic đọc–kiểm tra–trừ trong một transaction, dễ đọc và dễ rollback khi thanh toán lỗi; (b) phải xử lý thêm số dòng cập nhật và khó chứng minh hoàn tác. Kiểm chứng: chạy test đồng thời 12 luồng trên suất 8 ghế → đúng 8 vé, không vượt, ghế không âm. |
| 2 | "Làm sao để thanh toán lỗi thì dữ liệu được hoàn tác và có test chứng minh?" | AI gợi ý đặt việc trừ ghế và `charge()` trong cùng `@Transactional`; vì `PaymentFailedException` là `RuntimeException` nên Spring rollback; nên trừ ghế **trước** khi charge để test chứng minh rollback thật. | **Giữ**, **sửa** cách viết test: chọn suất giá 250.000đ × 5 vé = 1.250.000đ để chắc chắn vượt hạn mức 1.000.000đ. Kiểm chứng: test xanh, ghế và số vé CONFIRMED trở về như cũ. |
| 3 | "Endpoint trả `startTime` phải dạng `yyyy-MM-ddTHH:mm:ss`, AI viết DTO giúp." | AI đầu tiên thêm `@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")` (dùng dấu cách). | **Sửa/bỏ** annotation đó vì đề yêu cầu có chữ `T`; dùng mặc định Jackson cho `LocalDateTime` (ISO) đúng `2026-12-04T19:00:00`. Kiểm chứng bằng gọi `GET /api/movies/{id}/showtimes`. |
| 4 | "Các file SQL đang lỗi tên bảng/cột, sửa giúp." | AI chỉ ra: bảng là `showtimes` với cột `start_time` (không phải `showtime`); `bookings` không có `full_name` nên phải JOIN `customers`; không có bảng `tickets`/`movie_showtimes`; F2 dùng `b.showtime_id`. | **Giữ** toàn bộ chỉnh sửa vì khớp `schema.sql`. Kiểm chứng: chạy ứng dụng, dữ liệu nạp thành công và đối chiếu kết quả trên H2. |
| 5 | "Validate `phone` và `memberLevel` sao cho sai thì trả `400 VALIDATION_FAILED` kèm `details` đúng tên trường?" | AI gợi ý dùng Bean Validation: `phone` regex `^((03\|05\|07\|08\|09)[0-9]{8})?$`, `memberLevel` regex `^(STANDARD\|GOLD)?$` (cho phép null/rỗng), rồi chuẩn hoá rỗng → `STANDARD`/`null` trong service; lỗi rơi vào `MethodArgumentNotValidException`. | **Giữ**, **sửa** nhỏ: cho phép chuỗi rỗng để "không gửi" và "gửi rỗng" đều thành mặc định, còn sai định dạng vẫn bị chặn. Kiểm chứng bằng request sai số điện thoại và `memberLevel` lạ → 400 kèm `details.field`. |
| 6 | "Đầu vào sai (JSON hỏng, `page=abc`, `size` ngoài 1–25) bị 500, sửa thế nào?" | AI bổ sung handler cho `HttpMessageNotReadableException`, `MethodArgumentTypeMismatchException`, `MissingServletRequestParameterException`, `DataIntegrityViolationException`; thêm `PaymentFailedException` → 402, `NotEnoughSeatsException`/`InvalidStateException` → 409. | **Giữ**. Kiểm chứng: gửi JSON hỏng và `page=abc` đều nhận 400 đúng cấu trúc `ApiError`, không còn 500. |
| 7 | "Chặn `available_seats` âm ở tầng CSDL thế nào?" | AI đề xuất thêm `CONSTRAINT ck_showtimes_seats CHECK (available_seats >= 0)` vào `showtimes` trong `schema.sql` (được phép thêm ràng buộc). | **Giữ** làm lưới an toàn cuối cùng, không thay thế khoá bi quan. Kiểm chứng: ứng dụng khởi động lại bình thường với `schema.sql` mới. |
