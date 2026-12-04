package io.github.tkdgh816.solum.service.chill;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mysql.MySQLContainer;
import org.testcontainers.utility.MountableFile;

import io.github.tkdgh816.solum.domain.chill.Chill;
import io.github.tkdgh816.solum.domain.chill.ImpressionBody;
import io.github.tkdgh816.solum.domain.chill.MusicElement;
import io.github.tkdgh816.solum.domain.chill.Sentiment;
import io.github.tkdgh816.solum.domain.common.ConflictException;
import io.github.tkdgh816.solum.domain.common.RuleViolation;
import io.github.tkdgh816.solum.dto.request.AddPointsRequest;
import io.github.tkdgh816.solum.dto.request.AgreeRequest;
import io.github.tkdgh816.solum.dto.request.MarkChillsRequest;
import io.github.tkdgh816.solum.dto.request.RewriteImpressionRequest;
import io.github.tkdgh816.solum.dto.request.WriteImpressionRequest;
import io.github.tkdgh816.solum.repository.chill.ChillRepository;
import io.github.tkdgh816.solum.repository.chill.ImpressionRepository;

/**
 * 잠금과 격리 수준은 실제 MySQL(InnoDB)에서만 그대로 재현되므로 컨테이너의 MySQL에 db/schema.sql을 적용해 실행합니다. 실행에는
 * Docker가 필요합니다.
 */
@Testcontainers
@SpringBootTest(properties = "solum.auth.jwt-secret=test-only-secret-test-only-secret-0123456789")
class ChillServiceTest {

	/** 잠금 대기를 확인하려고 performance_schema를 읽으므로 root로 접속합니다. */
	@Container
	@ServiceConnection
	static MySQLContainer mysql = new MySQLContainer("mysql:8.4").withUsername("root")
			.withCopyFileToContainer(MountableFile.forHostPath("db/schema.sql"),
					"/docker-entrypoint-initdb.d/schema.sql");

	private static final long TRACK = 100;
	private static final long OWNER = 1;
	private static final long OTHER = 2;
	private static final long READER = 3;
	private static final Duration WAIT = Duration.ofSeconds(10);

	@Autowired
	ChillService service;
	@Autowired
	ChillRepository chills;
	@Autowired
	ImpressionRepository impressions;
	@Autowired
	JdbcTemplate jdbc;
	@Autowired
	PlatformTransactionManager transactionManager;

	private ExecutorService executor;

	@BeforeEach
	void setUp() {
		executor = Executors.newFixedThreadPool(2);
		List.of("impression_reports", "impression_agreements", "impressions", "chill_points", "chills")
				.forEach(table -> jdbc.update("DELETE FROM " + table));
		jdbc.update("""
				INSERT IGNORE INTO albums (id, title, title_key, artist_label, search_text, release_date, track_count, cover_video_id)
				VALUES (10, '앨범', '앨범', '가수', '앨범 가수', '2020-01-01', 1, 'cover')
				""");
		jdbc.update("""
				INSERT IGNORE INTO album_tracks (id, album_id, title, title_key, artist_credit, search_text, release_date, youtube_video_id)
				VALUES (?, 10, '노래', '노래', '가수', '노래 가수', '2020-01-01', 'video')
				""", TRACK);
		for (long id : List.of(OWNER, OTHER, READER)) {
			jdbc.update("""
					INSERT IGNORE INTO members (id, provider, provider_user_id, nickname, nickname_key, created_at)
					VALUES (?, 'google', ?, ?, ?, NOW(3))
					""", id, "user-" + id, "회원" + id, "회원" + id);
		}
	}

	@AfterEach
	void tearDown() {
		executor.shutdownNow();
	}

	@Nested
	@DisplayName("소름 남기기")
	class Mark {

		@Test
		@DisplayName("같은 key를 다시 보내도 한 번만 저장한다")
		void savesOnceWhenSameKeyIsResent() {
			MarkChillsRequest request = request(item("00000000-0000-0000-0000-000000000001", 83_200));

			service.mark(OWNER, TRACK, request);
			service.mark(OWNER, TRACK, request);

			assertThat(chills.findByMemberId(OWNER)).singleElement()
					.satisfies(chill -> assertThat(chill.getPositionMs()).isEqualTo(83_000));
		}

		@Test
		@DisplayName("같은 초의 소름은 하나만 남긴다")
		void keepsOneChillPerSecond() {
			service.mark(OWNER, TRACK, request(item("00000000-0000-0000-0000-000000000001", 83_200),
					item("00000000-0000-0000-0000-000000000002", 83_800),
					item("00000000-0000-0000-0000-000000000003", 84_000)));

			assertThat(chills.findByMemberId(OWNER)).extracting(Chill::getPositionMs)
					.containsExactlyInAnyOrder(83_000, 84_000);
		}

