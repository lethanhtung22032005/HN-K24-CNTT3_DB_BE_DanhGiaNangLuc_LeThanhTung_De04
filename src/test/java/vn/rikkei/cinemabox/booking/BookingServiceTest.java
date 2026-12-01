package vn.rikkei.cinemabox.booking;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import vn.rikkei.cinemabox.common.NotEnoughSeatsException;
import vn.rikkei.cinemabox.customer.Customer;
import vn.rikkei.cinemabox.customer.CustomerRepository;
import vn.rikkei.cinemabox.payment.PaymentFailedException;
import vn.rikkei.cinemabox.showtime.Showtime;
import vn.rikkei.cinemabox.showtime.ShowtimeRepository;

/**
 * Test cho tầng Junior (đặt vé). Mỗi test chạy trên một context mới để dữ liệu mẫu
 * được nạp lại, tránh ảnh hưởng lẫn nhau.
 */
@SpringBootTest
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class BookingServiceTest {

    @Autowired
    private BookingService bookingService;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private ShowtimeRepository showtimeRepository;

    @Autowired
    private CustomerRepository customerRepository;

    @Test
    void datVeHopLe_truGhe_traVeDungTien_vaCoPaymentRef() {
        Showtime showtime = showtimeWithSeats(2);
        Customer customer = customerWithLevel("STANDARD");
        int seatsBefore = showtime.getAvailableSeats();
        long expectedAmount = showtime.getPrice() * 2;
        long confirmedBefore = bookingRepository.countByShowtimeIdAndStatus(showtime.getId(), "CONFIRMED");

        BookingResponse result = bookingService.create(
                new CreateBookingRequest(customer.getId(), showtime.getId(), 2));

        assertEquals("CONFIRMED", result.status());
        assertNotNull(result.paymentRef());
        assertFalse(result.paymentRef().isBlank());
        assertEquals(expectedAmount, result.totalAmount().longValue());
        assertEquals(seatsBefore - 2, currentSeats(showtime.getId()));
        assertEquals(confirmedBefore + 1,
                bookingRepository.countByShowtimeIdAndStatus(showtime.getId(), "CONFIRMED"));
    }

    @Test
    void khachGold_duocGiam5PhanTram() {
        Showtime showtime = showtimeWithSeats(2);
        Customer customer = customerWithLevel("GOLD");
        long expectedAmount = showtime.getPrice() * 2 * 95 / 100;

        BookingResponse result = bookingService.create(
                new CreateBookingRequest(customer.getId(), showtime.getId(), 2));

        assertEquals(expectedAmount, result.totalAmount().longValue());
    }

    @Test
    void thanhToanBiTuChoi_duLieuDuocHoanTac() {
        Showtime showtime = showtimeRepository.findAll().stream()
                .filter(s -> s.getAvailableSeats() >= 5 && s.getPrice() * 5 > 1_000_000L)
                .findFirst()
                .orElseThrow();
        Customer customer = customerWithLevel("STANDARD");
        int seatsBefore = showtime.getAvailableSeats();
        long bookingsBefore = bookingRepository.countByShowtimeIdAndStatus(showtime.getId(), "CONFIRMED");

        assertThrows(PaymentFailedException.class, () ->
                bookingService.create(new CreateBookingRequest(customer.getId(), showtime.getId(), 5)));

        assertEquals(seatsBefore, currentSeats(showtime.getId()), "Số ghế phải được hoàn tác");
        assertEquals(bookingsBefore,
                bookingRepository.countByShowtimeIdAndStatus(showtime.getId(), "CONFIRMED"),
                "Không được để lại vé CONFIRMED của lần đặt thất bại");
    }

    @Test
    void khongDuGhe_nemNotEnoughSeats_vaKhongDoiDuLieu() {
        Showtime showtime = showtimeRepository.findAll().stream()
                .filter(s -> s.getAvailableSeats() < 5)
                .findFirst()
                .orElseThrow();
        Customer customer = customerWithLevel("STANDARD");
        int seatsBefore = showtime.getAvailableSeats();
        int requestQuantity = seatsBefore + 1;
        if (requestQuantity > 5) {
            requestQuantity = 5;
        }

        int finalQuantity = requestQuantity;
        assertThrows(NotEnoughSeatsException.class, () ->
                bookingService.create(new CreateBookingRequest(customer.getId(), showtime.getId(), finalQuantity)));

        assertEquals(seatsBefore, currentSeats(showtime.getId()));
    }

    @Test
    void datDongThoi_motSuatChiChu_khongBanVuotSoGhe() throws Exception {
        Showtime showtime = showtimeRepository.findAll().stream()
                .filter(s -> s.getAvailableSeats() >= 5 && s.getAvailableSeats() <= 20)
                .filter(s -> s.getPrice() <= 1_000_000L)
                .findFirst()
                .orElseThrow();
        List<Customer> customers = customerRepository.findAll();
        int initialSeats = showtime.getAvailableSeats();
        long seedConfirmed = bookingRepository.countByShowtimeIdAndStatus(showtime.getId(), "CONFIRMED");
        int threads = initialSeats + 4;

        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<String>> futures = new ArrayList<>();
        try {
            for (int i = 0; i < threads; i++) {
                Long customerId = customers.get(i % customers.size()).getId();
                Long showtimeId = showtime.getId();
                futures.add(pool.submit((Callable<String>) () -> {
                    start.await();
                    try {
                        bookingService.create(new CreateBookingRequest(customerId, showtimeId, 1));
                        return "OK";
                    } catch (NotEnoughSeatsException e) {
                        return "SEATS";
                    }
                }));
            }
            start.countDown();

            List<String> outcomes = new ArrayList<>();
            for (Future<String> future : futures) {
                outcomes.add(future.get(60, TimeUnit.SECONDS));
            }

            long ok = outcomes.stream().filter("OK"::equals).count();
            long rejected = outcomes.stream().filter("SEATS"::equals).count();

            assertEquals(initialSeats, ok, "Số vé bán được phải bằng đúng số ghế còn trống ban đầu");
            assertEquals(4, rejected, "Chỉ các request dư ghế mới bị từ chối");
            assertEquals(0, currentSeats(showtime.getId()), "Không được để ghế âm hoặc dư");
            assertEquals(seedConfirmed + ok,
                    bookingRepository.countByShowtimeIdAndStatus(showtime.getId(), "CONFIRMED"));
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void huyVe_traLaiGhe_vaChuyenCancelled() {
        Showtime showtime = showtimeWithSeats(1);
        Customer customer = customerWithLevel("STANDARD");
        int seatsBefore = showtime.getAvailableSeats();
        BookingResponse created = bookingService.create(
                new CreateBookingRequest(customer.getId(), showtime.getId(), 1));
        assertEquals(seatsBefore - 1, currentSeats(showtime.getId()));

        BookingResponse cancelled = bookingService.cancel(created.id());

        assertEquals("CANCELLED", cancelled.status());
        assertEquals(seatsBefore, currentSeats(showtime.getId()));
    }

    private Showtime showtimeWithSeats(int quantity) {
        return showtimeRepository.findAll().stream()
                .filter(s -> s.getAvailableSeats() >= quantity && s.getPrice() * quantity <= 900_000L)
                .findFirst()
                .orElseThrow();
    }

    private Customer customerWithLevel(String level) {
        return customerRepository.findAll().stream()
                .filter(c -> level.equals(c.getMemberLevel()))
                .findFirst()
                .orElseThrow();
    }

    private int currentSeats(Long showtimeId) {
        return showtimeRepository.findById(showtimeId).orElseThrow().getAvailableSeats();
    }
}
