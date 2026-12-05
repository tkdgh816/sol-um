package io.github.tkdgh816.solum.service.auth;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mysql.MySQLContainer;
import org.testcontainers.utility.MountableFile;

/**
 * ‘한 번 쓴 갱신 토큰은 다시 쓸 수 없다’는 규칙은 DELETE가 지운 건수로 지키므로, 실제 MySQL(InnoDB)의 행 잠금에서 확인합니다.
 * 실행에는 Docker가 필요합니다.
 */
@Testcontainers
@SpringBootTest(properties = "solum.auth.jwt-secret=test-only-secret-test-only-secret-0123456789")
@DisplayName("갱신 토큰")
class RefreshTokenServiceTest {

	@Container
	@ServiceConnection
	static MySQLContainer mysql = new MySQLContainer("mysql:8.4")
			.withCopyFileToContainer(MountableFile.forHostPath("db/schema.sql"),
					"/docker-entrypoint-initdb.d/schema.sql");

	private static final long MEMBER = 1;
	private static final int ROUNDS = 20;
	/** JdbcTemplate은 JVM 시간대로, JPA는 UTC로 일시를 다루므로 시간대 차이보다 넉넉하게 과거로 둡니다. */
	private static final Instant EXPIRED = Instant.now().minus(Duration.ofDays(2));

	@Autowired
	RefreshTokenService service;
	@Autowired
	JdbcTemplate jdbc;

	private ExecutorService executor;

	@BeforeEach
	void setUp() {
		executor = Executors.newFixedThreadPool(2);
		jdbc.update("DELETE FROM refresh_tokens");
		jdbc.update("""
				INSERT IGNORE INTO members (id, provider, provider_user_id, nickname, nickname_key, created_at)
				VALUES (?, 'google', 'user-1', '회원1', '회원1', NOW(3))
				""", MEMBER);
	}

	@AfterEach
	void tearDown() {
		executor.shutdownNow();
	}

	@Test
	@DisplayName("발급한 토큰을 쓰면 회원 ID를 돌려준다")
	void consumesIssuedToken() {
		String token = service.issue(MEMBER);

		assertThat(service.consume(token)).contains(MEMBER);
	}

	@Test
	@DisplayName("한 번 쓴 토큰은 다시 쓸 수 없다")
	void rejectsReusedToken() {
		String token = service.issue(MEMBER);
		service.consume(token);

		assertThat(service.consume(token)).isEmpty();
		assertThat(tokenCount()).isZero();
	}

	@Test
	@DisplayName("같은 토큰을 동시에 쓰면 하나만 성공한다")
	void allowsOnlyOneOfConcurrentUses() throws Exception {
		for (int round = 0; round < ROUNDS; round++) {
			String token = service.issue(MEMBER);
			CountDownLatch start = new CountDownLatch(1);
			List<Future<Optional<Long>>> uses = new ArrayList<>();
			for (int i = 0; i < 2; i++) {
				uses.add(executor.submit(() -> {
					start.await();
					return service.consume(token);
				}));
			}
			start.countDown();

			List<Optional<Long>> results = new ArrayList<>();
			for (Future<Optional<Long>> use : uses) {
				results.add(use.get(10, TimeUnit.SECONDS));
			}
			assertThat(results).as("%d번째 시도", round + 1).filteredOn(Optional::isPresent).hasSize(1);
		}
		assertThat(tokenCount()).isZero();
	}

	@Test
	@DisplayName("만료된 토큰은 거절하고 지운다")
	void rejectsAndDeletesExpiredToken() {
		String token = "expired-token";
		insert(token, EXPIRED);

		assertThat(service.consume(token)).isEmpty();
		assertThat(tokenCount()).isZero();
	}

	@Test
	@DisplayName("모르는 토큰과 빈 토큰은 거절한다")
	void rejectsUnknownOrMissingToken() {
		service.issue(MEMBER);

		assertThat(service.consume("unknown-token")).isEmpty();
		assertThat(service.consume(null)).isEmpty();
		assertThat(tokenCount()).isOne();
	}

	@Test
	@DisplayName("DB에는 토큰 원문이 아니라 SHA-256 해시를 저장한다")
	void storesOnlyHash() {
		String token = service.issue(MEMBER);

		assertThat(jdbc.queryForList("SELECT token_hash FROM refresh_tokens", String.class))
				.containsExactly(sha256(token))
				.doesNotContain(token);
	}

	@Test
	@DisplayName("새로 발급할 때 그 회원의 만료된 토큰을 지운다")
	void deletesExpiredTokensOnIssue() {
		insert("expired-token", EXPIRED);

		String token = service.issue(MEMBER);

		assertThat(jdbc.queryForList("SELECT token_hash FROM refresh_tokens", String.class))
				.containsExactly(sha256(token));
	}

	private void insert(String token, Instant expiresAt) {
		jdbc.update("INSERT INTO refresh_tokens (member_id, token_hash, expires_at) VALUES (?, ?, ?)", MEMBER,
				sha256(token), Timestamp.from(expiresAt));
	}

	private int tokenCount() {
		return jdbc.queryForObject("SELECT COUNT(*) FROM refresh_tokens", Integer.class);
	}

	private static String sha256(String token) {
		try {
			return HexFormat.of().formatHex(
					MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8)));
		} catch (Exception e) {
			throw new IllegalStateException(e);
		}
	}
}
