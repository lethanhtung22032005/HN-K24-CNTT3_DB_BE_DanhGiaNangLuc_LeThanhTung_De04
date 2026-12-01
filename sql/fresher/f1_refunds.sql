-- F1. Lệnh CREATE TABLE refunds (xem đề). Chỉ tạo bảng refunds, không sửa bảng có sẵn.
create table refunds (
    id BIGINT primary key auto_increment,
    booking_id BIGINT not null unique,
    amount BIGINT not null check (amount > 0),
    reason VARCHAR(200) not null,
    status VARCHAR(20) not null default 'PENDING' check (status in ('PENDING', 'APPROVED', 'REJECTED')),
    created_at TIMESTAMP not null default current_timestamp
);