		@Test
		@DisplayName("같은 요청이 동시에 들어와도 오류 없이 한 번만 저장한다")
		void savesOnceWhenSameRequestArrivesConcurrently() throws Exception {
			MarkChillsRequest request = request(item("00000000-0000-0000-0000-000000000001", 83_200));
			CountDownLatch start = new CountDownLatch(1);
			Callable<Object> mark = () -> {
				start.await();
				return service.mark(OWNER, TRACK, request);
			};

			Future<Object> first = executor.submit(mark);
			Future<Object> second = executor.submit(mark);
			start.countDown();

			first.get(WAIT.toSeconds(), TimeUnit.SECONDS);
			second.get(WAIT.toSeconds(), TimeUnit.SECONDS);
			assertThat(chills.findByMemberId(OWNER)).hasSize(1);
		}

		@Test
		@DisplayName("같은 초에 다른 key로 동시에 보내도 하나만 저장한다")
		void savesOnceWhenDifferentKeysHitSameSecondConcurrently() throws Exception {
			CountDownLatch start = new CountDownLatch(1);
			Future<Object> first = executor.submit(() -> {
				start.await();
				return service.mark(OWNER, TRACK, request(item("00000000-0000-0000-0000-000000000001", 83_200)));
			});
			Future<Object> second = executor.submit(() -> {
				start.await();
				return service.mark(OWNER, TRACK, request(item("00000000-0000-0000-0000-000000000002", 83_700)));
			});
			start.countDown();

			first.get(WAIT.toSeconds(), TimeUnit.SECONDS);
			second.get(WAIT.toSeconds(), TimeUnit.SECONDS);
			assertThat(chills.findByMemberId(OWNER)).hasSize(1);
		}
	}

	/**
	 * 한 트랜잭션이 소름 행을 잠근 채 변경을 마친 상태에서, 다른 요청이 그 잠금을 기다리게 한 뒤 커밋합니다. 기다리던 요청이 먼저 커밋된 변경을
	 * 기준으로 판단하는지 확인합니다.
	 */
	@Nested
	@DisplayName("감상 수정과 공감의 경합")
	class RewriteAgreementRace {

		private long chillId;
		private long impressionId;

		@BeforeEach
		void writeImpression() {
			service.mark(OWNER, TRACK, request(item("00000000-0000-0000-0000-000000000001", 83_000)));
			chillId = chills.findByMemberId(OWNER).getFirst().getId();
			service.addPoints(OWNER, chillId,
					new AddPointsRequest(List.of(new AddPointsRequest.Item(Sentiment.POSITIVE, MusicElement.VOCAL))));
			service.write(OWNER, chillId, new WriteImpressionRequest("처음 쓴 글"));
			impressionId = jdbc.queryForObject("SELECT id FROM impressions WHERE chill_id = ?", Long.class, chillId);
		}

		@Test
		@DisplayName("공감이 먼저 커밋되면 기다리던 수정은 거절된다")
		void rejectsWaitingRewriteWhenAgreementCommitsFirst() throws Exception {
			Future<Object> rewrite = whileLocked(chill -> chill.getImpression().agree(READER, 1, Instant.now()),
					() -> service.rewrite(OWNER, impressionId, new RewriteImpressionRequest("고친 글", 1)));

			assertThat(failure(rewrite)).isInstanceOf(RuleViolation.class).hasMessage("공감을 받은 감상은 수정할 수 없어요.");
			assertThat(stored()).isEqualTo("처음 쓴 글 v1 공감 1");
		}

		@Test
		@DisplayName("수정이 먼저 커밋되면 기다리던 공감은 409로 거절된다")
		void rejectsWaitingAgreementWithConflictWhenRewriteCommitsFirst() throws Exception {
			Future<Object> agree = whileLocked(
					chill -> chill.getImpression().rewrite(new ImpressionBody("고친 글"), 1),
					() -> service.agree(READER, impressionId, new AgreeRequest(1)));

			assertThat(failure(agree)).isInstanceOfSatisfying(ConflictException.class,
					e -> assertThat(e.getCode()).isEqualTo("IMPRESSION_CHANGED"));
			assertThat(stored()).isEqualTo("고친 글 v2 공감 0");
		}

		/**
		 * ChillService가 감상 ID로 잠그는 메서드를 READ COMMITTED로 실행하는 이유입니다. 잠금 전의 조회가 REPEATABLE READ의
		 * 스냅샷을 정하므로, 잠금을 기다리는 동안 커밋된 공감을 잠금을 얻은 뒤에도 보지 못합니다.
		 */
		@Test
		@DisplayName("REPEATABLE READ에서는 잠금을 얻은 뒤에도 기다리는 동안 커밋된 공감을 보지 못한다")
		void repeatableReadMissesAgreementCommittedWhileWaitingForLock() throws Exception {
			assertThat(agreementsSeenAfterLock(TransactionDefinition.ISOLATION_REPEATABLE_READ)).isZero();
		}

