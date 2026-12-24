package com.abhishek.railease.station;

import com.abhishek.railease.common.ConflictException;
import com.abhishek.railease.common.NotFoundException;
import com.abhishek.railease.station.dto.CreateStationRequest;
import com.abhishek.railease.station.dto.StationResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Owns the station table. Other modules (e.g. train routes) must go through this
 * service — never through StationRepository directly. That's the module-boundary
 * rule from the HLD: each module owns its data.
 */
@Service
public class StationService {

    private final StationRepository stationRepository;

    public StationService(StationRepository stationRepository) {
        this.stationRepository = stationRepository;
    }

    @Transactional
    public StationResponse create(CreateStationRequest request) {
        String code = normalize(request.code());
        if (stationRepository.existsByCode(code)) {
            throw new ConflictException("STATION_EXISTS", "Station " + code + " already exists");
        }
        Station saved = stationRepository.save(new Station(code, request.name().trim(), request.city().trim()));
        return StationResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<StationResponse> list(String query) {
        List<Station> stations = (query == null || query.isBlank())
                ? stationRepository.findAllByOrderByCodeAsc()
                : stationRepository.search(query.trim().toUpperCase(Locale.ROOT));
        return stations.stream().map(StationResponse::from).toList();
    }

    /**
     * For other modules: load stations by code, keyed by code. Fails with 404 listing
     * EVERY unknown code at once, so the admin can fix them all in one go.
     */
    @Transactional(readOnly = true)
    public Map<String, Station> getByCodes(Collection<String> codes) {
        List<String> normalized = codes.stream().map(StationService::normalize).toList();
        Map<String, Station> found = stationRepository.findByCodeIn(normalized).stream()
                .collect(Collectors.toMap(Station::getCode, Function.identity()));
        List<String> missing = normalized.stream().filter(c -> !found.containsKey(c)).distinct().toList();
        if (!missing.isEmpty()) {
            throw new NotFoundException("STATION_NOT_FOUND", "Unknown station code(s): " + String.join(", ", missing));
        }
        return found;
    }

    @Transactional(readOnly = true)
    public long count() {
        return stationRepository.count();
    }

    /** Codes are stored upper-case so 'ndls' and 'NDLS' are the same station. */
    public static String normalize(String code) {
        return code.trim().toUpperCase(Locale.ROOT);
    }
}
