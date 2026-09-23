package com.codeWithBishwash.scan_and_dine.schedular;

import com.codeWithBishwash.scan_and_dine.entity.reservation.Reservation;
import com.codeWithBishwash.scan_and_dine.entity.tableservice.RestaurantTable;
import com.codeWithBishwash.scan_and_dine.enums.reservation.ReservationStatus;
import com.codeWithBishwash.scan_and_dine.enums.tableservice.TableStatus;
import com.codeWithBishwash.scan_and_dine.repository.reservation.ReservationRepository;
import com.codeWithBishwash.scan_and_dine.repository.tableservice.RestaurantTableRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class ReservationScheduler {

    private static final int NO_SHOW_GRACE_MINUTES = 30;

    private final ReservationRepository reservationRepository;
    private final RestaurantTableRepository tableRepository;

    // Runs every 2 minutes
    @Scheduled(fixedRate = 120000)
    @Transactional
    public void autoCancelNoShows() {
        LocalDateTime cutoff = LocalDateTime.now().minusMinutes(NO_SHOW_GRACE_MINUTES);

        List<Reservation> noShows = reservationRepository.findByStatusInAndStartTimeBefore(
                List.of(ReservationStatus.PENDING, ReservationStatus.CONFIRMED), cutoff);

        for (Reservation res : noShows) {
            res.setStatus(ReservationStatus.NO_SHOW);


            if (res.getTable() != null) {
                RestaurantTable table = res.getTable();
                if (table.getStatus() != TableStatus.OCCUPIED) {
                    table.setStatus(TableStatus.AVAILABLE);
                    tableRepository.save(table);
                } else {
                    log.info("No-show reservation {} table {} is currently OCCUPIED by another party — leaving table status untouched",
                            res.getId(), table.getTableNumber());
                }
            }

            log.info("Auto-cancelled no-show reservation {} (startTime {}), table {}",
                    res.getId(), res.getStartTime(),
                    res.getTable() != null ? res.getTable().getTableNumber() : "N/A");
        }

        reservationRepository.saveAll(noShows);
    }
}