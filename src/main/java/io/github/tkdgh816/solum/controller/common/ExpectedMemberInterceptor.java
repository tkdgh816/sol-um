package io.github.tkdgh816.solum.controller.common;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import io.github.tkdgh816.solum.domain.common.ConflictException;

/** 화면을 연 뒤 다른 탭에서 다른 회원으로 로그인했다면, 그 회원의 기록으로 저장하지 않습니다. */
@Component
public class ExpectedMemberInterceptor implements HandlerInterceptor {

	@Override
	public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
		String expected = request.getHeader("X-Solum-Member");
		if (expected != null && request.getUserPrincipal() != null
				&& !expected.equals(request.getUserPrincipal().getName())) {
			throw new ConflictException("MEMBER_CHANGED", "다른 회원으로 로그인되어 있어요.");
		}
		return true;
	}
}
