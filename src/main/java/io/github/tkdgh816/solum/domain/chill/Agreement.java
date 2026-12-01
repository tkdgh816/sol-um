package io.github.tkdgh816.solum.domain.chill;

import java.time.Instant;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** 회원이 감상 한 편에 표시한 ‘나도’입니다. */
@Entity
@Table(name = "impression_agreements")
public class Agreement {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	private Impression impression;
	private long memberId;
	private Instant createdAt;

	protected Agreement() {
	}

	Agreement(Impression impression, long memberId, Instant createdAt) {
		this.impression = impression;
		this.memberId = memberId;
		this.createdAt = createdAt;
	}

	boolean isBy(long memberId) {
		return this.memberId == memberId;
	}
}
