package io.github.tkdgh816.solum.domain.chill;

import io.github.tkdgh816.solum.domain.common.ConflictException;
import io.github.tkdgh816.solum.domain.common.NotFoundException;
import io.github.tkdgh816.solum.domain.common.RuleViolation;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

@Entity
@Table(name = "impressions")
public class Impression {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	private Chill chill;

	@Column(columnDefinition = "TEXT")
	private String body;
	private int bodyVersion;
	private Instant createdAt;
	private boolean hidden;

	@ManyToMany
	@JoinTable(name = "impression_points", joinColumns = @JoinColumn(name = "impression_id"),
			inverseJoinColumns = @JoinColumn(name = "chill_point_id"))
	private List<ChillPoint> points = new ArrayList<>();

	@OneToMany(mappedBy = "impression", cascade = CascadeType.ALL, orphanRemoval = true)
	private List<Agreement> agreements = new ArrayList<>();

	@OneToMany(mappedBy = "impression", cascade = CascadeType.ALL, orphanRemoval = true)
	private List<ImpressionReport> reports = new ArrayList<>();

	protected Impression() {
	}

	public Impression(Chill chill, ImpressionBody body, List<ChillPoint> points, Instant createdAt) {
		this.chill = chill;
		this.body = body.value();
		this.bodyVersion = 1;
		this.points = new ArrayList<>(points);
		this.createdAt = createdAt;
	}

	/** 공감한 사람이 읽은 글이 바뀌지 않도록, 공감이 있는 동안에는 고칠 수 없습니다. */
	public void rewrite(ImpressionBody body, int readVersion) {
		if (hidden) {
			throw new RuleViolation("운영자가 숨긴 감상이에요. 삭제만 할 수 있어요.");
		}
		if (!agreements.isEmpty()) {
			throw new RuleViolation("공감을 받은 감상은 수정할 수 없어요.");
		}
		if (readVersion != bodyVersion) {
			throw new ConflictException("IMPRESSION_CHANGED", "다른 곳에서 감상을 수정했어요. 새 글을 확인해 주세요.");
		}
		if (!this.body.equals(body.value())) {
			this.body = body.value();
			bodyVersion++;
		}
	}

	/** 읽은 뒤 글이 바뀌었으면 반영하지 않습니다. 이미 공감했으면 그대로 둡니다. */
	public void agree(long memberId, int readVersion, Instant now) {
		requireVisible();
		if (readVersion != bodyVersion) {
			throw new ConflictException("IMPRESSION_CHANGED", "감상이 수정됐어요. 다시 읽고 ‘나도’를 눌러 주세요.");
		}
		if (!isAgreedBy(memberId)) {
			agreements.add(new Agreement(this, memberId, now));
		}
	}

	public void cancelAgreement(long memberId) {
		requireVisible();
		agreements.removeIf(a -> a.isBy(memberId));
	}

	/** 같은 감상은 회원당 한 번만, 다른 회원의 감상만 신고할 수 있습니다. */
	public void report(long memberId, ReportReason reason, Instant now) {
		requireVisible();
		if (chill.isOwnedBy(memberId)) {
			throw new RuleViolation("자신의 감상은 신고할 수 없어요.");
		}
		if (reports.stream().anyMatch(r -> r.isBy(memberId))) {
			throw new ConflictException("ALREADY_REPORTED", "이미 신고한 감상이에요.");
		}
		reports.add(new ImpressionReport(this, memberId, reason, now));
	}

	/** 숨긴 감상은 작성자의 소름 목록을 제외한 모든 화면에서 빠집니다. 공감은 그대로 둡니다. */
	public void hide() {
		hidden = true;
		reports.forEach(ImpressionReport::resolve);
	}

	/** 신고를 검토했지만 숨기지 않습니다. 아직 신고하지 않은 회원이 신고하면 다시 검토합니다. */
	public void keep() {
		reports.forEach(ImpressionReport::resolve);
	}

	public void unhide() {
		hidden = false;
	}

	/** 아직 검토하지 않은 신고의 사유별 건수입니다. */
	public Map<ReportReason, Long> openReports() {
		return reports.stream().filter(ImpressionReport::isOpen)
				.collect(Collectors.groupingBy(ImpressionReport::getReason, TreeMap::new, Collectors.counting()));
	}

	public boolean isHidden() {
		return hidden;
	}

	public Chill getChill() {
		return chill;
	}

	/** 숨긴 감상은 삭제된 감상과 같게, 없는 것으로 다룹니다. */
	private void requireVisible() {
		if (hidden) {
			throw new NotFoundException();
		}
	}

	public boolean isAgreedBy(long memberId) {
		return agreements.stream().anyMatch(a -> a.isBy(memberId));
	}

	public int getAgreementCount() {
		return agreements.size();
	}

	public Long getId() {
		return id;
	}

	public String getBody() {
		return body;
	}

	public int getBodyVersion() {
		return bodyVersion;
	}

	public List<ChillPoint> getPoints() {
		return points;
	}
}
