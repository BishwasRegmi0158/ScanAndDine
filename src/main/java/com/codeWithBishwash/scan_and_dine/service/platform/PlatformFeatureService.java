package com.codeWithBishwash.scan_and_dine.service.platform;

import com.codeWithBishwash.scan_and_dine.dto.feature.CreatePlatformFeatureRequestDto;
import com.codeWithBishwash.scan_and_dine.dto.feature.PlatformFeatureResponseDto;
import com.codeWithBishwash.scan_and_dine.entity.tenant.PlatformFeature;
import com.codeWithBishwash.scan_and_dine.exception.DuplicateResourceException;
import com.codeWithBishwash.scan_and_dine.mapper.tenant.PlatformFeatureMapper;
import com.codeWithBishwash.scan_and_dine.repository.tenant.PlatformFeatureRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class PlatformFeatureService {

    private final PlatformFeatureRepository platformFeatureRepository;
    private final PlatformFeatureMapper platformFeatureMapper;

    @Transactional
    public PlatformFeatureResponseDto createFeature(CreatePlatformFeatureRequestDto dto) {
        try {
            PlatformFeature saved = platformFeatureRepository.save(platformFeatureMapper.toEntity(dto));
            return platformFeatureMapper.toResponseDto(saved);
        } catch (DataIntegrityViolationException e) {
            throw new DuplicateResourceException("Feature key already exists: " + dto.getFeatureKey());
        }
    }

    @Transactional(readOnly = true)
    public List<PlatformFeatureResponseDto> listFeatures() {
        return platformFeatureRepository.findAll().stream()
                .map(platformFeatureMapper::toResponseDto)
                .toList();
    }
}