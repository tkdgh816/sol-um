package io.github.tkdgh816.solum.domain.common;

/** 사용자에게 그대로 보여 줄 수 있는 규칙 위반입니다. */
public class RuleViolation extends RuntimeException {

	public RuleViolation(String message) {
		super(message);
	}
}
