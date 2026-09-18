package com.codeWithBishwash.scan_and_dine.schedular;

import com.codeWithBishwash.scan_and_dine.entity.reservation.Reservation;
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

    private final ReservationRepository reservationRepository;
    private final RestaurantTableRepository tableRepository;

    // Checks every 2 minutes
    @Scheduled(fixedRate = 120000)
    @Transactional
    public void autoReleaseFinishedReservations() {
        LocalDateTime now = LocalDateTime.now();

        // Find seated reservations whose reserved end time has elapsed
        List<Reservation> finishedSeated = reservationRepository.findByStatusAndEndTimeBefore(
                ReservationStatus.SEATED, now);

        for (Reservation res : finishedSeated) {
            res.setStatus(ReservationStatus.COMPLETED);

            // Free table back to AVAILABLE
            if (res.getTable() != null) {
                res.getTable().setStatus(TableStatus.AVAILABLE);
                tableRepository.save(res.getTable());
            }
            log.info("Auto-completed reservation {} and restored table {}",
                    res.getId(), res.getTable() != null ? res.getTable().getTableNumber() : "N/A");
        }

        reservationRepository.saveAll(finishedSeated);
    }
}