package io.github.tkdgh816.solum.domain.chill;

import java.time.Instant;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** 회원이 감상 한 편을 운영자에게 알린 기록입니다. 운영자가 검토를 마치면 resolved가 됩니다. */
@Entity
@Table(name = "impression_reports")
public class ImpressionReport {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	private Impression impression;
	private long memberId;

	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.VARCHAR)
	private ReportReason reason;
	private boolean resolved;
	private Instant createdAt;

	protected ImpressionReport() {
	}

	ImpressionReport(Impression impression, long memberId, ReportReason reason, Instant createdAt) {
		this.impression = impression;
		this.memberId = memberId;
		this.reason = reason;
		this.createdAt = createdAt;
	}

	boolean isBy(long memberId) {
		return this.memberId == memberId;
	}

	void resolve() {
		resolved = true;
	}

	boolean isOpen() {
		return !resolved;
	}

	ReportReason getReason() {
		return reason;
	}
}
