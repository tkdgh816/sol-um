package io.github.tkdgh816.solum.domain.chill;

import io.github.tkdgh816.solum.domain.common.RuleViolation;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

@Entity
@Table(name = "chills")
public class Chill {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;
	private String clientKey;
	private long memberId;
	private long albumTrackId;
	private int positionMs;
	private Instant markedAt;

	@OneToMany(mappedBy = "chill", cascade = CascadeType.ALL, orphanRemoval = true)
	@OrderBy("id")
	private List<ChillPoint> points = new ArrayList<>();

	@OneToMany(mappedBy = "chill", cascade = CascadeType.ALL, orphanRemoval = true)
	@OrderBy("id")
	private List<Impression> impressions = new ArrayList<>();

	protected Chill() {
	}

	public Chill(String clientKey, long memberId, long albumTrackId, int positionMs, Instant markedAt) {
		this.clientKey = clientKey;
		this.memberId = memberId;
		this.albumTrackId = albumTrackId;
		this.positionMs = positionMs;
		this.markedAt = markedAt;
	}

	/** 이미 고른 포인트는 그대로 둡니다. */
	public void addPoint(Sentiment sentiment, MusicElement element) {
		if (points.stream().noneMatch(p -> p.is(sentiment, element))) {
			points.add(new ChillPoint(this, sentiment, element));
		}
	}

	public void removePoint(long pointId) {
		ChillPoint point = points.stream().filter(p -> p.getId() == pointId).findFirst().orElse(null);
		if (point == null) {
			return;
		}
		if (impressions.stream().anyMatch(i -> i.getPoints().contains(point))) {
			throw new RuleViolation("감상에 연결된 포인트는 바꿀 수 없어요.");
		}
		points.remove(point);
	}

	public void addImpression(ImpressionBody body, Collection<Long> pointIds, Instant now) {
		Set<Long> wanted = Set.copyOf(pointIds);
		if (wanted.isEmpty()) {
			throw new RuleViolation("포인트를 하나 이상 골라 주세요.");
		}
		List<ChillPoint> linked = points.stream().filter(p -> wanted.contains(p.getId())).toList();
		if (linked.size() != wanted.size()) {
			throw new RuleViolation("이 소름의 포인트만 고를 수 있어요.");
		}
		impressions.add(new Impression(this, body, linked, now));
	}

	public void removeImpression(Impression impression) {
		impressions.remove(impression);
	}

	public boolean isOwnedBy(long memberId) {
		return this.memberId == memberId;
	}

	public long getMemberId() {
		return memberId;
	}

	public long getAlbumTrackId() {
		return albumTrackId;
	}

	public Long getId() {
		return id;
	}

	public String getClientKey() {
		return clientKey;
	}

	public int getPositionMs() {
		return positionMs;
	}

	public Instant getMarkedAt() {
		return markedAt;
	}

	public List<ChillPoint> getPoints() {
		return points;
	}

	public List<Impression> getImpressions() {
		return impressions;
	}
}
