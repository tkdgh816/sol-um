package io.github.tkdgh816.solum.domain.catalog;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** 수록곡이 실린 음반입니다. 애플리케이션은 읽기만 하며, db/load-catalog.sql로 적재합니다. */
@Entity
@Table(name = "albums")
public class Album {

	@Id
	private Long id;
	private String title;
	private String titleKey;
	private String artistLabel;
	@Column(columnDefinition = "TEXT")
	private String searchText;
	private String releaseDate;
	private int trackCount;
	private String coverVideoId;

	protected Album() {
	}

	public Long getId() {
		return id;
	}

	public String getTitle() {
		return title;
	}

	public String getArtistLabel() {
		return artistLabel;
	}

	public String getReleaseDate() {
		return releaseDate;
	}

	public int getTrackCount() {
		return trackCount;
	}

	public String getCoverVideoId() {
		return coverVideoId;
	}
}
