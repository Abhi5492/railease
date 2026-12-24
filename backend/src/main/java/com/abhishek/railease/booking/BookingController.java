package com.abhishek.railease.booking;

import com.abhishek.railease.booking.dto.BookingResponse;
import com.abhishek.railease.booking.dto.CreateBookingRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BookingResponse create(@Valid @RequestBody CreateBookingRequest request) {
        return bookingService.create(request);
    }

    /** GET /api/bookings?email=me@example.com — "My trips" until login exists. */
    @GetMapping
    public List<BookingResponse> mine(@RequestParam String email) {
        return bookingService.listByEmail(email);
    }

    @GetMapping("/{pnr}")
    public BookingResponse get(@PathVariable String pnr) {
        return bookingService.get(pnr);
    }

    public record CancelRequest(@NotBlank @Email String contactEmail) {
    }

    @PostMapping("/{pnr}/cancel")
    public BookingResponse cancel(@PathVariable String pnr, @Valid @RequestBody CancelRequest request) {
        return bookingService.cancel(pnr, request.contactEmail());
    }
}
