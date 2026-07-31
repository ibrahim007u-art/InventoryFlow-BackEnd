package com.ibrahim.inventory.demo.auth;

import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/public/demo")
public class DemoSessionController {

    private final DemoSessionService
            demoSessionService;

    public DemoSessionController(
            DemoSessionService demoSessionService
    ) {
        this.demoSessionService =
                demoSessionService;
    }

    @PostMapping("/session")
    public ResponseEntity<DemoSessionResponse>
    createSession(
            @Valid
            @RequestBody
            DemoSessionRequest request
    ) {
        DemoSessionResponse response =
                demoSessionService
                        .createSession(request);

        return ResponseEntity
                .ok()
                .cacheControl(
                        CacheControl.noStore()
                )
                .header(
                        HttpHeaders.PRAGMA,
                        "no-cache"
                )
                .header(
                        HttpHeaders.EXPIRES,
                        "0"
                )
                .body(response);
    }
}