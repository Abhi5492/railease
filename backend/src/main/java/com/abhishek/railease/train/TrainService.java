package com.abhishek.railease.train;

import com.abhishek.railease.common.ConflictException;
import com.abhishek.railease.common.NotFoundException;
import com.abhishek.railease.train.dto.CreateTrainRequest;
import com.abhishek.railease.train.dto.TrainResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * The SERVICE layer holds business logic and sits between the Controller
 * (HTTP concerns) and the Repository (DB concerns). Controllers stay thin;
 * rules live here.
 */
@Service
public class TrainService {

    private final TrainRepository trainRepository;

    // Constructor injection: Spring passes in the repository bean automatically.
    public TrainService(TrainRepository trainRepository) {
        this.trainRepository = trainRepository;
    }

    /**
     * Create a train with its coaches and seats.
     *
     * @Transactional → everything in this method runs in ONE database transaction.
     * If any insert fails partway, the whole thing rolls back — you never end up
     * with a train that has half its coaches. (ACID atomicity, a Phase 3 topic
     * you're getting an early taste of.)
     */
    @Transactional
    public TrainResponse createTrain(CreateTrainRequest request) {
        if (trainRepository.existsByNumber(request.number())) {
            // 409 Conflict: the input is fine, it just clashes with existing data.
            throw new ConflictException("TRAIN_EXISTS", "Train " + request.number() + " already exists");
        }

        // Build the in-memory object graph from the DTO...
        Train train = new Train(request.number(), request.name());
        for (CreateTrainRequest.CoachDto coachDto : request.coaches()) {
            Coach coach = new Coach(coachDto.code(), coachDto.classType());
            for (CreateTrainRequest.SeatDto seatDto : coachDto.seats()) {
                coach.addSeat(new Seat(seatDto.seatNumber(), seatDto.berthType()));
            }
            train.addCoach(coach);
        }

        // ...then save. Because of cascade = ALL on the relationships, this single
        // save() persists the train, all coaches, and all seats.
        Train saved = trainRepository.save(train);

        return toResponse(saved);
    }

    /**
     * readOnly = true is a hint that this transaction won't write — lets the DB/driver
     * optimize. It ALSO keeps the transaction open while we read the lazy 'coaches'
     * and 'seats' collections during mapping (otherwise you'd hit a
     * LazyInitializationException). This is why mapping happens inside the service.
     */
    @Transactional(readOnly = true)
    public TrainResponse getTrain(Long id) {
        Train train = trainRepository.findWithCoachesById(id)
                .orElseThrow(() -> new NotFoundException("TRAIN_NOT_FOUND", "Train " + id + " not found"));
        return toResponse(train);
    }

    // ----- entity -> DTO mapping -----

    private TrainResponse toResponse(Train train) {
        List<TrainResponse.CoachResponse> coaches = train.getCoaches().stream()
                .map(this::toCoachResponse)
                .toList();
        return new TrainResponse(train.getId(), train.getNumber(), train.getName(), coaches);
    }

    private TrainResponse.CoachResponse toCoachResponse(Coach coach) {
        List<TrainResponse.SeatResponse> seats = coach.getSeats().stream()
                .map(s -> new TrainResponse.SeatResponse(s.getId(), s.getSeatNumber(), s.getBerthType()))
                .toList();
        return new TrainResponse.CoachResponse(coach.getId(), coach.getCode(), coach.getClassType(), seats);
    }
}
