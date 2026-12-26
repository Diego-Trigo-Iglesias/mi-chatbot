package com.diegotrigo.chatbot.chatbot_backend.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.util.HashMap;
import java.util.Map;

/**
 * Límite de mensajes para proteger la cuota de OpenAI: por cliente y minuto, y total por día (UTC).
 * Vive en memoria, así que se reinicia con la aplicación y no se comparte entre varias instancias.
 */
@Component
public class ChatRateLimiter {

    private static final long MINUTE_MS = 60_000;
    private static final long DAY_MS = 24 * 60 * MINUTE_MS;

    private final int perMinute;
    private final int perDay;
    private final Clock clock;

    private final Map<String, Integer> usedThisMinute = new HashMap<>();
    private long minute;
    private long day;
    private int usedToday;

    @Autowired
    public ChatRateLimiter(@Value("${chat.rate-limit.per-minute}") int perMinute,
                           @Value("${chat.rate-limit.per-day}") int perDay) {
        this(perMinute, perDay, Clock.systemUTC());
    }

    ChatRateLimiter(int perMinute, int perDay, Clock clock) {
        this.perMinute = perMinute;
        this.perDay = perDay;
        this.clock = clock;
    }

    /** Cuenta el mensaje y devuelve true si el cliente todavía puede enviarlo. */
    public synchronized boolean tryAcquire(String client) {
        long now = clock.millis();
        if (now / MINUTE_MS != minute) {
            minute = now / MINUTE_MS;
            usedThisMinute.clear();
        }
        if (now / DAY_MS != day) {
            day = now / DAY_MS;
            usedToday = 0;
        }

        int used = usedThisMinute.getOrDefault(client, 0);
        if (used >= perMinute || usedToday >= perDay) {
            return false;
        }
        usedThisMinute.put(client, used + 1);
        usedToday++;
        return true;
    }
}
