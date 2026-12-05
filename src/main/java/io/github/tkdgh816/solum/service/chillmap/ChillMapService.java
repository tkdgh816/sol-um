package io.github.tkdgh816.solum.service.chillmap;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import io.github.tkdgh816.solum.domain.chill.Chill;
import io.github.tkdgh816.solum.domain.chill.Point;
import io.github.tkdgh816.solum.domain.chill.Sentiment;
import io.github.tkdgh816.solum.domain.chillmap.AgreementCount;
import io.github.tkdgh816.solum.domain.chillmap.ImpressionPointRecord;
import io.github.tkdgh816.solum.domain.chillmap.ImpressionRecord;
import io.github.tkdgh816.solum.domain.chillmap.MapFilter;
import io.github.tkdgh816.solum.domain.chillmap.PointRecord;
import io.github.tkdgh816.solum.domain.chillmap.SegmentGrouper;
import io.github.tkdgh816.solum.domain.chillmap.SegmentGrouper.Mark;
import io.github.tkdgh816.solum.domain.chillmap.SegmentGrouper.Result;
import io.github.tkdgh816.solum.domain.chillmap.SegmentGrouper.Segment;
import io.github.tkdgh816.solum.domain.chillmap.TrackCount;
import io.github.tkdgh816.solum.domain.common.NotFoundException;
import io.github.tkdgh816.solum.dto.response.MapImpressionResponse;
import io.github.tkdgh816.solum.dto.response.MapResponse;
import io.github.tkdgh816.solum.dto.response.MapResponse.Ranked;
import io.github.tkdgh816.solum.dto.response.MomentResponse;
import io.github.tkdgh816.solum.dto.response.RecommendationResponse;
import io.github.tkdgh816.solum.dto.response.SharedChillResponse;
import io.github.tkdgh816.solum.dto.response.TrackResponse;
import io.github.tkdgh816.solum.repository.chill.ChillPointRepository;
import io.github.tkdgh816.solum.repository.chill.ChillRepository;
import io.github.tkdgh816.solum.repository.chill.ImpressionRepository;
import io.github.tkdgh816.solum.service.catalog.CatalogService;

/** viewerId는 보는 회원이며, 로그인하지 않았으면 null입니다. */
@Service
public class ChillMapService {

	private static final int RECOMMENDATIONS = 10;

	private final ChillRepository chills;
	private final CatalogService catalog;
	private final ChillPointRepository points;
	private final ImpressionRepository impressions;

	public ChillMapService(ChillRepository chills, ChillPointRepository points, ImpressionRepository impressions,
			CatalogService catalog) {
		this.chills = chills;
		this.catalog = catalog;
		this.points = points;
		this.impressions = impressions;
	}

	/** 여러 번에 나눠 읽으므로 같은 시점의 기록을 보게 합니다. 포인트 없는 소름은 조회되지 않습니다. */
	@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
	public MapResponse map(long trackId, MapFilter filter, Long viewerId) {
		Map<Long, List<PointRecord>> pointsByChill = pointsByChill(trackId);
		Result grouped = SegmentGrouper.group(marks(pointsByChill, filter));
		if (grouped.segments().isEmpty()) {
			return MapResponse.from(grouped, pointsByChill, List.of(), Map.of());
		}
		Map<Long, Long> agreements = agreements(trackId);
		List<Ranked> ranked = ranked(impressions.findPointRecords(trackId), filter, agreements);
		Set<Long> previewIds = MapResponse.previewIds(grouped, ranked);
		Map<Long, MapImpressionResponse> previews = previewIds.isEmpty() ? Map.of()
				: responses(trackId, impressions.findRecordsByIds(previewIds), agreements, viewerId).stream()
						.collect(Collectors.toMap(MapImpressionResponse::id, Function.identity()));
		return MapResponse.from(grouped, pointsByChill, ranked, previews);
	}

	/**
	 * 첫 화면의 ‘지금 소름이 모인 순간’입니다. 수록곡마다 참여자가 가장 많은 구간 하나를 고릅니다. 같으면 이른 구간이며, 감상실이 처음
	 * 보여 주는 구간과 같은 규칙입니다. 구간이 없는 수록곡은 뺍니다. 수록곡마다 지도를 한 번씩 만들므로 몇 곡만 넘겨야 합니다.
	 */
	@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
	public List<MomentResponse> moments(List<TrackResponse> tracks) {
		MapFilter all = new MapFilter(null, null);
		List<MomentResponse> moments = new ArrayList<>();
		for (TrackResponse track : tracks) {
			map(track.id(), all, null).segments().stream()
					.min(Comparator.comparingInt(MapResponse.Segment::participants).reversed()
							.thenComparingInt(MapResponse.Segment::startMs))
					.ifPresent(s -> moments.add(new MomentResponse(track, s.startMs(), s.participants(),
							s.preview().isEmpty() ? null : s.preview().getFirst())));
		}
		return moments;
	}

