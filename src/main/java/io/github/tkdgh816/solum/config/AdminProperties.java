package io.github.tkdgh816.solum.config;

import java.util.Set;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** 운영자로 다룰 회원의 ID입니다. */
@ConfigurationProperties("solum.admin")
public record AdminProperties(@DefaultValue Set<Long> memberIds) {
}
