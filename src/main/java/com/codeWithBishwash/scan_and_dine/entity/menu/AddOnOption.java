package com.codeWithBishwash.scan_and_dine.entity.menu;

import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

@Entity
@Table(name = "add_on_options")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AddOnOption {

    @Id
    @GeneratedValue
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "add_on_group_id", nullable = false)
    private AddOnGroup addOnGroup;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(name = "extra_price", nullable = false)
    @Builder.Default
    private Long extraPrice = 0L;

    @Column(name = "sort_order", nullable = false)
    @Builder.Default
    private Integer sortOrder = 0;

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof AddOnOption that)) return false;
        return id != null && id.equals(that.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}