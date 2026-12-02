package io.github.tkdgh816.solum.domain.chill;

import io.github.tkdgh816.solum.domain.common.RuleViolation;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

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

	/** 재생 시점은 초 단위로 내려 기록합니다. 소름 지점부터 들을 때 바로 앞의 흐름부터 듣게 됩니다. */
	public Chill(String clientKey, long memberId, long albumTrackId, int positionMs, Instant markedAt) {
		this.clientKey = clientKey;
		this.memberId = memberId;
		this.albumTrackId = albumTrackId;
		this.positionMs = toSecond(positionMs);
		this.markedAt = markedAt;
	}

	public static int toSecond(int positionMs) {
		return positionMs - positionMs % 1000;
	}

	/** 이미 고른 포인트는 그대로 둡니다. 포인트를 더하는 것은 맥락을 덧붙일 뿐이므로 공감과 관계없이 됩니다. */
	public void addPoint(Sentiment sentiment, MusicElement element) {
		if (points.stream().noneMatch(p -> p.is(sentiment, element))) {
			points.add(new ChillPoint(this, sentiment, element));
		}
	}

	/** 감상은 소름의 포인트 전체에 관한 글이므로, 공감한 사람이 읽은 맥락이 바뀌지 않게 합니다. */
	public void removePoint(long pointId) {
		ChillPoint point = points.stream().filter(p -> p.getId() == pointId).findFirst().orElse(null);
		if (point == null) {
			return;
		}
		Impression impression = getImpression();
		if (impression != null && impression.getAgreementCount() > 0) {
			throw new RuleViolation("공감을 받은 감상이 있는 소름의 포인트는 지울 수 없어요.");
		}
		if (impression != null && points.size() == 1) {
			throw new RuleViolation("감상이 있는 소름에는 포인트가 하나 이상 있어야 해요.");
		}
		points.remove(point);
	}

	/** 감상은 소름당 한 편이며 그 소름의 포인트 전체에 관한 글입니다. */
	public void addImpression(ImpressionBody body, Instant now) {
		if (points.isEmpty()) {
			throw new RuleViolation("포인트를 하나 이상 고른 뒤 감상을 쓸 수 있어요.");
		}
		if (!impressions.isEmpty()) {
			throw new RuleViolation("이 소름에는 이미 감상이 있어요.");
		}
		impressions.add(new Impression(this, body, now));
	}

	/** 없으면 null입니다. */
	public Impression getImpression() {
		return impressions.isEmpty() ? null : impressions.getFirst();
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
