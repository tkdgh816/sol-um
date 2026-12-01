package io.github.tkdgh816.solum.domain.member;

import java.io.Serializable;

/** 로그인 서비스와 그 서비스의 계정 식별자입니다. 이 조합 하나가 회원 한 명입니다. */
public record LoginAccount(String provider, String userId) implements Serializable {
}
