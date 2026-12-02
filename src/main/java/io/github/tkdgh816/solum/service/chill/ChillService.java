package io.github.tkdgh816.solum.service.chill;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import io.github.tkdgh816.solum.domain.chill.Chill;
import io.github.tkdgh816.solum.domain.chill.Impression;
import io.github.tkdgh816.solum.domain.chill.ImpressionBody;
import io.github.tkdgh816.solum.domain.chill.MyTrackRecord;
import io.github.tkdgh816.solum.domain.chill.RecentImpression;
import io.github.tkdgh816.solum.domain.chill.RecentTrackPicker;
import io.github.tkdgh816.solum.domain.common.NotFoundException;
import io.github.tkdgh816.solum.dto.request.AddPointsRequest;
import io.github.tkdgh816.solum.dto.request.AgreeRequest;
import io.github.tkdgh816.solum.dto.request.MarkChillsRequest;
import io.github.tkdgh816.solum.dto.request.ReportRequest;
import io.github.tkdgh816.solum.dto.request.RewriteImpressionRequest;
import io.github.tkdgh816.solum.dto.request.WriteImpressionRequest;
import io.github.tkdgh816.solum.dto.response.AgreementResponse;
import io.github.tkdgh816.solum.dto.response.ChillResponse;
import io.github.tkdgh816.solum.dto.response.MyTrackResponse;
import io.github.tkdgh816.solum.dto.response.TrackResponse;
import io.github.tkdgh816.solum.repository.chill.ChillRepository;
import io.github.tkdgh816.solum.repository.chill.ImpressionRepository;
import io.github.tkdgh816.solum.service.catalog.CatalogService;

@Service
public class ChillService {

	private static final int RECENT_TRACKS = 10;
	private static final int RECENT_TRACKS_PER_MEMBER = 3;
	private static final int RECENT_PAGE_SIZE = 50;
	/** 한 회원의 감상이 길게 이어져도 살펴보는 양을 제한합니다. */
	private static final int RECENT_PAGES = 20;

	private final ChillRepository chills;
	private final ImpressionRepository impressions;
	private final CatalogService catalog;
	private final TransactionTemplate transaction;

	public ChillService(ChillRepository chills, ImpressionRepository impressions, CatalogService catalog,
			TransactionTemplate transaction) {
		this.chills = chills;
		this.impressions = impressions;
		this.catalog = catalog;
		this.transaction = transaction;
	}

	@Transactional(readOnly = true)
	public List<ChillResponse> mine(long memberId, long trackId) {
		return chills.findByMemberIdAndAlbumTrackIdOrderByPositionMsAscMarkedAtAscIdAsc(memberId, trackId).stream()
				.map(ChillResponse::from).toList();
	}

	/**
	 * 같은 key를 다시 보내면 처음 저장한 소름을 그대로 둡니다. 다른 회원의 기록에 이미 추가된 key와, 같은 초에 이미 내 소름이 있는
	 * 소름은 건너뜁니다. 한 건의 충돌이 나머지를 되돌리지 않도록 전체를 한 트랜잭션으로 묶지 않고 건마다 저장합니다.
	 */
	public List<ChillResponse> mark(long memberId, long trackId, MarkChillsRequest request) {
		catalog.requireTrack(trackId);
		Instant now = Instant.now();
		for (MarkChillsRequest.Item item : request.chills()) {
			int positionMs = Chill.toSecond(item.positionMs());
			if (chills.existsByClientKey(item.key()) || taken(memberId, trackId, positionMs)) {
				continue;
			}
			Instant markedAt = item.markedAt().isAfter(now) ? now : item.markedAt();
			try {
				chills.saveAndFlush(new Chill(item.key(), memberId, trackId, positionMs, markedAt));
			} catch (DataIntegrityViolationException e) {
				if (!chills.existsByClientKey(item.key()) && !taken(memberId, trackId, positionMs)) {
					throw e;
				}
			}
		}
		return transaction.execute(status -> mine(memberId, trackId));
	}

	private boolean taken(long memberId, long trackId, int positionMs) {
		return chills.existsByMemberIdAndAlbumTrackIdAndPositionMs(memberId, trackId, positionMs);
	}

	@Transactional
	public void delete(long memberId, long chillId) {
		chills.delete(lockOwned(memberId, chillId));
	}

	@Transactional
	public ChillResponse addPoints(long memberId, long chillId, AddPointsRequest request) {
		Chill chill = lockOwned(memberId, chillId);
		request.points().forEach(p -> chill.addPoint(p.sentiment(), p.element()));
		return saved(chill);
	}

	@Transactional
	public ChillResponse removePoint(long memberId, long chillId, long pointId) {
		Chill chill = lockOwned(memberId, chillId);
		chill.removePoint(pointId);
		return saved(chill);
	}

