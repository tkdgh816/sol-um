package io.github.tkdgh816.solum.domain.catalog;

import java.util.Arrays;
import java.util.Optional;

/** 곡 찾기 결과의 갈래입니다. path는 갈래별 화면의 주소입니다. */
public enum SearchKind {

	TRACKS("tracks", "수록곡"), ARTISTS("artists", "아티스트"), ALBUMS("albums", "앨범");

	private final String path;
	private final String label;

	SearchKind(String path, String label) {
		this.path = path;
		this.label = label;
	}

	public String path() {
		return path;
	}

	public String label() {
		return label;
	}

	public static Optional<SearchKind> of(String path) {
		return Arrays.stream(values()).filter(k -> k.path.equals(path)).findFirst();
	}
}
