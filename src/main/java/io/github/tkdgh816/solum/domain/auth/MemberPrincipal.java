package io.github.tkdgh816.solum.domain.auth;

import java.io.Serializable;
import java.security.Principal;

public record MemberPrincipal(long id) implements Principal, Serializable {

	@Override
	public String getName() {
		return Long.toString(id);
	}
}
