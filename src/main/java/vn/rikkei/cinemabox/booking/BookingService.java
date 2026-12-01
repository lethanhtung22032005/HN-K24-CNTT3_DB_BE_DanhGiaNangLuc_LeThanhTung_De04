package vn.rikkei.cinemabox.booking;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.rikkei.cinemabox.common.InvalidStateException;
import vn.rikkei.cinemabox.common.NotEnoughSeatsException;
import vn.rikkei.cinemabox.common.ResourceNotFoundException;
import vn.rikkei.cinemabox.customer.Customer;
import vn.rikkei.cinemabox.customer.CustomerRepository;
import vn.rikkei.cinemabox.payment.PaymentGateway;
import vn.rikkei.cinemabox.showtime.Showtime;
import vn.rikkei.cinemabox.showtime.ShowtimeRepository;

@Service
public class BookingService {

    private final CustomerRepository customerRepository;
    private final ShowtimeRepository showtimeRepository;
    private final BookingRepository bookingRepository;
    private final PaymentGateway paymentGateway;

    public BookingService(CustomerRepository customerRepository,
                          ShowtimeRepository showtimeRepository,
                          BookingRepository bookingRepository,
                          PaymentGateway paymentGateway) {
        this.customerRepository = customerRepository;
        this.showtimeRepository = showtimeRepository;
        this.bookingRepository = bookingRepository;
        this.paymentGateway = paymentGateway;
    }

    /**
     * Đặt vé an toàn khi nhiều người đặt cùng lúc:
     * - Khoá bi quan (PESSIMISTIC_WRITE) dòng suất chiếu để các giao dịch tuần tự hoá,
     *   nên không thể bán vượt số ghế còn trống.
     * - Trừ ghế và gọi thanh toán trong cùng một transaction; cổng từ chối -> ném
     *   PaymentFailedException (RuntimeException) -> Spring rollback, ghế trở lại ban đầu.
     */
    @Transactional
    public BookingResponse create(CreateBookingRequest req) {
        Customer customer = customerRepository.findById(req.customerId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy khách hàng id=" + req.customerId()));

        Showtime showtime = showtimeRepository.findByIdForUpdate(req.showtimeId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy suất chiếu id=" + req.showtimeId()));

        int quantity = req.quantity();
        if (showtime.getAvailableSeats() < quantity) {
            throw new NotEnoughSeatsException(
                    "Suất chiếu id=" + req.showtimeId() + " không đủ ghế (còn "
                            + showtime.getAvailableSeats() + ", cần " + quantity + ")");
        }

        long totalAmount = showtime.getPrice() * quantity;
        if ("GOLD".equals(customer.getMemberLevel())) {
            totalAmount = totalAmount * 95 / 100;
        }

        showtime.setAvailableSeats(showtime.getAvailableSeats() - quantity);
        showtimeRepository.save(showtime);

        String paymentRef = paymentGateway.charge(customer.getId(), totalAmount);

        Booking booking = new Booking();
        booking.setCustomer(customer);
        booking.setShowtime(showtime);
        booking.setQuantity(quantity);
        booking.setTotalAmount(totalAmount);
        booking.setStatus("CONFIRMED");
        booking.setPaymentRef(paymentRef);
        Booking saved = bookingRepository.save(booking);
        return BookingResponse.from(saved);
    }

    @Transactional
    public BookingResponse cancel(Long id) {
        Booking booking = bookingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy vé id=" + id));
        if (!"CONFIRMED".equals(booking.getStatus())) {
            throw new InvalidStateException("Vé id=" + id + " không ở trạng thái CONFIRMED");
        }
        Showtime showtime = showtimeRepository.findByIdForUpdate(booking.getShowtime().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy suất chiếu của vé id=" + id));
        showtime.setAvailableSeats(showtime.getAvailableSeats() + booking.getQuantity());
        showtimeRepository.save(showtime);
        booking.setStatus("CANCELLED");
        bookingRepository.save(booking);
        return BookingResponse.from(booking);
    }
}