	/**
	 * 필터에 맞는 감상을 {@link MapImpressionResponse#from}과 같은 순서(공감 수가 많은 순, 같으면 재생 시점·작성 순)로 줄 세웁니다.
	 * 지도는 구간마다 몇 편만 미리 보여 주므로, 본문은 고른 감상만 따로 읽습니다.
	 */
	private static List<Ranked> ranked(List<ImpressionPointRecord> records, MapFilter filter,
			Map<Long, Long> agreements) {
		Set<Long> matching = records.stream().filter(r -> filter.matches(r.point())).map(ImpressionPointRecord::id)
				.collect(Collectors.toSet());
		Map<Long, Ranked> inOrder = new LinkedHashMap<>();
		records.stream().filter(r -> matching.contains(r.id()))
				.forEach(r -> inOrder.putIfAbsent(r.id(), new Ranked(r.id(), r.positionMs())));
		List<Ranked> ranked = new ArrayList<>(inOrder.values());
		ranked.sort(Comparator.comparingLong((Ranked r) -> agreements.getOrDefault(r.id(), 0L)).reversed());
		return ranked;
	}

	/** 필터에 맞는 감상을 공감순으로 돌려줍니다. 여러 포인트에 연결된 감상도 한 편입니다. */
	@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
	public List<MapImpressionResponse> impressions(long trackId, MapFilter filter, int fromMs, int toMs,
			Long viewerId) {
		List<ImpressionRecord> records = impressions.findRecords(trackId, fromMs, toMs);
		Set<Long> matching = records.stream().filter(r -> filter.matches(r.point())).map(ImpressionRecord::id)
				.collect(Collectors.toSet());
		return responses(trackId, records.stream().filter(r -> matching.contains(r.id())).toList(), viewerId);
	}

	/**
	 * 구간의 참여자들이 ‘좋음’을 남긴 다른 수록곡입니다. 보는 회원은 참여자에서 빼고, 이미 포인트를 남긴 수록곡도 뺍니다. 구간은 현재
	 * 필터로 다시 묶어, 고를 때의 대표 시점이 들어 있는 구간을 씁니다. 그런 구간이 없으면 찾을 수 없습니다.
	 */
	@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
	public RecommendationResponse recommendations(long trackId, MapFilter filter, int representativeMs,
			long viewerId) {
		Result grouped = SegmentGrouper.group(marks(pointsByChill(trackId), filter));
		Segment segment = grouped.segments().stream()
				.filter(s -> s.startMs() <= representativeMs && representativeMs <= s.endMs()).findFirst()
				.orElseThrow(NotFoundException::new);
		Set<Long> participants = segment.marks().stream().map(Mark::memberId).filter(id -> id != viewerId)
				.collect(Collectors.toSet());
		List<TrackCount> counts = participants.isEmpty() ? List.of()
				: points.findTracksPointedBy(participants, Sentiment.POSITIVE, trackId, viewerId,
						PageRequest.of(0, RECOMMENDATIONS));
		Map<Long, TrackResponse> tracks = catalog.tracks(counts.stream().map(TrackCount::trackId).toList());
		return new RecommendationResponse(segment.startMs(), segment.endMs(), counts.stream()
				.map(c -> new RecommendationResponse.Item(tracks.get(c.trackId()), c.participants())).toList());
	}

	private Map<Long, List<PointRecord>> pointsByChill(long trackId) {
		return points.findRecordsByTrack(trackId).stream().collect(Collectors.groupingBy(PointRecord::chillId));
	}

	/** 필터에 맞는 포인트가 있는 소름만 고릅니다. */
	private static List<Mark> marks(Map<Long, List<PointRecord>> pointsByChill, MapFilter filter) {
		return pointsByChill.values().stream().filter(all -> all.stream().anyMatch(p -> filter.matches(p.point())))
				.map(List::getFirst).map(p -> new Mark(p.chillId(), p.memberId(), p.positionMs())).toList();
	}

	/** 소름 링크로 연 소름입니다. 삭제되었거나 다른 수록곡의 소름이면 찾을 수 없습니다. */
	@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
	public SharedChillResponse shared(long trackId, String chillKey, Long viewerId) {
		Chill chill = chills.findByClientKeyAndAlbumTrackId(chillKey, trackId).orElseThrow(NotFoundException::new);
		List<Point> chillPoints = chill.getPoints().stream()
				.map(p -> new Point(p.getSentiment(), p.getMusicElement())).toList();
		return new SharedChillResponse(chill.getPositionMs(), chillPoints,
				responses(trackId, impressions.findRecordsByChill(chill.getId()), viewerId));
	}

	private List<MapImpressionResponse> responses(long trackId, List<ImpressionRecord> records, Long viewerId) {
		return records.isEmpty() ? List.of() : responses(trackId, records, agreements(trackId), viewerId);
	}

	private Map<Long, Long> agreements(long trackId) {
		return impressions.countAgreements(trackId).stream()
				.collect(Collectors.toMap(AgreementCount::impressionId, AgreementCount::count));
	}

	private List<MapImpressionResponse> responses(long trackId, List<ImpressionRecord> records,
			Map<Long, Long> agreements, Long viewerId) {
		Set<Long> agreedIds = viewerId == null ? Set.of() : Set.copyOf(impressions.findAgreedIds(trackId, viewerId));
		return MapImpressionResponse.from(records, agreements, agreedIds, viewerId);
	}
}
