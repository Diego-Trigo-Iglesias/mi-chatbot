package com.diegotrigo.chatbot.chatbot_backend.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;

class ChatRateLimiterTests {

	private final TestClock clock = new TestClock();

	@Test
	void limitsEachClientPerMinute() {
		ChatRateLimiter limiter = new ChatRateLimiter(2, 100, clock);

		assertThat(limiter.tryAcquire("a")).isTrue();
		assertThat(limiter.tryAcquire("a")).isTrue();
		assertThat(limiter.tryAcquire("a")).isFalse();
		assertThat(limiter.tryAcquire("b")).isTrue();

		clock.now = clock.now.plusSeconds(60);
		assertThat(limiter.tryAcquire("a")).isTrue();
	}

	@Test
	void limitsTheDailyTotalAcrossClients() {
		ChatRateLimiter limiter = new ChatRateLimiter(10, 2, clock);

		assertThat(limiter.tryAcquire("a")).isTrue();
		assertThat(limiter.tryAcquire("b")).isTrue();
		assertThat(limiter.tryAcquire("c")).isFalse();

		clock.now = clock.now.plusSeconds(24 * 60 * 60);
		assertThat(limiter.tryAcquire("c")).isTrue();
	}

	private static final class TestClock extends Clock {

		private Instant now = Instant.parse("2026-01-01T10:00:00Z");

		@Override
		public ZoneId getZone() {
			return ZoneOffset.UTC;
		}

		@Override
		public Clock withZone(ZoneId zone) {
			return this;
		}

		@Override
		public Instant instant() {
			return now;
		}
	}
}
