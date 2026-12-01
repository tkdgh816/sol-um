package io.github.tkdgh816.solum.domain.chill;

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

@Entity
@Table(name = "chill_points")
public class ChillPoint {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	private Chill chill;

	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.VARCHAR)
	private Sentiment sentiment;

	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.VARCHAR)
	private MusicElement musicElement;

	protected ChillPoint() {
	}

	public ChillPoint(Chill chill, Sentiment sentiment, MusicElement musicElement) {
		this.chill = chill;
		this.sentiment = sentiment;
		this.musicElement = musicElement;
	}

	public boolean is(Sentiment sentiment, MusicElement element) {
		return this.sentiment == sentiment && this.musicElement == element;
	}

	public Long getId() {
		return id;
	}

	public Sentiment getSentiment() {
		return sentiment;
	}

	public MusicElement getMusicElement() {
		return musicElement;
	}
}
