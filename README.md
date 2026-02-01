# AI Radar Board

HN 기반 AI 트렌드 레이더 + 실시간 급상승 랭킹 + 학습 큐

## 기술 스택

- **Language**: Java 21
- **Framework**: Spring Boot 3.4.x
- **Database**: PostgreSQL 16
- **Cache/Queue**: Redis 7
- **Auth**: Spring Security + JWT
- **Realtime**: SSE (WebFlux)

## 시작하기

### 1. 인프라 시작

```bash
docker compose up -d postgres redis
```

### 2. 앱 실행

```bash
./gradlew bootRun
```

### 3. 헬스체크

```bash
curl localhost:8080/actuator/health
```

## API 엔드포인트

### 인증

```bash
# 회원가입
curl -X POST localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"email":"test@test.com","password":"test1234"}'

# 로그인
curl -X POST localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"test@test.com","password":"test1234"}'

# 토큰 갱신
curl -X POST localhost:8080/api/auth/refresh \
  -H "Content-Type: application/json" \
  -d '{"refreshToken":"your-refresh-token"}'
```

### 랭킹 보드

```bash
# 보드 목록
curl localhost:8080/api/boards

# AI TOP 랭킹 조회
curl localhost:8080/api/boards/AI_TOP

# Rising 1시간
curl localhost:8080/api/boards/AI_RISING_1H

# Rising 24시간
curl localhost:8080/api/boards/AI_RISING_24H
```

### SSE 실시간 스트림

```bash
curl -N localhost:8080/api/sse/boards/AI_TOP
```

### 북마크 (인증 필요)

```bash
# 북마크 추가
curl -X POST localhost:8080/api/bookmarks \
  -H "Authorization: Bearer <access_token>" \
  -H "Content-Type: application/json" \
  -d '{"hnId": 12345}'

# 북마크 목록
curl localhost:8080/api/bookmarks \
  -H "Authorization: Bearer <access_token>"

# 북마크 삭제
curl -X DELETE localhost:8080/api/bookmarks/12345 \
  -H "Authorization: Bearer <access_token>"
```

### 컬렉션

```bash
# 컬렉션 생성
curl -X POST localhost:8080/api/collections \
  -H "Authorization: Bearer <access_token>" \
  -H "Content-Type: application/json" \
  -d '{"name":"To Read","description":"Articles to read later"}'

# 컬렉션 목록
curl localhost:8080/api/collections \
  -H "Authorization: Bearer <access_token>"
```

## 테스트

```bash
./gradlew test
```

## 환경 변수

`.env.example` 파일을 참고하여 `.env` 파일을 생성하세요.

```bash
cp .env.example .env
```

주요 설정:
- `JWT_SECRET`: JWT 서명에 사용할 32자 이상의 비밀 키
- `POSTGRES_URL`: PostgreSQL 연결 URL
- `REDIS_HOST`: Redis 서버 호스트

## 프로젝트 구조

```
src/main/java/com/radarboard/
├── config/           # 설정 클래스
├── domain/
│   ├── user/        # 인증/사용자
│   ├── story/       # HN 스토리
│   ├── ranking/     # 랭킹 서비스
│   ├── bookmark/    # 북마크/컬렉션
│   └── outbox/      # 이벤트 처리
├── infrastructure/
│   ├── hn/          # HN API 클라이언트
│   ├── redis/       # Redis 연동
│   └── security/    # JWT, Rate Limit
└── scheduler/       # 스케줄러 작업
```
