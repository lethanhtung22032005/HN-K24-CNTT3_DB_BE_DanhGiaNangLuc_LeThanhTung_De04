-- F1. Lệnh CREATE TABLE refunds (xem đề). Chỉ tạo bảng refunds, không sửa bảng có sẵn.
create table refunds (
    id         BIGINT auto_increment primary key,
    booking_id BIGINT       not null,
    amount     BIGINT       not null check (amount > 0),
    reason     VARCHAR(200) not null,
    status     VARCHAR(20)  not null default 'PENDING',
    created_at TIMESTAMP    not null default current_timestamp,
    constraint fk_refunds_booking foreign key (booking_id) references bookings (id),
    constraint uq_refunds_booking unique (booking_id),
    constraint ck_refunds_status check (status in ('PENDING', 'APPROVED', 'REJECTED'))
);
