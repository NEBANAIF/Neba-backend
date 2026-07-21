package com.neba.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Lightweight keep-alive endpoint for uptime pingers (e.g. cron-job.org).
 *
 * Render's free tier spins the service down after inactivity, so an
 * external cron job pings this URL periodically to keep it warm.
 *
 * This is intentionally NOT /actuator/health — that endpoint (with
 * show-details enabled) can return a large payload describing DB,
 * disk space, etc., which exceeds cron-job.org's response size limit
 * and causes the job to fail with "output too large". This endpoint
 * returns a couple of bytes, nothing more.
 */
@RestController
public class PingController {

    @GetMapping("/api/ping")
    public ResponseEntity<String> ping() {
        return ResponseEntity.ok("OK");
    }
}
