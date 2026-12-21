package com.tomatolive.eval;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/eval")
@ConditionalOnProperty(name = "app.eval.hooks-enabled", havingValue = "true")
public class EvalController {

    @PostMapping("/actors")
    public ResponseEntity<Map<String, Object>> provisionActors(@RequestBody(required = false) Map<String, Object> request) {
        // TODO(M2): Provision test actors in users table and issue JWTs for automated evals
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED)
                .body(Map.of("status", "TODO", "endpoint", "POST /api/eval/actors"));
    }
}
