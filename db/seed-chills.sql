-- 태연의 Bansanka 감상실입니다. 추천도 보려면 이어서 db/seed-recommendations.sql을 실행합니다.

-- 개발용 MySQL 8 시드. 한 파일 전체를 utf8mb4 연결에서 실행합니다.
-- 구버전 시드가 있으면 개발 DB에서 db/unseed-chills.sql을 먼저 실행해 교체합니다.
-- 재실행은 기존 회원·소름·감상·공감을 보존하고 빠진 행만 추가합니다.
SET NAMES utf8mb4;

CREATE TEMPORARY TABLE seed_reactions (
    track_id BIGINT NOT NULL,
    member_no INT NOT NULL,
    play_second INT NOT NULL,
    sentiment VARCHAR(16) NOT NULL,
    music_element VARCHAR(16) NOT NULL,
    extra_element VARCHAR(16),
    body VARCHAR(500),
    member_id BIGINT,
    chill_id BIGINT,
    PRIMARY KEY (track_id, member_no, play_second)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 재생 초는 카탈로그 영상 길이 안에서 정한 가상 장면입니다. 후렴·절정으로 가정한 구간에 반응이 몰립니다.
-- 한 행이 한 회원의 소름입니다. extra_element는 같은 평가의 추가 포인트, body가 NULL이면 포인트만 남깁니다.

-- 태연 · Bansanka (3:39), 감상 204편.
INSERT INTO seed_reactions (track_id, member_no, play_second, sentiment, music_element, extra_element, body) VALUES
    (19286, 14, 12, 'POSITIVE', 'MOOD', NULL, '내 방 조명까지 이 노래에 맞춘 것 같은 기분. 이어폰 끼자마자 여기 걸려서 아직 뒤로 못 가는 중.'),
    (19286, 2, 19, 'POSITIVE', 'VOCAL', NULL, '누가 이걸 부르는지 새삼 궁금해서 조용히 내적 박수 쳤습니다.'),
    (19286, 41, 19, 'POSITIVE', 'INSTRUMENT', NULL, '방금 뒤쪽 소리 듣고 오 했음. 처음부터 듣길 잘했다.'),
    (19286, 46, 19, 'POSITIVE', 'INSTRUMENT', NULL, '소리를 손으로 짚어 보고 싶어서 조용한 방에서 들은 보람이 있었다.'),
    (19286, 84, 19, 'POSITIVE', 'VOCAL', NULL, '같이 부르려다 한 박자 쉬고 태연 혼자 부르는 거 들었습니다'),
    (19286, 103, 19, 'POSITIVE', 'LYRICS', NULL, '미안하다고 먼저 말하기 어려울 때 생각날 노래다'),
    (19286, 5, 20, 'POSITIVE', 'LYRICS', NULL, NULL),
    (19286, 62, 20, 'POSITIVE', 'INSTRUMENT', NULL, NULL),
    (19286, 83, 20, 'POSITIVE', 'INSTRUMENT', 'VOCAL', '목소리 따라가던 귀가 비는 순간에 반주가 들어왔다. 좋은데?'),
    (19286, 106, 20, 'POSITIVE', 'RHYTHM', NULL, NULL),
    (19286, 6, 21, 'POSITIVE', 'MOOD', NULL, '씻으면서 듣다가 물 잠그고 마저 들음'),
    (19286, 43, 21, 'POSITIVE', 'MELODY', NULL, '여길 입 다물고 들으려다가 중간부터 틀어도 아는 구간이 하나 생겼다.'),
    (19286, 61, 21, 'POSITIVE', 'VOCAL', NULL, '이만큼 듣고서야 왜 이 버전 다시 찾았는지 기억났어요'),
    (19286, 102, 21, 'POSITIVE', 'INSTRUMENT', NULL, '처음엔 태연 목소리만 기다렸는데 이번엔 앞에 흐르는 반주부터 좋았음'),
    (19286, 3, 22, 'POSITIVE', 'MELODY', NULL, '내가 기억하던 음이 맞는지 궁금해서 집 가는 길에 재생 막대를 또 옮겼다.'),
    (19286, 26, 22, 'POSITIVE', 'VOCAL', NULL, NULL),
    (19286, 44, 22, 'POSITIVE', 'MOOD', NULL, '이 몇 초는 혼자 아껴 듣고 싶다. 처음 재생했을 때도 여기서 웃었어요.'),
    (19286, 101, 22, 'POSITIVE', 'INSTRUMENT', NULL, NULL),
    (19286, 22, 45, 'POSITIVE', 'VOCAL', NULL, '만찬가를 이렇게 담담한 얼굴로 부를 수도 있구나 싶다'),
    (19286, 10, 71, 'POSITIVE', 'RHYTHM', NULL, NULL),
    (19286, 11, 71, 'POSITIVE', 'VOCAL', NULL, '발음 끝이 귀에 걸려서 내가 부르면 왜 다 낭독이 되는 건데 ㅋㅋ'),
    (19286, 21, 71, 'POSITIVE', 'INSTRUMENT', NULL, NULL),
    (19286, 22, 71, 'POSITIVE', 'RHYTHM', NULL, '내 걷는 속도랑 묘하게 맞아서 여기 누른 사람들이 왠지 반갑네요.'),
    (19286, 42, 71, 'POSITIVE', 'VOCAL', NULL, '이런 소리 나도 낼 수 있나 싶어서 괜히 그 한마디를 되풀이하게 된다.'),
    (19286, 45, 71, 'POSITIVE', 'MOOD', NULL, '막차에서 창에 비친 얼굴 보다가 이상하게 울컥했다'),
    (19286, 53, 71, 'POSITIVE', 'LYRICS', NULL, '해 주고 싶은 말이 노래에 먼저 있었어요. 올 때 됐다 싶어서 귀 기울이고 있었음.'),
    (19286, 62, 71, 'POSITIVE', 'MELODY', NULL, '목소리 없이 가락만 떠올려 보고 샤워하다 말고 재생 시간을 확인했음.'),
    (19286, 68, 71, 'POSITIVE', 'VOCAL', NULL, NULL),
    (19286, 70, 71, 'POSITIVE', 'MELODY', NULL, '한 소절 들었는데 이미 아는 노래 같은 느낌.'),
    (19286, 82, 71, 'DISAPPOINTING', 'MOOD', NULL, '오늘 내 기분으로는 벅찼는데 여기서 마음이 잠깐 식었어.'),
    (19286, 90, 71, 'POSITIVE', 'RHYTHM', NULL, '한쪽 무릎에 드러머 한 명 있음'),
    (19286, 93, 71, 'POSITIVE', 'INSTRUMENT', NULL, '노래 쉬는 틈의 소리가 귀에 걸려서 다른 이어폰으로도 들어 봤어.'),
    (19286, 94, 71, 'POSITIVE', 'HARMONY', NULL, '이렇게도 어울리나 싶어서 돌아와서 내 귀로 한 번 더 확인했어.'),
    (19286, 106, 71, 'DISAPPOINTING', 'VOCAL', NULL, NULL),
    (19286, 108, 71, 'POSITIVE', 'LYRICS', NULL, NULL),
    (19286, 113, 71, 'POSITIVE', 'MOOD', NULL, '음악 끄고도 한참 그대로 앉아 있었음. 이거 기다린 사람 또 있네.'),
    (19286, 114, 71, 'POSITIVE', 'VOCAL', NULL, NULL),
    (19286, 2, 72, 'POSITIVE', 'RHYTHM', NULL, NULL),
    (19286, 12, 72, 'POSITIVE', 'LYRICS', NULL, NULL),
    (19286, 13, 72, 'POSITIVE', 'RHYTHM', NULL, '발 까딱이는 게 나보다 빨랐음. 나란히 찍힌 거 보니까 다들 비슷한 순간에 손 들었나 봐.'),
    (19286, 24, 72, 'DISAPPOINTING', 'MOOD', NULL, '앞에서 느낀 공기를 더 좋아했는데 듣다 보니 나는 앞부분을 더 좋아하나 봐.'),
    (19286, 26, 72, 'DISAPPOINTING', 'MELODY', NULL, '내 귀에는 앞쪽 가락이 더 남아서 처음 들을 때는 따라가기가 어려웠음.'),
    (19286, 28, 72, 'POSITIVE', 'VOCAL', NULL, '단어 하나를 부르는 식이 궁금해서 이어 부르기는 포기하고 여기 앉아 듣는 중.'),
    (19286, 41, 72, 'POSITIVE', 'LYRICS', NULL, '평소엔 입 밖에 못 낼 말이어서 시간 표시로만 내 마음 남기고 감.'),
    (19286, 43, 72, 'POSITIVE', 'LYRICS', NULL, '뜻 찾아보고 돌아오니 같은 말이 전혀 다르게 들려요'),
    (19286, 46, 72, 'POSITIVE', 'VOCAL', NULL, '저렇게 편하게 내는 소리가 제일 어렵더라. 여기 듣고 싶어서 앞에서부터 다시 틀었다.'),
    (19286, 61, 72, 'POSITIVE', 'RHYTHM', 'LYRICS', '박을 세는 것보다 말 따라 한 걸음씩 걷는 느낌이 좋네'),
    (19286, 65, 72, 'POSITIVE', 'MOOD', NULL, '원곡 생각하면서 재생했는데 이젠 오늘 밤 내 방이 먼저 떠오를 것 같아요'),
    (19286, 67, 72, 'POSITIVE', 'MELODY', NULL, '이 선율만 따로 기억하고 싶어서 여기 즐겨찾기 해 둔 분들 사이에 저도 살짝.'),
    (19286, 72, 72, 'POSITIVE', 'MOOD', NULL, '단 몇 초인데 공기가 바뀐 느낌. 앞에서부터 듣다 이리 오면 마음이 두 배로 가요.'),
    (19286, 84, 72, 'POSITIVE', 'VOCAL', NULL, '이 대목의 말투가 정겨워서 나도 모르게 이어폰을 꾹 눌렀음.'),
    (19286, 88, 72, 'DISAPPOINTING', 'MELODY', NULL, '좋아하던 가락과 헤어지는 게 아쉬워서 들어도 들어도 내 마음은 조금 먼저 가 있다.'),
    (19286, 102, 72, 'DISAPPOINTING', 'HARMONY', NULL, '겹치는 음을 내 귀가 잘 못 잡아서 앞의 느낌이 내게는 더 오래 남는다.'),
    (19286, 107, 72, 'POSITIVE', 'LYRICS', NULL, '이 얘길 같이 나누고 싶은데 쑥스러워서 여기서 잠깐 멈췄어요.'),
    (19286, 111, 72, 'POSITIVE', 'VOCAL', NULL, '와 발음 좋다. 그냥 듣다 보면 여기서 꼭 한번 고개가 든다.'),
    (19286, 5, 73, 'POSITIVE', 'MOOD', NULL, '딱 이 기분 오래 끌고 가고 싶어서 오늘 마지막 곡은 이걸로 정했음.'),
    (19286, 7, 73, 'POSITIVE', 'VOCAL', NULL, '귀에 쏙 들어오는 그 말투가 있음. 곡 전체로 들을 때 이 몇 초가 진짜 좋더라.'),
    (19286, 8, 73, 'POSITIVE', 'MOOD', NULL, '곡이 내 쪽으로 가까이 온 기분이라 이 대목에만 몰래 별 다섯 개 줌.'),
    (19286, 9, 73, 'POSITIVE', 'MOOD', NULL, NULL),
    (19286, 14, 73, 'DISAPPOINTING', 'VOCAL', NULL, '나는 여기선 조금 덜 힘준 목소리가 더 좋았을 듯'),
    (19286, 23, 73, 'POSITIVE', 'MELODY', NULL, '제일 듣고 싶던 가락이 나와서 딱 여기부터 다시 틀었다.'),
    (19286, 29, 73, 'POSITIVE', 'LYRICS', NULL, '머리로만 알던 말이 내 얘기 같아서 가사 보고 처음부터 다시 듣는 중.'),
    (19286, 32, 73, 'POSITIVE', 'MELODY', NULL, '멜로디가 귀에서 안 떨어져서 룸메한테 무슨 노래인지 맞혀 보라고 했다 ㅋㅋ'),
    (19286, 47, 73, 'POSITIVE', 'LYRICS', NULL, '이 말에 뭐라고 대답할까 생각하다 괜히 안부 한 번 물었다.'),
    (19286, 49, 73, 'DISAPPOINTING', 'LYRICS', NULL, '이 말만큼은 아직 고개를 끄덕이지 못하겠어서 한참 듣고 있었어요'),
    (19286, 50, 73, 'POSITIVE', 'MELODY', NULL, '내 멋대로 외운 음이랑 원래 음 비교 중. 오늘은 이 자리에 한 표 두고 갑니다.'),
    (19286, 54, 73, 'POSITIVE', 'MELODY', NULL, '계속 엉뚱한 음으로 부른 게 웃겨서 정류장 하나를 그냥 지나쳤어요.'),
    (19286, 69, 73, 'POSITIVE', 'LYRICS', NULL, '딱 한 문장이 마음에 걸려서 오늘 날짜 적고 옆에 곡 제목 써 뒀다.'),
    (19286, 85, 73, 'POSITIVE', 'HARMONY', NULL, '두 소리 사이에 내 목소리를 얹어 보고 혼자 조용히 다시 들었어.'),
    (19286, 89, 73, 'POSITIVE', 'VOCAL', NULL, NULL),
    (19286, 101, 73, 'POSITIVE', 'MELODY', NULL, '노래 제목은 까먹어도 이 음은 기억할 듯'),
    (19286, 110, 73, 'DISAPPOINTING', 'VOCAL', NULL, '앞쪽에서 들은 음색에 마음이 더 가서 이 한마디에만 다른 표정을 상상하게 돼.'),
    (19286, 6, 74, 'POSITIVE', 'MELODY', NULL, '머릿속으로 다음 음을 먼저 불러 보고 음성 메모를 하나 남겨 놨다.'),
    (19286, 31, 74, 'POSITIVE', 'LYRICS', NULL, NULL),
    (19286, 34, 74, 'POSITIVE', 'MELODY', NULL, '아까 입에서 맴돌던 게 이 가락이구나 싶어서 결국 소리 내서 불렀어.'),
    (19286, 51, 74, 'POSITIVE', 'RHYTHM', NULL, NULL),
    (19286, 66, 74, 'POSITIVE', 'MOOD', NULL, NULL),
    (19286, 71, 74, 'POSITIVE', 'LYRICS', NULL, '별 뜻 없이 듣던 한 줄이 갑자기 좋아서 다음번에도 오늘 기분으로 듣고 싶어.'),
    (19286, 73, 74, 'POSITIVE', 'HARMONY', NULL, NULL),
    (19286, 74, 74, 'POSITIVE', 'VOCAL', NULL, '웅얼댈 때마저 노래가 되네. 돌아올 자리를 기억해 뒀어요.'),
    (19286, 81, 74, 'POSITIVE', 'INSTRUMENT', NULL, '이 곡은 노래 쉬는 사이까지 귀 기울이게 돼'),
    (19286, 83, 74, 'POSITIVE', 'MOOD', NULL, NULL),
    (19286, 86, 74, 'POSITIVE', 'LYRICS', NULL, '누가 내 마음을 먼저 적은 것 같아서 메모장 열었다가 노래나 마저 듣기로 함.'),
    (19286, 87, 74, 'POSITIVE', 'INSTRUMENT', NULL, '뒤에서 받쳐 주는 소리가 좋아서 여기다 표시해 뒀어요.'),
    (19286, 91, 74, 'POSITIVE', 'VOCAL', NULL, '부르는 사람 목으로는 어떤 느낌일까 싶어서 같이 따라 부르던 입을 다물었다.'),
    (19286, 92, 74, 'POSITIVE', 'MELODY', NULL, '이 소절만 노래방 예약하고 싶음. 앞뒤 같이 들어야 제대로 오는 것 같아.'),
    (19286, 103, 74, 'POSITIVE', 'INSTRUMENT', NULL, '연주만 녹음한 버전도 있었으면. 여기에 사람이 모인 거 보니까 괜히 반갑다.'),
    (19286, 109, 74, 'POSITIVE', 'VOCAL', NULL, '이 목소리로 내 이름 한번만 불러 줬으면'),
    (19286, 112, 74, 'POSITIVE', 'VOCAL', NULL, '목소리가 옆에서 들리는 것 같아서 조용한 데 가서 한 번 더 들었어요.'),
    (19286, 6, 81, 'POSITIVE', 'VOCAL', NULL, '첫 청취 때 놓친 발음을 듣고 싶어서 이 한 소절에 오늘 몫의 공감 눌러 두고 감.'),
    (19286, 52, 88, 'POSITIVE', 'MELODY', NULL, '작게 흥얼대기 좋은 높이다.'),
    (19286, 92, 94, 'POSITIVE', 'MOOD', NULL, NULL),
    (19286, 114, 99, 'POSITIVE', 'VOCAL', NULL, '나직이 흉내 내 보고 들으려면 바로 여기라고 메모해 둠.'),
    (19286, 120, 104, 'POSITIVE', 'INSTRUMENT', NULL, '노래 옆에 있는 연주가 더 듣고 싶어서 집에 있는 큰 스피커로 꼭 다시 듣고 싶어졌다.'),
    (19286, 94, 110, 'POSITIVE', 'VOCAL', NULL, NULL),
    (19286, 47, 120, 'POSITIVE', 'MOOD', NULL, '갑자기 아무도 말 안 걸었으면 좋겠어. 앞뒤로 좋은 데가 많아서 놓칠 뻔했다.'),
    (19286, 111, 131, 'POSITIVE', 'INSTRUMENT', NULL, '노래방 반주로만 들으면 어떨까 궁금해진 첫 구간'),
    (19286, 51, 138, 'POSITIVE', 'MOOD', NULL, '별일 없는 날을 오래 기억하고 싶어서 같이 듣고 싶던 친구 얼굴부터 떠올렸어.'),
    (19286, 6, 147, 'POSITIVE', 'HARMONY', NULL, '한꺼번에 들리니까 색깔이 또 다르네. 이 부분 지나가면 생각날까 봐 미리 찍었다.'),
    (19286, 24, 147, 'POSITIVE', 'VOCAL', NULL, NULL),
    (19286, 27, 147, 'POSITIVE', 'MELODY', NULL, '가사를 몰라도 어디서 마음이 쿵 하는지는 똑같구나'),
    (19286, 41, 147, 'POSITIVE', 'VOCAL', NULL, '이어폰이 갑자기 가까워진 것처럼 들린다. 지나가자마자 다시 듣고 싶어졌어.'),
    (19286, 46, 147, 'POSITIVE', 'MOOD', NULL, '저녁 공기랑 이 노래가 잘 맞아서 혼자 고개만 끄덕이고 있었네.'),
    (19286, 48, 147, 'POSITIVE', 'LYRICS', NULL, '오늘 있었던 일에 딱 맞는 말이라 이 한 줄 들으러 내일도 올 것 같아요.'),
    (19286, 62, 147, 'POSITIVE', 'MOOD', NULL, '오늘 저녁은 이 대목 하나로 다 설명되는 기분'),
    (19286, 69, 147, 'POSITIVE', 'VOCAL', NULL, NULL),
    (19286, 87, 147, 'POSITIVE', 'LYRICS', NULL, '이거 읽고 그날 보낸 문자 다시 봄. 귀가 여기 올 때를 먼저 아는 것 같음.'),
    (19286, 101, 147, 'POSITIVE', 'MOOD', NULL, '차창에 뭐가 비쳤는지까지 기억날 것 같아. 재생 순서를 섞어도 여기만은 기억함.'),
    (19286, 106, 147, 'DISAPPOINTING', 'MOOD', NULL, '내가 기대한 온도는 조금 달랐는데 여기만큼은 아쉬운 쪽에 표시해 두고 가요.'),
    (19286, 1, 148, 'DISAPPOINTING', 'MELODY', NULL, '내가 따라 부르기엔 음이 조금 낯설어서 아쉬운 쪽에도 한 번 찍었어요.'),
    (19286, 2, 148, 'POSITIVE', 'HARMONY', NULL, '따로 부르면 어떤 느낌일까 싶어서 다 듣고 나서도 겹치던 느낌이 남았어.'),
    (19286, 8, 148, 'POSITIVE', 'HARMONY', 'MOOD', '서로 다른 높이의 소리가 같은 마음으로 들리는 게 신기해'),
    (19286, 25, 148, 'POSITIVE', 'MOOD', NULL, NULL),
    (19286, 26, 148, 'POSITIVE', 'MELODY', NULL, '음 하나 바뀌었을 뿐인데 귀가 확 뜨임. 좀 전부터 여기 기다린 거 들켰나.'),
    (19286, 29, 148, 'POSITIVE', 'RHYTHM', NULL, NULL),
    (19286, 43, 148, 'POSITIVE', 'INSTRUMENT', NULL, '누가 옆에서 이 반주만 쳐 줘도 좋아할 듯'),
    (19286, 44, 148, 'POSITIVE', 'VOCAL', NULL, '말 건네듯 부르는 게 좋아서 이 목소리 좋아하는 친구한테 시간을 찍어 보냈다.'),
    (19286, 45, 148, 'POSITIVE', 'VOCAL', NULL, '소리 크게 안 해도 가슴이 꽉 차는 데가 여기'),
    (19286, 66, 148, 'POSITIVE', 'VOCAL', NULL, '한 음 붙드는 목소리가 맘에 들어서 동생한테 헤드폰 씌워 줬어.'),
    (19286, 68, 148, 'POSITIVE', 'INSTRUMENT', NULL, '차 스피커에서 반주가 다르게 들려서 볼륨 한 칸 올리고 놓친 소리 찾아봄.'),
    (19286, 3, 149, 'DISAPPOINTING', 'VOCAL', NULL, '좀 더 힘을 뺀 소리를 기대해서 이곳만 살짝 아쉬웠어요.'),
    (19286, 7, 149, 'POSITIVE', 'MOOD', NULL, '별이유 없이 기분이 말랑해져서 일기 한 줄 대신 여기 남겨요.'),
    (19286, 21, 149, 'POSITIVE', 'RHYTHM', NULL, '출근길 사람들 사이에서 혼자 박자 타다가 혼자 리듬 게임 하는 기분으로 한 번 더.'),
    (19286, 22, 149, 'POSITIVE', 'INSTRUMENT', NULL, '멀리서 들리던 연주가 귀에 들어와서 딱 몇 초만 앞으로 돌려 봤어요.'),
    (19286, 42, 149, 'POSITIVE', 'VOCAL', NULL, '힘 빼고 부르는 느낌이 좋아서 다시 들을 핑계 생겼다.'),
    (19286, 49, 149, 'POSITIVE', 'MOOD', NULL, NULL),
    (19286, 61, 149, 'POSITIVE', 'MOOD', NULL, '어떤 계절인지 모를 풍경이 생각나서 다른 소리 들어오는 게 아까웠다.'),
    (19286, 65, 149, 'POSITIVE', 'VOCAL', NULL, NULL),
    (19286, 83, 149, 'POSITIVE', 'LYRICS', NULL, NULL),
    (19286, 105, 149, 'POSITIVE', 'LYRICS', NULL, '연애 얘기 듣다가 내 오래된 친구가 생각날 줄은 몰랐네'),
    (19286, 108, 149, 'POSITIVE', 'HARMONY', NULL, '겹치는 음 중 한쪽만 따라가다 이대로 조금만 더 듣고 싶어졌다.'),
    (19286, 5, 150, 'POSITIVE', 'INSTRUMENT', NULL, '가사 따라 부르다 연주에 한눈팔려서 이번에는 노래보다 반주를 먼저 기억했어.'),
    (19286, 9, 150, 'POSITIVE', 'LYRICS', NULL, '여기선 괜히 정확한 단어가 알고 싶어짐'),
    (19286, 23, 150, 'POSITIVE', 'VOCAL', NULL, '목소리에 표정이 보이는 것 같아서 싱크대 물 잠그고 마저 들었다.'),
    (19286, 28, 150, 'DISAPPOINTING', 'LYRICS', NULL, '여기서만 말을 너무 열심히 따라가게 돼서 뜻을 찾아보고도 조금 망설여졌다.'),
    (19286, 64, 150, 'POSITIVE', 'INSTRUMENT', NULL, '합주하는 친구 표정이 생각나서 살짝 더 크게 들어도 좋겠다고 생각했어요.'),
    (19286, 67, 150, 'POSITIVE', 'INSTRUMENT', NULL, '소리 하나를 골라 끝까지 들어 보다가 이 대목에서 노래 따라 하던 걸 멈춤.'),
    (19286, 86, 150, 'POSITIVE', 'INSTRUMENT', NULL, '이 악기 소리 뭔지 아는 친구한테 물어봐야지? 여기부터는 말 걸어도 나중에 대답함.'),
    (19286, 88, 150, 'POSITIVE', 'MELODY', NULL, NULL),
    (19286, 89, 150, 'POSITIVE', 'MELODY', NULL, '여기 멜로디에 맛 들려서 친구랑 동시에 흥얼거려서 둘이 터짐.'),
    (19286, 103, 150, 'POSITIVE', 'MELODY', NULL, NULL),
    (19286, 107, 150, 'POSITIVE', 'VOCAL', NULL, '제일 크게 부르는 데보다 그 직전에 참는 듯한 소리가 더 남아요'),
    (19286, 1, 168, 'DISAPPOINTING', 'MELODY', NULL, '다음 음을 마음대로 예상했다가 살짝 아쉽게 빗나감'),
    (19286, 2, 168, 'POSITIVE', 'LYRICS', NULL, '이 말에 대답할 사람을 한 명 떠올리고 나니까 못 넘기겠다'),
    (19286, 41, 168, 'POSITIVE', 'MELODY', NULL, '흥얼대 보니까 내가 좋아한 게 높은 음 하나보다 거기까지 가는 길이었음'),
    (19286, 61, 168, 'DISAPPOINTING', 'MELODY', NULL, '여기서 기대한 음이 따로 있어서 앞 구간에 더 자주 돌아가게 된다.'),
    (19286, 21, 169, 'DISAPPOINTING', 'MOOD', NULL, '이 기분에 더 머물고 싶었는데 내가 상상한 장면이랑은 살짝 어긋났다.'),
    (19286, 22, 169, 'DISAPPOINTING', 'MELODY', NULL, NULL),
    (19286, 81, 169, 'DISAPPOINTING', 'VOCAL', NULL, NULL),
    (19286, 101, 169, 'DISAPPOINTING', 'INSTRUMENT', NULL, '악기 쪽 소리가 내 귀엔 조금 세서 혼자 볼륨을 한 칸 바꿔 봤다.'),
    (19286, 23, 170, 'POSITIVE', 'LYRICS', NULL, '이 말 들으면 떠오르는 사람이 딱 있어. 이번에 다시 듣다가 여기 발견했어.'),
    (19286, 63, 170, 'DISAPPOINTING', 'INSTRUMENT', NULL, '좋아하던 반주를 더 가까이 듣고 싶어서 내가 바라던 소리랑 어디가 다른지 다시 들어 봄.'),
    (19286, 82, 170, 'POSITIVE', 'RHYTHM', NULL, NULL),
    (19286, 102, 170, 'POSITIVE', 'MELODY', NULL, '처음 들은 날 집에 가면서 엉뚱한 음으로 계속 흥얼거린 게 여기였다'),
    (19286, 3, 171, 'DISAPPOINTING', 'INSTRUMENT', NULL, '이 대목은 반주가 조금 덜 들렸으면 해서 이 부분만 따로 한번 들어 보고 싶네.'),
    (19286, 42, 171, 'DISAPPOINTING', 'MELODY', NULL, '다음 음을 혼자 다르게 예상해서 나는 여기서 조금만 더 머물고 싶었어.'),
    (19286, 83, 171, 'DISAPPOINTING', 'RHYTHM', NULL, '따라가던 걸음이 한번 꼬여서 이번엔 발을 멈추고 들었어.'),
    (19286, 40, 177, 'POSITIVE', 'VOCAL', NULL, '노래방에서 원곡 켜놓고 그냥 듣고 싶은 소절. 오늘의 목적지 도착.'),
    (19286, 12, 190, 'DISAPPOINTING', 'VOCAL', NULL, '내가 상상한 말투랑 달라서 같이 듣던 친구랑 여기서 의견이 갈림.'),
    (19286, 2, 205, 'POSITIVE', 'VOCAL', NULL, '숨 고르는 자리까지 따라가 보다가 따라 부르는 것만으론 성에 안 차더라.'),
    (19286, 4, 205, 'DISAPPOINTING', 'LYRICS', NULL, '이 표현에서는 내가 노래에서 조금 멀어진 느낌'),
    (19286, 9, 205, 'POSITIVE', 'MOOD', NULL, '지금 기분을 사진으로는 못 남길 것 같아서 걷던 길을 조금 돌아갔어.'),
    (19286, 11, 205, 'POSITIVE', 'LYRICS', NULL, NULL),
    (19286, 16, 205, 'POSITIVE', 'LYRICS', NULL, NULL),
    (19286, 19, 205, 'POSITIVE', 'HARMONY', NULL, '두 음 사이 거리가 좋게 들려서 한쪽 귀로만 듣긴 좀 아깝더라.'),
    (19286, 21, 205, 'POSITIVE', 'MELODY', NULL, NULL),
    (19286, 22, 205, 'POSITIVE', 'INSTRUMENT', NULL, '어떤 악기 소린지 궁금해서 나도 모르게 책상 위에서 손이 움직였음.'),
    (19286, 24, 205, 'POSITIVE', 'LYRICS', NULL, NULL),
    (19286, 30, 205, 'POSITIVE', 'VOCAL', NULL, '짧은 한마디에 표정이 몇 개야'),
    (19286, 33, 205, 'POSITIVE', 'INSTRUMENT', NULL, '가까이 갈수록 디테일이 보이는 반주다. 끝나기 전에 표시 하나 남기고 갑니다.'),
    (19286, 36, 205, 'POSITIVE', 'MOOD', NULL, '잠깐 밖을 보고 싶어지는 음악.'),
    (19286, 39, 205, 'POSITIVE', 'VOCAL', NULL, '목소리 편애해도 되는 구간. 다 듣고 제일 먼저 돌아온 곳이에요.'),
    (19286, 54, 205, 'POSITIVE', 'HARMONY', NULL, '다른 높이로 같이 흥얼대다가 이 부분만큼은 스피커 앞자리를 차지했습니다.'),
    (19286, 72, 205, 'POSITIVE', 'INSTRUMENT', NULL, '손으로 소리를 만져 볼 수 있으면 좋겠다. 나가려다 여기까지는 듣고 일어났어요.'),
    (19286, 76, 205, 'POSITIVE', 'INSTRUMENT', NULL, '이어폰 바꾸고 반주가 새삼 잘 들려서 무릎 위에 없는 악기까지 올려놓고 듣는 중.'),
    (19286, 79, 205, 'POSITIVE', 'LYRICS', NULL, '오늘따라 이 표현이 다르게 들려서 아끼는 사람이 들으면 어떨지 궁금해졌다.'),
    (19286, 90, 205, 'POSITIVE', 'VOCAL', NULL, '이 목소리를 가까이 듣고 싶어서 이번엔 끝 글자까지 놓치지 않고 들었습니다.'),
    (19286, 91, 205, 'POSITIVE', 'MOOD', NULL, '빛이 바뀌는 것처럼 기분이 달라져서 창가에 기대서 끝까지 듣고 갑니다.'),
    (19286, 92, 205, 'POSITIVE', 'VOCAL', NULL, '작게 틀어 놨는데도 발음 하나하나가 귀에 걸린다'),
    (19286, 96, 205, 'POSITIVE', 'MELODY', NULL, NULL),
    (19286, 98, 205, 'POSITIVE', 'VOCAL', NULL, '딱 이 한 소절 목소리가 궁금해서 몇 초 동안 하던 말을 멈췄다.'),
    (19286, 103, 205, 'POSITIVE', 'VOCAL', NULL, '같은 한마디를 나도 불러 보고 슬쩍 볼륨 하나만 올렸어.'),
    (19286, 108, 205, 'POSITIVE', 'MOOD', NULL, NULL),
    (19286, 109, 205, 'POSITIVE', 'MELODY', NULL, NULL),
    (19286, 111, 205, 'DISAPPOINTING', 'MELODY', NULL, '선율이 금방 지나가 버린 기분이라 여기는 취향이 좀 갈릴 것 같아.'),
    (19286, 114, 205, 'POSITIVE', 'MELODY', NULL, NULL),
    (19286, 3, 206, 'DISAPPOINTING', 'VOCAL', NULL, '이 목소리가 살짝 멀게 느껴져서 다시 들을 때도 여기서 조금 망설였어.'),
    (19286, 10, 206, 'POSITIVE', 'MOOD', NULL, '노래 듣던 장소까지 한꺼번에 떠올라서 잠깐은 아무것도 안 해도 될 것 같았다.'),
    (19286, 15, 206, 'POSITIVE', 'MELODY', NULL, '내 음역에 맞게 조용히 흥얼대다 혼자 듣기 아까워서 동생한테도 보냈어.'),
    (19286, 34, 206, 'POSITIVE', 'MOOD', NULL, '창밖 보다가 이 분위기에 잠겨서 집 앞에서 조금 더 서 있었어요.'),
    (19286, 35, 206, 'POSITIVE', 'VOCAL', NULL, '가수 목소리에만 집중하다가 같은 가수가 부른 다른 노래까지 찾아봤어요.'),
    (19286, 38, 206, 'POSITIVE', 'MOOD', NULL, NULL),
    (19286, 40, 206, 'POSITIVE', 'MOOD', NULL, NULL),
    (19286, 42, 206, 'POSITIVE', 'VOCAL', NULL, '이 사람 목소리 찾아 들을 때 기대하는 맛이 이거예요. 끝자락에서 내 마음에 들어온 자리.'),
    (19286, 43, 206, 'POSITIVE', 'VOCAL', NULL, '발음 따라 해 봤는데 내 목은 안 된대요. 끝까지 듣고 여기 찍으러 다시 옴.'),
    (19286, 45, 206, 'POSITIVE', 'RHYTHM', NULL, NULL),
    (19286, 55, 206, 'POSITIVE', 'VOCAL', NULL, '끝 글자까지 귀 기울이다가 이어폰 한쪽만 끼고 있던 게 아까워졌음.'),
    (19286, 59, 206, 'POSITIVE', 'MOOD', NULL, '지금 여기 있는 게 꽤 좋아졌음'),
    (19286, 62, 206, 'POSITIVE', 'MELODY', NULL, '여기만 휘파람으로 불어 보고 괜히 피아노 뚜껑까지 열어 봤어요.'),
    (19286, 64, 206, 'POSITIVE', 'MELODY', NULL, '다음 음에서 입꼬리가 올라가서 입모양만 하려다 들켜 버렸다.'),
    (19286, 67, 206, 'POSITIVE', 'VOCAL', NULL, '저 소리를 내 입으로도 내 보려다가 노래방 목록에 넣었다가 난이도 생각하고 웃었다.'),
    (19286, 68, 206, 'POSITIVE', 'INSTRUMENT', NULL, NULL),
    (19286, 71, 206, 'POSITIVE', 'LYRICS', NULL, NULL),
    (19286, 74, 206, 'POSITIVE', 'HARMONY', NULL, '친구랑 나눠 부를 사람 구함'),
    (19286, 85, 206, 'DISAPPOINTING', 'INSTRUMENT', NULL, '따라 듣던 연주를 잠시 놓쳐서 나는 조금 앞쪽에 더 손이 간다.'),
    (19286, 86, 206, 'POSITIVE', 'LYRICS', NULL, '내가 말을 골랐어도 이랬을까 싶어서 이 노래 저장한 이유 하나 더 생김.'),
    (19286, 101, 206, 'POSITIVE', 'HARMONY', NULL, '어디까지가 내가 따라가던 음인지 궁금해서 이어폰 양쪽을 제대로 고쳐 꼈어요.'),
    (19286, 102, 206, 'DISAPPOINTING', 'INSTRUMENT', NULL, '기대하던 연주가 금방 지나가서 음악 듣던 친구랑 여기서 취향 갈렸음.'),
    (19286, 104, 206, 'DISAPPOINTING', 'MOOD', NULL, '나는 한결 덤덤하게 듣고 싶었는데 다른 분들은 여기서 마음이 움직였나 보네.'),
    (19286, 110, 206, 'DISAPPOINTING', 'LYRICS', NULL, '이 구절에선 내 마음이 잠깐 멀어져서 여기는 듣는 사람마다 다를 것 같다.'),
    (19286, 113, 206, 'POSITIVE', 'MELODY', NULL, '또 여기네. 무심코 재생 막대 옮기면 꼭 이 가락 앞이다'),
    (19286, 115, 206, 'POSITIVE', 'MELODY', NULL, NULL),
    (19286, 116, 206, 'POSITIVE', 'MOOD', NULL, '겨울에 들었을 땐 분명 다른 느낌이었는데. 끝이 가까워졌다는 게 벌써 아깝다.'),
    (19286, 6, 207, 'POSITIVE', 'VOCAL', NULL, '목소리에 얼굴이 있을 수 있네'),
    (19286, 8, 207, 'POSITIVE', 'VOCAL', NULL, '음색이 너무 내 취향이라서 재생 바를 앞으로 조금 당겨 봤다.'),
    (19286, 12, 207, 'POSITIVE', 'MOOD', NULL, '내가 알던 길도 다르게 보이는 기분이라 내일 밤에도 꺼내 듣고 싶어졌다.'),
    (19286, 13, 207, 'POSITIVE', 'HARMONY', 'VOCAL', '목소리가 겹쳐 들리는 맛 때문에 혼자 따라 부르면 뭔가 허전해요'),
    (19286, 14, 207, 'POSITIVE', 'VOCAL', NULL, '작게 들어도 목소리가 선명해서 가사 창을 잠깐 닫았어요.'),
    (19286, 25, 207, 'POSITIVE', 'MOOD', NULL, '괜히 오래된 장면 하나가 떠올라서 뭐라 말하기 전에 일단 저장부터 했어.'),
    (19286, 26, 207, 'DISAPPOINTING', 'LYRICS', NULL, '이 한 줄은 뜻이 잘 안 와닿아서 다음번에는 다르게 들릴지 궁금해.'),
    (19286, 28, 207, 'POSITIVE', 'MOOD', NULL, '이건 불 끄고 들어야겠다.'),
    (19286, 31, 207, 'POSITIVE', 'MELODY', NULL, '가사 안 보고 음만 따라가다 이번엔 원래 음으로 귀 기울여 봤어요.'),
    (19286, 32, 207, 'POSITIVE', 'VOCAL', NULL, NULL),
    (19286, 47, 207, 'POSITIVE', 'LYRICS', NULL, '속으로만 해 본 말이라 더 좋다. 여기서부터는 그냥 귀에 맡겨 둠.'),
    (19286, 49, 207, 'POSITIVE', 'VOCAL', NULL, '난 이 대목 목소리가 제일 좋아. 다음 곡 예약 취소하고 한 번 더 들을래.'),
    (19286, 51, 207, 'POSITIVE', 'MELODY', NULL, '내가 어제 부르던 콧노래의 정체를 찾았다. 오늘은 이거 끝까지 듣고 자야겠다.'),
    (19286, 53, 207, 'POSITIVE', 'MELODY', NULL, NULL),
    (19286, 57, 207, 'POSITIVE', 'VOCAL', NULL, '단어 끝을 가만히 듣고 있으면 괜히 내가 말을 건 것 같다'),
    (19286, 58, 207, 'POSITIVE', 'MELODY', NULL, '노래 끝나고도 가락이 생각나서 오늘만 세 번째 돌아옴.'),
    (19286, 60, 207, 'POSITIVE', 'MOOD', NULL, '오늘은 이 분위기가 딱 필요해서 폰 화면 엎어 놓고 가만히 들었음.'),
    (19286, 65, 207, 'POSITIVE', 'INSTRUMENT', NULL, NULL),
    (19286, 69, 207, 'POSITIVE', 'MELODY', NULL, NULL),
    (19286, 70, 207, 'POSITIVE', 'MOOD', NULL, '오늘은 혼자 듣고 싶은 기분이라 같은 기분인 사람 있을까 보러 왔어요.'),
    (19286, 73, 207, 'POSITIVE', 'VOCAL', NULL, '태연 노래를 자주 들어도 이 말끝은 한 번에 흉내가 안 난다'),
    (19286, 75, 207, 'POSITIVE', 'MELODY', NULL, '귀가 먼저 외운 가락.'),
    (19286, 78, 207, 'DISAPPOINTING', 'MOOD', NULL, '처음 마음을 그대로 갖고 가고 싶었는데 오늘은 여기서 눈을 뜨게 됐어.'),
    (19286, 82, 207, 'POSITIVE', 'MELODY', NULL, '멜로디가 입에 붙어서 안 떨어짐'),
    (19286, 84, 207, 'POSITIVE', 'MOOD', NULL, NULL),
    (19286, 95, 207, 'POSITIVE', 'LYRICS', NULL, '이 말 건네고 싶은 사람이 있어서 보내려던 문자 대신 재생 시간을 적어 놨다.'),
    (19286, 5, 208, 'POSITIVE', 'MELODY', NULL, '이 음을 흥얼거리다가 저녁에 꼭 다시 듣자고 적어 놨어.'),
    (19286, 7, 208, 'POSITIVE', 'LYRICS', NULL, '말이 예뻐서 노트에 시간부터 적었어.'),
    (19286, 20, 208, 'POSITIVE', 'VOCAL', NULL, '잘 부른다는 말 쓰다가 그냥 듣고 있었어요. 다 들었다고 생각했는데 이 자리로 자꾸 돌아와.'),
    (19286, 27, 208, 'DISAPPOINTING', 'MELODY', NULL, '이 멜로디를 조금 더 오래 듣고 싶어서 내 머릿속 버전이랑 아직 화해하는 중.'),
    (19286, 29, 208, 'POSITIVE', 'MELODY', NULL, '한 번 들었는데 외운 건가 싶어서 내일도 여기 기억하나 한번 보려고요.'),
    (19286, 41, 208, 'POSITIVE', 'MELODY', NULL, '이 음을 좋아했구나 나.'),
    (19286, 44, 208, 'POSITIVE', 'LYRICS', 'VOCAL', '이 말을 해 본 사람 목소리로 읽는 거랑 노래로 듣는 거랑 또 다르네요'),
    (19286, 46, 208, 'POSITIVE', 'MELODY', NULL, '다음 음 아는 순간 왜 이렇게 뿌듯하지? 마지막 몇 초를 이렇게 기다린 건 오랜만.'),
    (19286, 48, 208, 'POSITIVE', 'MELODY', NULL, '음 하나 착지할 때 기분이 이렇게 좋을 일인가'),
    (19286, 50, 208, 'POSITIVE', 'RHYTHM', NULL, '아까보다 조금 느긋하게 박자를 타니까 말 건네는 느낌이 산다'),
    (19286, 52, 208, 'POSITIVE', 'LYRICS', NULL, NULL),
    (19286, 56, 208, 'POSITIVE', 'MELODY', NULL, NULL),
    (19286, 63, 208, 'POSITIVE', 'VOCAL', NULL, NULL),
    (19286, 77, 208, 'POSITIVE', 'INSTRUMENT', NULL, '스피커로도 들어 보고 싶은 질감'),
    (19286, 80, 208, 'DISAPPOINTING', 'LYRICS', NULL, '내가 쓰는 말과는 거리가 있어서 아쉬운 데도 표시해 뒀어요.'),
    (19286, 83, 208, 'DISAPPOINTING', 'HARMONY', NULL, NULL),
    (19286, 87, 208, 'POSITIVE', 'LYRICS', NULL, NULL),
    (19286, 88, 208, 'POSITIVE', 'MELODY', NULL, '걷다가도 이 가락만 나오면 멈칫해서 혼잣말처럼 와 좋다 해 버림.'),
    (19286, 89, 208, 'POSITIVE', 'VOCAL', NULL, '음색만 듣느라 가사 다 놓쳤네 ㅋㅋ 마지막까지 들으면 처음부터 다시 생각나.'),
    (19286, 93, 208, 'POSITIVE', 'VOCAL', NULL, NULL),
    (19286, 94, 208, 'POSITIVE', 'INSTRUMENT', NULL, '주변 소리 줄이고 반주에 집중하다가 이 소리 좋아하는 사람이 나 말고 또 있나 보러 왔다.'),
    (19286, 107, 208, 'POSITIVE', 'VOCAL', NULL, NULL),
    (19286, 112, 208, 'POSITIVE', 'MELODY', NULL, '입으로 따라가는 것보다 귀로 들을 때 두 배는 예쁘네. 이만큼 왔는데 이어폰 빼기 아까워서 서 있었음.'),
    (19286, 117, 208, 'POSITIVE', 'INSTRUMENT', NULL, '내가 흥얼대고 있는 게 반주였네.'),
    (19286, 119, 208, 'DISAPPOINTING', 'MELODY', NULL, NULL),
    (19286, 120, 208, 'POSITIVE', 'MOOD', NULL, '집 가는 길이 덜 심심해졌네');

-- 시드 계정은 자동 증가 ID와 무관하게 같은 사람을 가리킵니다.
CREATE TEMPORARY TABLE seed_listeners (
    member_no INT PRIMARY KEY,
    nickname VARCHAR(20) NOT NULL
) DEFAULT CHARSET=utf8mb4;

INSERT INTO seed_listeners (member_no, nickname)
SELECT DISTINCT member_no,
       CONCAT(ELT(1 + MOD(member_no - 1, 29),
                  '여름', '새벽', '노란', '한낮', '긴밤', '연두', '달빛', '봄날', '저녁', '파란',
                  '민트', '하얀', '가을', '분홍', '바다', '초록', '겨울', '은빛', '주홍', '보라',
                  '갈색', '자몽', '홍차', '풀빛', '모래', '주말', '하늘', '단풍', '구름'),
              ELT(1 + FLOOR((member_no - 1) / 29),
                  '모퉁이', '라디오', '자전거', '책갈피', '산책', '수첩', '정류장', '마루', '소풍',
                  '파도', '주머니', '우산', '연필', '놀이터', '창가', '우체통', '귓속말', '악보', '시계', '물결'))
FROM seed_reactions;

START TRANSACTION;

INSERT INTO members (provider, provider_user_id, nickname, nickname_key, created_at)
SELECT 'seed', CONCAT('seed-', s.member_no), s.nickname, LOWER(s.nickname), UTC_DATE() - INTERVAL 35 DAY
FROM seed_listeners s
WHERE NOT EXISTS (
    SELECT 1 FROM members m WHERE m.provider = 'seed' AND m.provider_user_id = CONCAT('seed-', s.member_no)
);

UPDATE seed_reactions s
JOIN members m ON m.provider = 'seed' AND m.provider_user_id = CONCAT('seed-', s.member_no)
SET s.member_id = m.id;

-- 한 회원이 한 곡을 들은 날짜와 시작 시각을 고정하고 재생 초를 더합니다.
INSERT INTO chills (client_key, member_id, album_track_id, position_ms, marked_at)
SELECT UUID(), s.member_id, s.track_id, 1000 * s.play_second,
       GREATEST(m.created_at, TIMESTAMPADD(SECOND,
           MOD(s.member_no * 7907 + s.track_id * 37, 28 * 86400) + s.play_second, UTC_DATE() - INTERVAL 32 DAY))
FROM seed_reactions s
JOIN members m ON m.id = s.member_id
WHERE NOT EXISTS (
    SELECT 1 FROM chills c WHERE c.member_id = s.member_id
        AND c.album_track_id = s.track_id AND c.position_ms = 1000 * s.play_second
);

UPDATE seed_reactions s
JOIN chills c ON c.member_id = s.member_id AND c.album_track_id = s.track_id AND c.position_ms = 1000 * s.play_second
SET s.chill_id = c.id;

INSERT INTO chill_points (chill_id, sentiment, music_element)
SELECT s.chill_id, s.sentiment, s.music_element FROM seed_reactions s
WHERE NOT EXISTS (
    SELECT 1 FROM chill_points p WHERE p.chill_id = s.chill_id
        AND p.sentiment = s.sentiment AND p.music_element = s.music_element
);

INSERT INTO chill_points (chill_id, sentiment, music_element)
SELECT s.chill_id, s.sentiment, s.extra_element FROM seed_reactions s
WHERE s.extra_element IS NOT NULL AND NOT EXISTS (
    SELECT 1 FROM chill_points p WHERE p.chill_id = s.chill_id
        AND p.sentiment = s.sentiment AND p.music_element = s.extra_element
);

INSERT INTO impressions (chill_id, body, body_version, hidden, created_at)
SELECT c.id, s.body, 1, FALSE,
       LEAST(UTC_TIMESTAMP(3), TIMESTAMPADD(SECOND, 8 + MOD(s.member_no + s.play_second, 80), c.marked_at))
FROM seed_reactions s
JOIN chills c ON c.id = s.chill_id
WHERE s.body IS NOT NULL AND NOT EXISTS (SELECT 1 FROM impressions i WHERE i.chill_id = c.id);

-- 같은 곡을 들은 다른 시드 회원 중 일부가 공감합니다.
INSERT INTO impression_agreements (impression_id, member_id, created_at)
SELECT i.id, m.id, LEAST(UTC_TIMESTAMP(3), TIMESTAMPADD(MINUTE, l.member_no, i.created_at))
FROM seed_reactions s
JOIN impressions i ON i.chill_id = s.chill_id
JOIN seed_listeners l ON l.member_no <> s.member_no
    AND MOD(l.member_no * 17 + s.play_second * 3 + s.member_no, 67) < MOD(s.member_no + s.play_second, 7)
JOIN members m ON m.provider = 'seed' AND m.provider_user_id = CONCAT('seed-', l.member_no)
WHERE s.body IS NOT NULL
    AND EXISTS (SELECT 1 FROM chills c WHERE c.member_id = m.id AND c.album_track_id = s.track_id)
    AND NOT EXISTS (
        SELECT 1 FROM impression_agreements a WHERE a.impression_id = i.id AND a.member_id = m.id
    );

COMMIT;
DROP TEMPORARY TABLE seed_listeners, seed_reactions;
