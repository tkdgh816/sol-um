package io.github.tkdgh816.solum.domain.catalog;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** 특정 앨범에 실린 곡 하나입니다. 애플리케이션은 읽기만 하며, db/load-catalog.sql로 적재합니다. */
@Entity
@Table(name = "album_tracks")
public class AlbumTrack {

	@Id
	private Long id;
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	private Album album;
	private String title;
	private String titleKey;
	private String artistCredit;
	@Column(columnDefinition = "TEXT")
	private String searchText;
	private String releaseDate;
	private String youtubeVideoId;

	protected AlbumTrack() {
	}

	public Long getId() {
		return id;
	}

	public Album getAlbum() {
		return album;
	}

	public String getTitle() {
		return title;
	}

	public String getArtistCredit() {
		return artistCredit;
	}

	public String getReleaseDate() {
		return releaseDate;
	}

	public String getYoutubeVideoId() {
		return youtubeVideoId;
	}
}
