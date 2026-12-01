package io.github.tkdgh816.solum.repository.chill;

import java.util.Collection;
import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import io.github.tkdgh816.solum.domain.chill.ChillPoint;
import io.github.tkdgh816.solum.domain.chill.Sentiment;
import io.github.tkdgh816.solum.domain.chillmap.PointRecord;
import io.github.tkdgh816.solum.domain.chillmap.TrackCount;

public interface ChillPointRepository extends JpaRepository<ChillPoint, Long> {

	@Query("""
			select new io.github.tkdgh816.solum.domain.chillmap.PointRecord(
				c.id, c.memberId, c.positionMs, p.sentiment, p.musicElement)
			from ChillPoint p join p.chill c
			where c.albumTrackId = :trackId
			""")
	List<PointRecord> findRecordsByTrack(long trackId);

	/**
	 * 주어진 회원들이 평가(sentiment)를 남긴 다른 수록곡을 회원 수가 많은 순으로 찾습니다. 보는 회원이 이미 포인트를 남긴 수록곡은
	 * 제외합니다. 수가 같으면 곡명, 가수명, 앨범명, 수록곡 ID 순입니다.
	 */
	@Query("""
			select new io.github.tkdgh816.solum.domain.chillmap.TrackCount(t.id, count(distinct c.memberId))
			from ChillPoint p join p.chill c join AlbumTrack t on t.id = c.albumTrackId join t.album a
			where c.memberId in :members and p.sentiment = :sentiment and c.albumTrackId <> :trackId
			  and c.albumTrackId not in (
			      select c2.albumTrackId from ChillPoint p2 join p2.chill c2 where c2.memberId = :viewerId)
			group by t.id, t.title, t.artistCredit, a.title
			order by count(distinct c.memberId) desc, t.title, t.artistCredit, a.title, t.id
			""")
	List<TrackCount> findTracksPointedBy(Collection<Long> members, Sentiment sentiment, long trackId, long viewerId,
			Pageable pageable);
}
