package io.github.tkdgh816.solum.repository.chill;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import io.github.tkdgh816.solum.domain.chill.Impression;
import io.github.tkdgh816.solum.domain.chill.RecentImpression;
import io.github.tkdgh816.solum.domain.chillmap.AgreementCount;
import io.github.tkdgh816.solum.domain.chillmap.ImpressionPointRecord;
import io.github.tkdgh816.solum.domain.chillmap.ImpressionRecord;

public interface ImpressionRepository extends JpaRepository<Impression, Long> {

	@Query("select i.chill.id from Impression i where i.id = :id")
	Optional<Long> findChillIdById(long id);

	/** 재생 시점, 작성 순입니다. 공감순은 공감 수를 더해 서비스에서 정합니다. */
	@Query("""
			select new io.github.tkdgh816.solum.domain.chillmap.ImpressionRecord(
				i.id, c.memberId, c.positionMs, m.nickname, i.body, i.bodyVersion, p.sentiment, p.musicElement)
			from Impression i join i.chill c join Member m on m.id = c.memberId join c.points p
			where c.albumTrackId = :trackId and c.positionMs between :fromMs and :toMs and i.hidden = false
			order by c.positionMs, i.createdAt, i.id, p.id
			""")
	List<ImpressionRecord> findRecords(long trackId, int fromMs, int toMs);

	/** {@link #findRecords}와 같은 순서이며, 본문과 닉네임 없이 시점과 포인트만 읽습니다. */
	@Query("""
			select new io.github.tkdgh816.solum.domain.chillmap.ImpressionPointRecord(
				i.id, c.positionMs, p.sentiment, p.musicElement)
			from Impression i join i.chill c join c.points p
			where c.albumTrackId = :trackId and i.hidden = false
			order by c.positionMs, i.createdAt, i.id, p.id
			""")
	List<ImpressionPointRecord> findPointRecords(long trackId);

	/** {@link #findRecords}와 같은 순서로, 주어진 감상만 읽습니다. */
	@Query("""
			select new io.github.tkdgh816.solum.domain.chillmap.ImpressionRecord(
				i.id, c.memberId, c.positionMs, m.nickname, i.body, i.bodyVersion, p.sentiment, p.musicElement)
			from Impression i join i.chill c join Member m on m.id = c.memberId join c.points p
			where i.id in :ids and i.hidden = false
			order by c.positionMs, i.createdAt, i.id, p.id
			""")
	List<ImpressionRecord> findRecordsByIds(Collection<Long> ids);

	@Query("""
			select new io.github.tkdgh816.solum.domain.chillmap.ImpressionRecord(
				i.id, c.memberId, c.positionMs, m.nickname, i.body, i.bodyVersion, p.sentiment, p.musicElement)
			from Impression i join i.chill c join Member m on m.id = c.memberId join c.points p
			where c.id = :chillId and i.hidden = false
			order by i.createdAt, i.id, p.id
			""")
	List<ImpressionRecord> findRecordsByChill(long chillId);

	@Query("""
			select new io.github.tkdgh816.solum.domain.chillmap.AgreementCount(i.id, count(a))
			from Agreement a join a.impression i
			where i.chill.albumTrackId = :trackId group by i.id
			""")
	List<AgreementCount> countAgreements(long trackId);

	@Query("""
			select a.impression.id from Agreement a
			where a.memberId = :memberId and a.impression.chill.albumTrackId = :trackId
			""")
	List<Long> findAgreedIds(long trackId, long memberId);

	/** 운영자가 볼 감상입니다. 검토하지 않은 신고가 있거나 숨긴 감상입니다. */
	@Query("""
			select distinct i from Impression i left join i.reports r
			where r.resolved = false or i.hidden = true order by i.id
			""")
	List<Impression> findForReview();

	@Modifying
	@Query("delete from Agreement a where a.memberId = :memberId")
	int deleteAgreementsByMember(long memberId);

	@Modifying
	@Query("delete from ImpressionReport r where r.memberId = :memberId")
	int deleteReportsByMember(long memberId);

	/** 최근에 작성된 감상부터입니다. 숨긴 감상은 제외합니다. 글을 수정해도 작성 일시는 바뀌지 않습니다. */
	@Query("""
			select new io.github.tkdgh816.solum.domain.chill.RecentImpression(c.albumTrackId, c.memberId)
			from Impression i join i.chill c where i.hidden = false order by i.createdAt desc, i.id desc
			""")
	List<RecentImpression> findRecent(Pageable pageable);
}
