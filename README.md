# 프로젝트 작업 이력 — Backend

Java 17 · Spring Boot 3.3.10 · Gradle. 싱크인사이트 샘플의 `Controller → WebClient → Core`, `CommonResponse.data` 구조를 따릅니다. Spring은 JWT 검증, 요청 전달, 응답 변환만 하고 작업 이력·결정 처리와 DB 조회는 [FastAPI Core](https://github.com/Practical-Project-Lab/sync-insight-tool-core)가 맡습니다. 기존 Pi 플러그인과 agentmem 저장소는 수정하지 않습니다.

- 도구 식별·축 구성: [`tool-manifest.json`](tool-manifest.json)
- 호출 규약: [`API_SPEC.md`](API_SPEC.md)
- Frontend 축은 이 제출에 포함하지 않습니다. 연동 시 Frontend는 `/api/tools/agentmem/v1` 아래의 Spring API만 호출합니다.

## 실행

로컬에서 Spring과 Core를 함께 실행할 때는 양쪽에 같은 토큰 파일을 지정하세요. 아래에서 만든 파일은 저장소에 넣지 않습니다.

```bash
export CORE_TOKEN_FILE="$(mktemp)"
openssl rand -hex 32 > "$CORE_TOKEN_FILE"
```

Core를 실행하는 터미널에도 동일한 `CORE_TOKEN_FILE` 경로를 지정하고, Core를 먼저 실행합니다.


```bash
./gradlew test
./gradlew bootRun
```

기본 주소는 `127.0.0.1:18082`입니다. `/health`는 인증 없이 프로세스 상태만 확인합니다. 도구 API에는 실제 발급자가 서명한 토큰을 사용하세요.

```bash
curl -fsS http://127.0.0.1:18082/api/tools/agentmem/v1/search \
  -H "Authorization: Bearer $ACCESS_TOKEN" -H 'Content-Type: application/json' \
  -d '{"query":"Postgres","scope":"todoapp","category_mode":"ignore","limit":3}'
```

| 환경변수 | 용도 |
|---|---|
| `CORE_BASE_URL` | Core HTTP(S) 오리진. 로컬 기본 `http://127.0.0.1:8010`, 서버 `http://127.0.0.1:810` (일반 계정이 선점할 수 없는 포트) |
| `CORE_TIMEOUT` | Core 응답까지 기다리는 전체 시간. 기본 `60s` (연결 한도 2초) |
| `AGENTMEM_JWT_ISSUER_URI` | JWT 발급자 URL. 발급자의 OIDC/JWKS 메타데이터로 서명 검증 |
| `AGENTMEM_JWT_AUDIENCE` | 토큰에 요구하는 `aud` 값 |
| `SERVER_ADDRESS`, `SERVER_PORT` | Spring 바인딩. 기본 `127.0.0.1:18082` |

발급자나 audience를 설정하지 않으면 도구 API는 접근을 거부합니다. 권한 `agentmem.read`는 **이 Core 인스턴스에 적재한 모든 프로젝트의 이력을 읽을 수 있는 권한**입니다. `scope`는 검색 필터이며 인가 정책이 아닙니다. 서로의 이력을 보아서는 안 되는 팀에 공유하지 말고, 필요한 경우 데이터와 Core 인스턴스를 분리하세요.

## 배포

PR·`main`에서는 빌드·테스트만 하고, `release`에서만 자동 배포합니다. 최초 전환 시 Core를 먼저 배포하고 Core 데이터 및 Backend JWT 설정을 별도로 준비합니다. 서버의 `/etc/sync-insight/backend.env`에 설정하며 실값을 저장소나 제출물에 넣지 않습니다. 운영 포트는 기존과 같이 직접 공개하지 않습니다.
