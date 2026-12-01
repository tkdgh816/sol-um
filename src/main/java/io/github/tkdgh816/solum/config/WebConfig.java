package io.github.tkdgh816.solum.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import io.github.tkdgh816.solum.controller.common.ExpectedMemberInterceptor;

@Configuration
public class WebConfig implements WebMvcConfigurer {

	private final ExpectedMemberInterceptor expectedMember;

	public WebConfig(ExpectedMemberInterceptor expectedMember) {
		this.expectedMember = expectedMember;
	}

	@Override
	public void addInterceptors(InterceptorRegistry registry) {
		registry.addInterceptor(expectedMember).addPathPatterns("/api/**");
	}
}
