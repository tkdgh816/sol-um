# 솔음 (sol-um)

[![test](https://github.com/tkdgh816/sol-um/actions/workflows/test.yml/badge.svg)](https://github.com/tkdgh816/sol-um/actions/workflows/test.yml)

노래를 듣다가 마음이 움직인 순간에 ‘소름’을 남기고, 같은 대목에 남겨진 다른 사람들의 감상을 읽는 서비스입니다.

| 문서 | 내용 |
|---|---|
| [기획서](docs/기획서.md) | 서비스 흐름과 화면 문구 |
| [도메인](docs/도메인.md) | 기록·집계·정렬 규칙 |
| [용어집](docs/용어집.md) | 용어의 뜻 |
| [구현](docs/구현.md) | 규칙이 코드에서 구현된 방식 |
| [디자인](docs/디자인.md) | 색, 서체, 모서리 기준 |

Java 25 · Spring Boot 4 · JPA · MySQL 8 · Thymeleaf · OAuth2 + JWT · Testcontainers · GitHub Actions · Railway

## 풀어 본 문제

| 문제 | 한 일 | 근거 |
|---|---|---|
| **감상 수정과 공감의 경합.** 공감을 받은 감상은 고칠 수 없으므로, 둘이 동시에 와도 먼저 처리된 쪽만 통과해야 합니다. | 소름 행을 비관적 잠금으로 잡아 줄을 세우고, `body_version`으로 늦게 온 공감을 409로 거절합니다. REPEATABLE READ는 잠금 전 첫 조회의 스냅샷을 계속 보므로, 잠금 뒤 최신 상태를 읽도록 READ COMMITTED를 씁니다. | 실제 MySQL에서 커밋 순서를 고정해 재현하는 테스트, 두 격리 수준의 차이(0건 vs 1건)를 보여 주는 테스트 · [동시성](docs/구현.md#동시성) |
| **가끔 실패하는 경합 테스트.** 5번에 1번꼴로 잠금 대기를 감지하지 못했습니다. | 스레드 덤프로 대기 중인 쿼리를 확인하고, `information_schema.innodb_trx`가 0.1초 캐시를 거쳐 자주 읽을수록 오래된 상태를 준다는 원인을 찾았습니다. `performance_schema.data_lock_waits`로 바꿨습니다. | 15회 반복 모두 통과, 경합 테스트 묶음 약 1초 · [경합을 재현하는 방법](docs/구현.md#경합을-재현하는-방법) |
| **곡 찾기 응답 시간.** `LIKE '%단어%'`가 수록곡 11만 행을 매번 전부 훑어, 검색어와 관계없이 첫 화면에 약 120ms가 걸렸습니다. | 먼저 재는 도구를 만들고, FULLTEXT(ngram)로 후보를 좁힌 뒤 기존 LIKE로 거르는 방식을 골랐습니다. FULLTEXT만 쓰면 1글자·구두점 검색이 사라지기 때문입니다. 행마다 하던 정규식 계산은 저장되는 생성 열로 옮겼습니다. | 첫 화면 약 120ms → 4~8ms, 18개 쿼리의 결과 해시 동일 · [결정 기록](docs/decisions/검색%20FULLTEXT%20전환.md) |
| **갱신 토큰 재사용.** 한 번 쓴 갱신 토큰은 다시 쓸 수 없어야 하고, 같은 토큰으로 동시에 요청해도 하나만 통과해야 합니다. | 토큰 원문 대신 SHA-256 해시만 저장합니다. 쓸 때는 행을 지우고, `DELETE`가 실제로 지운 건수가 1일 때만 성공으로 봅니다. 따로 잠그지 않아도 InnoDB 행 잠금이 두 번째 요청의 삭제를 0건으로 만듭니다. | 같은 토큰을 동시에 쓰는 시도를 20번 반복해 매번 하나만 성공 · [RefreshTokenServiceTest](src/test/java/io/github/tkdgh816/solum/service/auth/RefreshTokenServiceTest.java) |
| **소름이 몰린 구간 찾기.** 같은 사람이 여러 번 눌러도 한 명으로 세야 합니다. | 4초 범위의 서로 다른 회원 수를 투 포인터로 세고, 가장 많은 범위부터 묶어 냅니다. | 경계·동률·중복 회원 단위 테스트 · [구간 묶기 알고리즘](docs/구현.md#구간-묶기-알고리즘) |

`main`에 올릴 때마다 위 테스트가 실제 MySQL 컨테이너에서 실행됩니다. 운영 DB의 스키마는 열과 색인을 먼저 더하는 스크립트([db/migrations](db/migrations))로 바꾸고, 그 뒤에 새 코드를 배포합니다.

## 준비물

- JDK 25 (Gradle 툴체인이 25를 찾습니다)
- MySQL 8
- 로그인에 쓸 OAuth 앱: 구글, 네이버, 카카오 중 하나 이상

## 데이터베이스

서버는 테이블을 만들지 않으므로 처음 한 번 직접 준비합니다. 명령은 모두 프로젝트 폴더에서 실행합니다.

```sql
CREATE DATABASE solum CHARACTER SET utf8mb4;
CREATE USER 'solum'@'localhost' IDENTIFIED BY '<비밀번호>';
GRANT ALL ON solum.* TO 'solum'@'localhost';
SET GLOBAL local_infile = 1;  -- 수록곡 CSV 적재에 필요합니다
```

```shell
mysql -u solum -p solum < db/schema.sql
mysql --local-infile=1 -u solum -p solum < db/load-catalog.sql
```

적재가 끝나면 albums 26159건, album_tracks 110665건이 나와야 합니다.

### 이미 있는 DB 바꾸기

`schema.sql`은 이미 있는 테이블을 건너뛰므로, 스키마가 바뀌면 `db/migrations`의 스크립트를 날짜순으로 실행합니다. 열과 색인을 더하는 스크립트는 **먼저 실행하고 그다음에 새 코드를 띄웁니다.**

| 스크립트 | 내용 |
|---|---|
| `2026-12-05-search-fulltext.sql` | 곡 찾기용 `artist_key` 열과 FULLTEXT(ngram) 색인. 실행 전에 `SELECT @@ngram_token_size;`가 2인지 확인합니다. |

```shell
mysql -u solum -p solum < db/migrations/2026-12-05-search-fulltext.sql
```

### 개발용 시드 (선택)

소름 지도와 추천을 바로 보고 싶으면 시드를 넣습니다. 태연의 〈Bansanka〉 감상실과 추천 후보 곡에 가상 회원의 소름·포인트·감상이 들어갑니다.

```shell
mysql -u solum -p solum < db/seed-chills.sql
mysql -u solum -p solum < db/seed-recommendations.sql
```

지울 때는 `db/unseed-chills.sql`을 실행합니다. 시드 대상 수록곡의 시드만 지우고, 다른 기록이 있는 시드 회원은 남깁니다.

## 환경 변수

| 이름 | 필수 | 뜻 |
|---|---|---|
| `SOLUM_JWT_SECRET` | 예 | 토큰 서명 키. 32바이트 이상의 임의 값 |
| `SOLUM_DB_URL` | | 기본값 `jdbc:mysql://localhost:3306/solum` |
| `SOLUM_DB_USERNAME` | | 기본값 `solum` |
| `SOLUM_DB_PASSWORD` | | 기본값 빈 값 |
| `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET` | `google` 프로필을 켤 때 | 구글 OAuth 앱 |
| `NAVER_CLIENT_ID`, `NAVER_CLIENT_SECRET` | `naver` 프로필을 켤 때 | 네이버 OAuth 앱 |
| `KAKAO_CLIENT_ID`, `KAKAO_CLIENT_SECRET` | `kakao` 프로필을 켤 때 | 카카오 OAuth 앱 |
| `SOLUM_ADMIN_MEMBER_IDS` | | 운영자로 둘 회원 ID. 쉼표로 구분 |

로그인 제공자는 Spring 프로필로 켭니다. 켠 제공자만 로그인 화면에 나옵니다. 각 OAuth 앱의 리디렉션 URI는 `<서비스 주소>/login/oauth2/code/<google|naver|kakao>`로 등록합니다.

## 실행

```shell
SPRING_PROFILES_ACTIVE=google,naver,kakao ./gradlew bootRun
```

PowerShell에서는 `$env:SPRING_PROFILES_ACTIVE = 'google,naver,kakao'`처럼 환경 변수를 먼저 정한 뒤 `.\gradlew bootRun`을 실행합니다. 서버는 <http://localhost:8080>에서 열립니다.

실행 파일로 만들려면 `./gradlew bootJar`를 실행합니다. `build/libs/`에 생긴 jar를 `java -jar`로 실행합니다.

## 테스트

```shell
./gradlew test
```

통합 테스트가 Testcontainers로 MySQL 8.4 컨테이너를 띄우므로 Docker가 실행 중이어야 합니다. 로컬 MySQL과 환경 변수는 필요 없습니다. 결과는 `build/reports/tests/test/index.html`에서 봅니다. 무엇을 어떻게 확인하는지는 [구현 문서의 테스트 절](docs/구현.md#테스트)에 있습니다.

`main`에 올리거나 PR을 열면 GitHub Actions가 같은 테스트를 실행합니다([.github/workflows/test.yml](.github/workflows/test.yml)).

곡 찾기와 소름 지도의 응답 시간은 따로 잽니다. 결과는 `db/bench/results`에 씁니다(곡 찾기 `<이름>.md`, 소름 지도 `map-<이름>.md`). 하나만 재려면 `--tests "*ChillMapBench"`처럼 고릅니다.

```shell
./gradlew bench -Pbench.label=<이름>
```

## 배포 (관리형 PaaS)

저장소 루트의 `Dockerfile`로 이미지를 만들어 실행합니다. Docker 이미지를 빌드할 수 있고 관리형 MySQL 8을 함께 쓸 수 있는 PaaS면 어디든 같은 절차입니다.

1. **MySQL 8을 만듭니다.** 내 컴퓨터에서 DB에 접속해 [데이터베이스](#데이터베이스)의 `schema.sql`과 `load-catalog.sql`을 실행합니다. 개발용 시드는 넣지 않습니다.
   - DB의 공개 접속은 열지 않고, PaaS CLI의 터널로 잠깐 접속합니다. Railway라면 프로젝트 폴더에서 `railway connect MySQL --tunnel-only`를 실행하면(SSH 키가 있어야 합니다) 내 컴퓨터의 포트로 DB가 열립니다. 터널을 띄운 채 다른 창에서 `mysql`로 그 포트에 접속합니다.
   - Railway MySQL의 데이터베이스 이름은 `railway`, 사용자는 `root`입니다. 위 명령의 `solum` 자리에 `railway`를 씁니다.
   - 수록곡 적재에는 서버의 `local_infile`이 켜져 있어야 합니다. `SET GLOBAL local_infile = 1;`로 켜고, 막혀 있으면 적재가 끝난 DB를 덤프해 옮깁니다.
   - `db/catalog/album_tracks.csv`는 줄 끝이 LF여야 합니다. `.gitattributes`가 LF로 받게 하므로, 저장소를 받은 그대로 씁니다.
   - 이미 배포해 둔 DB라면 적재 대신 [이미 있는 DB 바꾸기](#이미-있는-db-바꾸기)의 스크립트를 같은 터널로 실행한 뒤 다시 배포합니다.
2. **앱 서비스를 만들고** 이 저장소를 연결합니다. `Dockerfile`을 찾아 빌드합니다.
3. **환경 변수를 정합니다.**
   - `SOLUM_DB_URL`: `jdbc:mysql://<내부 호스트>:<포트>/<DB 이름>`. 같은 PaaS 안이면 내부 주소를 씁니다.
   - `SOLUM_DB_USERNAME`, `SOLUM_DB_PASSWORD`, `SOLUM_JWT_SECRET`
   - `SPRING_PROFILES_ACTIVE`와 켠 제공자의 OAuth 키
   - `PORT`는 대부분의 PaaS가 넣어 줍니다. 없으면 8080입니다.
4. **도메인을 붙이고** 각 OAuth 앱에 `https://<도메인>/login/oauth2/code/<제공자>`를 리디렉션 URI로 등록합니다.
5. 처음 로그인해 생긴 내 회원 ID를 `SOLUM_ADMIN_MEMBER_IDS`에 넣고 다시 배포하면 `/admin`을 쓸 수 있습니다.

서버는 PaaS 프록시가 보낸 `X-Forwarded-*` 헤더로 원래 주소(https)를 알아냅니다(`server.forward-headers-strategy`). 프록시를 거치지 않고 앱 포트를 바로 외부에 열면 이 헤더를 꾸며 보낼 수 있으므로 열지 않습니다.
