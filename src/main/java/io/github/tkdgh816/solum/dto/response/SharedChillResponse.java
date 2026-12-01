package io.github.tkdgh816.solum.dto.response;

import java.util.List;

import io.github.tkdgh816.solum.domain.chill.Point;

/** 공유한 소름 한 건입니다. 작성자의 닉네임은 감상이 있을 때 그 감상에만 들어 있습니다. */
public record SharedChillResponse(int positionMs, List<Point> points, List<MapImpressionResponse> impressions) {
}
