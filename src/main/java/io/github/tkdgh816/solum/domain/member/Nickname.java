package io.github.tkdgh816.solum.domain.member;

import java.util.Locale;
import java.util.regex.Pattern;

/** 한글·영문·숫자 2~20자. 영문 대소문자만 다르면 같은 닉네임입니다. */
public record Nickname(String value) {

	private static final Pattern FORMAT = Pattern.compile("[가-힣a-zA-Z0-9]{2,20}");

	public Nickname {
		if (value == null || !FORMAT.matcher(value).matches()) {
			throw new NicknameException("닉네임은 한글·영문·숫자 2~20자로 정해 주세요.");
		}
	}

	public String key() {
		return value.toLowerCase(Locale.ROOT);
	}
}
