package com.paulzzrx.notifications.notification;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class NotificationController {

    private final NotificationRepository repository;

    public NotificationController(NotificationRepository repository) {
        this.repository = repository;
    }

    /** Lists every notification processed by the worker (newest first). */
    @GetMapping("/notifications")
    public List<Notification> list() {
        return repository.findAllByOrderBySentAtDesc();
    }
}
