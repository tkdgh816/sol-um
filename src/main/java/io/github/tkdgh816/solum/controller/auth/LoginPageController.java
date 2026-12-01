package io.github.tkdgh816.solum.controller.auth;

import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import io.github.tkdgh816.solum.security.LoginTickets;

/** 로그인 화면입니다. 로그인 상태는 서버가 아니라 화면의 스크립트가 토큰으로 확인합니다. */
@Controller
public class LoginPageController {

	public record Provider(String id, String name) {
	}

	private final List<Provider> providers = new ArrayList<>();

	public LoginPageController(ObjectProvider<ClientRegistrationRepository> registrations) {
		if (registrations.getIfAvailable() instanceof Iterable<?> all) {
			for (Object each : all) {
				ClientRegistration r = (ClientRegistration) each;
				providers.add(new Provider(r.getRegistrationId(),
						"google".equals(r.getRegistrationId()) ? "구글" : r.getClientName()));
			}
		}
	}

	@GetMapping("/login")
	public String login(@RequestParam(required = false) String failed, Model model) {
		model.addAttribute("providers", providers);
		model.addAttribute("failed", failed != null);
		return "login";
	}

	@GetMapping(LoginTickets.DONE_PAGE)
	public String done() {
		return "login-done";
	}

	@GetMapping("/nickname")
	public String nickname() {
		return "nickname";
	}
}
