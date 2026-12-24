package com.abhishek.railease.train;

import com.abhishek.railease.train.dto.CreateTrainRequest;
import com.abhishek.railease.train.dto.TrainResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Admin endpoints to manage trains. Thin by design: it only translates HTTP
 * to/from method calls and delegates all logic to TrainService.
 */
@RestController
@RequestMapping("/api/admin/trains")
public class TrainController {

    private final TrainService trainService;

    public TrainController(TrainService trainService) {
        this.trainService = trainService;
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
     * GET /api/admin/trains/{id}
     * @PathVariable → binds the {id} from the URL to the method parameter.
     */
    @GetMapping("/{id}")
    public TrainResponse get(@PathVariable Long id) {
        return trainService.getTrain(id);
    }
}
