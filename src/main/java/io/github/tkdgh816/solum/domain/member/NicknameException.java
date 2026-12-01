package io.github.tkdgh816.solum.domain.member;

import io.github.tkdgh816.solum.domain.common.RuleViolation;

public class NicknameException extends RuleViolation {

	public NicknameException(String message) {
		super(message);
	}
}
