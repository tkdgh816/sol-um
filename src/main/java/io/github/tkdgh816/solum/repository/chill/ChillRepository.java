package io.github.tkdgh816.solum.repository.chill;

import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import io.github.tkdgh816.solum.domain.chill.Chill;
import io.github.tkdgh816.solum.domain.chill.MyTrackRecord;

public interface ChillRepository extends JpaRepository<Chill, Long> {

	boolean existsByClientKey(String clientKey);

	boolean existsByMemberIdAndAlbumTrackIdAndPositionMs(long memberId, long albumTrackId, int positionMs);

	List<Chill> findByMemberId(long memberId);

	Optional<Chill> findByClientKeyAndAlbumTrackId(String clientKey, long albumTrackId);

	/** 공감과 감상 수정이 같은 잠금을 쓰게 합니다. */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select c from Chill c where c.id = :id")
	Optional<Chill> findForUpdate(long id);

	/** 마지막으로 소름을 남긴 수록곡이 먼저 옵니다. */
	@Query("""
			select new io.github.tkdgh816.solum.domain.chill.MyTrackRecord(c.albumTrackId, count(c), max(c.markedAt))
			from Chill c where c.memberId = :memberId
			group by c.albumTrackId order by max(c.markedAt) desc, c.albumTrackId
			""")
	List<MyTrackRecord> findTracksByMember(long memberId);

	List<Chill> findByMemberIdAndAlbumTrackIdOrderByPositionMsAscMarkedAtAscIdAsc(long memberId, long albumTrackId);

	/** 포인트와 감상을 함께 바꾸므로 소름 한 건을 잠그고 처리합니다. */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select c from Chill c where c.id = :id and c.memberId = :memberId")
	Optional<Chill> findOwnedForUpdate(long id, long memberId);
}
