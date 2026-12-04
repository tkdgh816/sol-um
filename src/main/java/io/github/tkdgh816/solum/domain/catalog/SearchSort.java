package io.github.tkdgh816.solum.domain.catalog;

/** 곡 찾기 결과의 순서입니다. 소름이 같으면 이름순입니다. */
public enum SearchSort {

	CHILLS("chills"), NAME("name");

	private final String param;

	SearchSort(String param) {
		this.param = param;
	}

	public String param() {
		return param;
	}

	/** 모르는 값은 소름순으로 봅니다. */
	public static SearchSort of(String param) {
		return NAME.param.equals(param) ? NAME : CHILLS;
	}
}