		@Test
		@DisplayName("READ COMMITTED에서는 잠금을 얻은 뒤 기다리는 동안 커밋된 공감을 본다")
		void readCommittedSeesAgreementCommittedWhileWaitingForLock() throws Exception {
			assertThat(agreementsSeenAfterLock(TransactionDefinition.ISOLATION_READ_COMMITTED)).isOne();
		}

		/** ChillService.lockImpression과 같은 순서(감상 ID로 소름 ID 조회 → 소름 잠금 → 감상 읽기)로 읽습니다. */
		private int agreementsSeenAfterLock(int isolation) throws Exception {
			TransactionTemplate reader = new TransactionTemplate(transactionManager);
			reader.setIsolationLevel(isolation);
			CountDownLatch snapshotTaken = new CountDownLatch(1);
			CountDownLatch agreed = new CountDownLatch(1);
			CountDownLatch released = new CountDownLatch(1);

			Future<Integer> seen = executor.submit(() -> reader.execute(status -> {
				long id = impressions.findChillIdById(impressionId).orElseThrow();
				snapshotTaken.countDown();
				await(agreed);
				return chills.findForUpdate(id).orElseThrow().getImpression().getAgreementCount();
			}));
			Future<?> holder = executor.submit(() -> transaction().executeWithoutResult(status -> {
				await(snapshotTaken);
				chills.findForUpdate(chillId).orElseThrow().getImpression().agree(READER, 1, Instant.now());
				chills.flush();
				agreed.countDown();
				await(released);
			}));

			await(agreed);
			awaitLockWait(seen);
			released.countDown();
			holder.get(WAIT.toSeconds(), TimeUnit.SECONDS);
			return seen.get(WAIT.toSeconds(), TimeUnit.SECONDS);
		}

		/** 소름 행을 잠그고 change를 반영한 채로, contender가 그 잠금을 기다리기 시작하면 커밋합니다. */
		private Future<Object> whileLocked(Consumer<Chill> change, Callable<Object> contender) throws Exception {
			CountDownLatch locked = new CountDownLatch(1);
			CountDownLatch released = new CountDownLatch(1);
			Future<?> holder = executor.submit(() -> transaction().executeWithoutResult(status -> {
				change.accept(chills.findForUpdate(chillId).orElseThrow());
				chills.flush();
				locked.countDown();
				await(released);
			}));

			await(locked);
			Future<Object> result = executor.submit(contender);
			awaitLockWait(result);
			released.countDown();
			holder.get(WAIT.toSeconds(), TimeUnit.SECONDS);
			return result;
		}

		private String stored() {
			return jdbc.queryForObject("""
					SELECT CONCAT(i.body, ' v', i.body_version, ' 공감 ',
					       (SELECT COUNT(*) FROM impression_agreements a WHERE a.impression_id = i.id))
					FROM impressions i WHERE i.id = ?
					""", String.class, impressionId);
		}
	}

	private TransactionTemplate transaction() {
		return new TransactionTemplate(transactionManager);
	}

	/**
	 * 다른 트랜잭션이 행 잠금을 기다리기 시작할 때까지 기다립니다. 그 전에 작업이 끝나면 더 기다리지 않습니다.
	 *
	 * information_schema.innodb_trx는 쓰지 않습니다. 그 표는 캐시를 거치는데, 캐시는 마지막으로 읽힌 뒤 0.1초가 지나야 갱신되므로 짧은
	 * 간격으로 읽으면 잠금 대기가 계속 보이지 않습니다. performance_schema.data_lock_waits는 읽을 때마다 현재 상태를 보여 줍니다.
	 */
	private void awaitLockWait(Future<?> waiter) throws InterruptedException {
		Instant deadline = Instant.now().plus(WAIT);
		while (!waiter.isDone()) {
			Integer waiting = jdbc.queryForObject("SELECT COUNT(*) FROM performance_schema.data_lock_waits",
					Integer.class);
			if (waiting != null && waiting > 0) {
				return;
			}
			if (Instant.now().isAfter(deadline)) {
				throw new AssertionError("다른 트랜잭션이 잠금을 기다리기 시작하지 않았습니다.");
			}
			Thread.sleep(20);
		}
	}

	private static Throwable failure(Future<?> future) throws Exception {
		try {
			future.get(WAIT.toSeconds(), TimeUnit.SECONDS);
		} catch (ExecutionException e) {
			return e.getCause();
		}
		throw new AssertionError("거절되어야 하는데 성공했습니다.");
	}

	private static void await(CountDownLatch latch) {
		try {
			if (!latch.await(WAIT.toSeconds(), TimeUnit.SECONDS)) {
				throw new IllegalStateException("기다리는 신호가 오지 않았습니다.");
			}
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new IllegalStateException(e);
		}
	}

	private static MarkChillsRequest request(MarkChillsRequest.Item... items) {
		return new MarkChillsRequest(List.of(items));
	}

	private static MarkChillsRequest.Item item(String key, int positionMs) {
		return new MarkChillsRequest.Item(key, positionMs, Instant.parse("2026-12-01T00:00:00Z"));
	}
}
