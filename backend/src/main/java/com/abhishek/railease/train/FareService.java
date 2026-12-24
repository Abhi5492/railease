package com.abhishek.railease.train;

import com.abhishek.railease.common.BadRequestException;
import com.abhishek.railease.train.dto.FareResponse;
import com.abhishek.railease.train.dto.SetFaresRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Fares: price per class between two stops of the train's route.
 */
@Service
public class FareService {

    private final FareRepository fareRepository;
    private final TrainService trainService;

    public FareService(FareRepository fareRepository, TrainService trainService) {
        this.fareRepository = fareRepository;
        this.trainService = trainService;
    }

    /** Replace all fares of a train. Validates against the train's route and coaches. */
    @Transactional
    public List<FareResponse> setFares(Long trainId, SetFaresRequest request) {
        Train train = trainService.getTrainEntity(trainId);
        int stopCount = train.getRoute().size();
        if (stopCount < 2) {
            throw new BadRequestException("ROUTE_REQUIRED", "Set the train's route before adding fares");
        }
        Set<ClassType> classes = train.getCoaches().stream().map(Coach::getClassType).collect(Collectors.toSet());

        Set<String> seen = new HashSet<>();
        for (SetFaresRequest.FareDto f : request.fares()) {
            if (f.fromSequence() >= f.toSequence()) {
                throw new BadRequestException("INVALID_FARE", "fromSequence must be before toSequence");
            }
            if (f.toSequence() > stopCount) {
                throw new BadRequestException("INVALID_FARE",
                        "Stop " + f.toSequence() + " doesn't exist; the route has " + stopCount + " stops");
            }
            if (!classes.contains(f.classType())) {
                throw new BadRequestException("INVALID_FARE", "Train has no " + f.classType() + " coaches");
            }
            if (!seen.add(f.classType() + ":" + f.fromSequence() + ":" + f.toSequence())) {
                throw new BadRequestException("DUPLICATE_FARE",
                        "Duplicate fare for " + f.classType() + " " + f.fromSequence() + "→" + f.toSequence());
            }
        }

        // Bulk delete runs immediately, so the inserts below can't hit the UNIQUE constraint.
        fareRepository.deleteAllByTrainId(trainId);
        fareRepository.saveAll(request.fares().stream()
                .map(f -> new Fare(train, f.classType(), f.fromSequence(), f.toSequence(), f.amount()))
                .toList());
        return getFares(trainId);
    }

    /** For other modules (bookings): the price of one class between two stops, if set. */
    @Transactional(readOnly = true)
    public Optional<BigDecimal> findFare(Long trainId, ClassType classType, int fromSequence, int toSequence) {
        return fareRepository.findByTrainIdAndClassTypeAndFromSequenceAndToSequence(trainId, classType, fromSequence, toSequence)
                .map(Fare::getAmount);
    }

    @Transactional(readOnly = true)
    public List<FareResponse> getFares(Long trainId) {
        Train train = trainService.getTrainEntity(trainId);
        List<RouteStation> route = train.getRoute();
        return fareRepository.findByTrainIdOrderByClassTypeAscFromSequenceAscToSequenceAsc(trainId).stream()
                .map(f -> new FareResponse(f.getId(), f.getClassType(), f.getFromSequence(), f.getToSequence(),
                        stationCode(route, f.getFromSequence()), stationCode(route, f.getToSequence()),
                        f.getAmount()))
                .toList();
    }

    private static String stationCode(List<RouteStation> route, int sequence) {
        return sequence <= route.size() ? route.get(sequence - 1).getStation().getCode() : null;
    }
}
