package com.tomatolive.dispatch;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/riders")
public class DispatchController {

    @GetMapping("/{id}/offers")
    public ResponseEntity<Map<String, Object>> listOffers(@PathVariable String id) {
        // TODO(M5): Return active non-expired dispatch offers for rider
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED)
                .body(Map.of("status", "TODO", "endpoint", "GET /api/riders/" + id + "/offers"));
    }

    @PostMapping("/{id}/offers/{offerId}/accept")
    public ResponseEntity<Map<String, Object>> acceptOffer(
            @PathVariable String id,
            @PathVariable String offerId
    ) {
        // TODO(M5): Atomically claim offer, enforce 30s expiry, rider capacity guard, and order_assignments PK
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED)
                .body(Map.of("status", "TODO", "endpoint", "POST /api/riders/" + id + "/offers/" + offerId + "/accept"));
    }
}
