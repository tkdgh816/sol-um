package io.github.tkdgh816.solum.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties("solum.auth")
public record AuthProperties(String jwtSecret, @DefaultValue("15m") Duration accessTtl,
		@DefaultValue("14d") Duration refreshTtl, @DefaultValue("10m") Duration loginTtl,
		@DefaultValue("true") boolean secureCookies) {
}
