package com.abhishek.railease.train;

import com.abhishek.railease.common.BadRequestException;
import com.abhishek.railease.common.PageResponse;
import com.abhishek.railease.train.dto.CreateTrainRequest;
import com.abhishek.railease.train.dto.FareResponse;
import com.abhishek.railease.train.dto.SetFaresRequest;
import com.abhishek.railease.train.dto.SetRouteRequest;
import com.abhishek.railease.train.dto.TrainResponse;
import com.abhishek.railease.train.dto.TrainSummaryResponse;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Admin endpoints to manage trains. Thin by design: it only translates HTTP
 * to/from method calls and delegates all logic to the services.
 */
@RestController
@RequestMapping("/api/admin/trains")
public class TrainController {

    private final TrainService trainService;
    private final FareService fareService;

    public TrainController(TrainService trainService, FareService fareService) {
        this.trainService = trainService;
        this.fareService = fareService;
    }

    /**
     * POST /api/admin/trains
     * @RequestBody → Jackson deserializes the JSON body into a CreateTrainRequest.
     * @ResponseStatus(CREATED) → return 201 (the correct code for "resource created").
     * @Valid → run the Bean Validation annotations on the DTO first; failures throw
     *          MethodArgumentNotValidException, which ApiExceptionHandler turns into a 400.
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TrainResponse create(@Valid @RequestBody CreateTrainRequest request) {
        return trainService.createTrain(request);
    }

    /**
     * GET /api/admin/trains?q=rajdhani&page=0&size=24 — one page of summaries, sorted by number.
     * size is capped so a client can't ask for a million rows in one request.
     */
    @GetMapping
    public PageResponse<TrainSummaryResponse> list(@RequestParam(required = false) String q,
                                                   @RequestParam(defaultValue = "0") int page,
                                                   @RequestParam(defaultValue = "24") int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new BadRequestException("INVALID_PAGE", "page must be >= 0 and size between 1 and 100");
        }
        return trainService.listTrains(q, PageRequest.of(page, size, Sort.by("number")));
    }

    /**
     * GET /api/admin/trains/{id}
     * @PathVariable → binds the {id} from the URL to the method parameter.
     */
    @GetMapping("/{id}")
    public TrainResponse get(@PathVariable Long id) {
        return trainService.getTrain(id);
    }

    /** PUT = replace the whole route (idempotent: sending the same body twice gives the same result). */
    @PutMapping("/{id}/route")
    public TrainResponse setRoute(@PathVariable Long id, @Valid @RequestBody SetRouteRequest request) {
        return trainService.setRoute(id, request);
    }

    @PutMapping("/{id}/fares")
    public List<FareResponse> setFares(@PathVariable Long id, @Valid @RequestBody SetFaresRequest request) {
        return fareService.setFares(id, request);
    }

    @GetMapping("/{id}/fares")
    public List<FareResponse> getFares(@PathVariable Long id) {
        return fareService.getFares(id);
    }
}
