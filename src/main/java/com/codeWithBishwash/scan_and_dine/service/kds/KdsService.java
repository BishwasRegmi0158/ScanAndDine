package com.codeWithBishwash.scan_and_dine.service.kds;

import com.codeWithBishwash.scan_and_dine.dto.kds.KdsTicketResponseDto;
import com.codeWithBishwash.scan_and_dine.entity.order.OrderItem;
import com.codeWithBishwash.scan_and_dine.enums.restaurant.PrepStation;
import com.codeWithBishwash.scan_and_dine.mapper.kds.KdsMapper;
import com.codeWithBishwash.scan_and_dine.repository.order.OrderItemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
@RequiredArgsConstructor
public class KdsService {

    private final OrderItemRepository orderItemRepository;
    private final KdsMapper kdsMapper;

    @Transactional(readOnly = true)
    public List<KdsTicketResponseDto> getStationQueue(UUID restaurantId, PrepStation station) {
        List<OrderItem> items = orderItemRepository.findActiveStationItems(restaurantId, station);

        // group by parent order, preserving the placedAt ASC order the query already applied
        Map<UUID, List<OrderItem>> byOrder = new LinkedHashMap<>();
        for (OrderItem item : items) {
            byOrder.computeIfAbsent(item.getOrder().getId(), k -> new ArrayList<>()).add(item);
        }

        return byOrder.values().stream()
                .map(orderItems -> kdsMapper.toTicketDto(orderItems.get(0).getOrder(), orderItems))
                .toList();
    }
}