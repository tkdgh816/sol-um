package io.github.tkdgh816.solum.dto.response;

import java.util.Map;

import io.github.tkdgh816.solum.domain.chill.ReportReason;

/** 운영자가 검토할 감상 한 편입니다. openReports는 아직 검토하지 않은 신고의 사유별 건수입니다. */
public record ReviewResponse(long impressionId, long trackId, int positionMs, long memberId, String nickname,
		String body, boolean hidden, Map<ReportReason, Long> openReports) {
}
