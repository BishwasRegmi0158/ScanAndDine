package com.codeWithBishwash.scan_and_dine.entity.bill;

import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

@Entity
@Table(name = "bill_number_counter",
        uniqueConstraints = @UniqueConstraint(columnNames = {"restaurant_id", "year"}))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BillNumberCounter {

    @Id
    private UUID id;

    @Column(name = "restaurant_id", nullable = false)
    private UUID restaurantId;

    @Column(nullable = false)
    private Integer year;

    @Column(name = "count_so_far", nullable = false)
    @Builder.Default
    private Long countSoFar = 0L; // pre-increment value — SequentialNumberGenerator adds the +1
}