	@Transactional
	public ChillResponse write(long memberId, long chillId, WriteImpressionRequest request) {
		Chill chill = lockOwned(memberId, chillId);
		chill.addImpression(new ImpressionBody(request.body()), Instant.now());
		return saved(chill);
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public ChillResponse rewrite(long memberId, long impressionId, RewriteImpressionRequest request) {
		Chill chill = lockOwnedByImpression(memberId, impressionId);
		impression(chill, impressionId).rewrite(new ImpressionBody(request.body()), request.version());
		return saved(chill);
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public ChillResponse deleteImpression(long memberId, long impressionId) {
		Chill chill = lockOwnedByImpression(memberId, impressionId);
		chill.removeImpression(impression(chill, impressionId));
		return saved(chill);
	}

	/** 감상 수정과 같은 잠금을 써서, 먼저 처리된 쪽을 기준으로 합니다. */
	@Transactional(isolation = Isolation.READ_COMMITTED)
	public AgreementResponse agree(long memberId, long impressionId, AgreeRequest request) {
		Impression impression = lockImpression(impressionId);
		impression.agree(memberId, request.version(), Instant.now());
		return new AgreementResponse(impression.getAgreementCount(), true);
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public AgreementResponse cancelAgreement(long memberId, long impressionId) {
		Impression impression = lockImpression(impressionId);
		impression.cancelAgreement(memberId);
		return new AgreementResponse(impression.getAgreementCount(), false);
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	public void report(long memberId, long impressionId, ReportRequest request) {
		lockImpression(impressionId).report(memberId, request.reason(), Instant.now());
	}

	/** 내가 소름을 남긴 수록곡입니다. 마지막으로 소름을 남긴 수록곡이 먼저 옵니다. */
	@Transactional(readOnly = true)
	public List<MyTrackResponse> myTracks(long memberId) {
		List<MyTrackRecord> records = chills.findTracksByMember(memberId);
		Map<Long, TrackResponse> tracks = catalog.tracks(records.stream().map(MyTrackRecord::trackId).toList());
		return records.stream()
				.map(r -> new MyTrackResponse(tracks.get(r.trackId()), r.chillCount(), r.lastMarkedAt())).toList();
	}

	/** 첫 화면에 보여 줄, 감상이 최근 남겨진 수록곡입니다. */
	@Transactional(readOnly = true)
	public List<TrackResponse> recentTracks() {
		RecentTrackPicker picker = new RecentTrackPicker(RECENT_TRACKS, RECENT_TRACKS_PER_MEMBER);
		for (int page = 0; page < RECENT_PAGES && !picker.isFull(); page++) {
			List<RecentImpression> recent = impressions.findRecent(PageRequest.of(page, RECENT_PAGE_SIZE));
			recent.forEach(picker::offer);
			if (recent.size() < RECENT_PAGE_SIZE) {
				break;
			}
		}
		Map<Long, TrackResponse> tracks = catalog.tracks(picker.tracks());
		return picker.tracks().stream().map(tracks::get).toList();
	}

	/**
	 * 감상의 소름을 찾는 조회가 잠금보다 먼저 나갑니다. REPEATABLE READ에서는 이 조회가 스냅샷을 정해, 잠금을 기다리는 동안
	 * 커밋된 수정이나 공감을 보지 못합니다. 그래서 감상 ID로 잠그는 메서드는 READ COMMITTED로 실행해 잠금을 얻은 뒤의 상태를 읽습니다.
	 */
	private Impression lockImpression(long impressionId) {
		long chillId = impressions.findChillIdById(impressionId).orElseThrow(NotFoundException::new);
		return impression(chills.findForUpdate(chillId).orElseThrow(NotFoundException::new), impressionId);
	}

	/** 포인트와 감상을 함께 바꾸므로 소름 한 건을 잠급니다. 다른 회원의 소름이면 없는 것과 같게 다룹니다. */
	private Chill lockOwned(long memberId, long chillId) {
		return chills.findOwnedForUpdate(chillId, memberId).orElseThrow(NotFoundException::new);
	}

	private Chill lockOwnedByImpression(long memberId, long impressionId) {
		return lockOwned(memberId, impressions.findChillIdById(impressionId).orElseThrow(NotFoundException::new));
	}

	private static Impression impression(Chill chill, long impressionId) {
		return chill.getImpressions().stream().filter(i -> i.getId() == impressionId).findFirst()
				.orElseThrow(NotFoundException::new);
	}

	/** 새 포인트와 감상의 ID가 응답에 들어가도록 먼저 반영합니다. */
	private ChillResponse saved(Chill chill) {
		chills.flush();
		return ChillResponse.from(chill);
	}
}
