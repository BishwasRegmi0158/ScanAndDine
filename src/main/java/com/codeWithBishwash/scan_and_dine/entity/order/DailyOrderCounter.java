package com.codeWithBishwash.scan_and_dine.entity.order;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "daily_order_counter",
        uniqueConstraints = @UniqueConstraint(columnNames = {"restaurant_id", "order_date"}))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DailyOrderCounter {

    @Id
    private UUID id;

    @Column(name = "restaurant_id", nullable = false)
    private UUID restaurantId;

    @Column(name = "order_date", nullable = false)
    private LocalDate orderDate;

    @Column(name = "current_count", nullable = false)
    @Builder.Default
    private Long currentCount = 0L;
}