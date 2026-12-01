package io.github.tkdgh816.solum.controller.common;

import java.io.IOException;
import java.util.Map;

import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import io.github.tkdgh816.solum.domain.common.ConflictException;
import io.github.tkdgh816.solum.domain.common.NotFoundException;
import io.github.tkdgh816.solum.domain.common.RuleViolation;

@RestControllerAdvice
public class ApiExceptionHandler {

	@ExceptionHandler
	@ResponseStatus(HttpStatus.UNPROCESSABLE_CONTENT)
	Map<String, String> rule(RuleViolation e) {
		return Map.of("code", "RULE", "message", e.getMessage());
	}

	@ExceptionHandler
	@ResponseStatus(HttpStatus.CONFLICT)
	Map<String, String> conflict(ConflictException e) {
		return Map.of("code", e.getCode(), "message", e.getMessage());
	}

	/** 화면 요청에는 오류 화면을, API 요청에는 상태만 돌려줍니다. */
	@ExceptionHandler
	void notFound(NotFoundException e, HttpServletResponse response) throws IOException {
		response.sendError(HttpStatus.NOT_FOUND.value());
	}
}
