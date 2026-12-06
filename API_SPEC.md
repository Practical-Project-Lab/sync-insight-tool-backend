# API 명세 — AGENTMEM_TOOL

희망 Base URL: `/api/tools/agentmem/v1`. `Authorization: Bearer <access_token>`이 필요합니다. Spring이 서명, 발급자, `aud`, 필수 `exp`, `agentmem.read` scope를 확인합니다. 사용자 토큰은 Core에 전달하지 않습니다. `/health`는 운영용이며 도구 실행 API가 아닙니다.

## 엔드포인트

| 메서드 | Base URL 기준 경로 | 주요 입력 | `data` 내용 |
|---|---|---|---|
| POST | `/search` | `query`, `scope`, `filters?`, `category_mode?`, `limit?` | 점수와 에피소드가 포함된 `results`, `query`, `usage`, `index` |
| POST | `/answer` | `query`, `scope`, `purpose?`, `k?` | 답변 `status`, `answer`, `alternatives`, `partial_candidates` 및 근거 |
| GET | `/episodes` | `scope`, `limit?`, `cursor?`, `detail?`, `l3_limit?` | `items`, `total`, `next_cursor` |
| GET | `/episodes/{id}` | `id` (`#`는 `%23`으로 인코딩), `detail?`, `l3_offset?`, `l3_limit?` | 지정 에피소드와 선택한 L1·L2·L3 |
| GET | `/sessions/{id}` | 세션 ID | 세션·프로젝트·모델 사용 메타데이터 |
| POST | `/classify` | `query` | 카테고리 코드와 신뢰도 |
| POST | `/document_pack` | `feature`, `scope`, `purpose?`, `episode_ids?` | 인수인계 자료 `pack`과 `usage` |
| GET | `/categories` | 없음 | 카테고리 `[{code, label}]` |

여러 프로젝트가 들어 있으면 프로젝트를 대상으로 하는 검색·목록 요청에 `scope`가 필요합니다. `scope`는 인가 경계가 아닙니다. 상세 입력과 `data` 스키마는 Core의 [`openapi.yaml`](https://github.com/Practical-Project-Lab/sync-insight-tool-core/blob/main/app/tools/agentmem/openapi.yaml)을 참고하세요. 원시 MCP 호출은 브라우저에 공개하지 않습니다.

`/episodes` 한 페이지는 최대 25건이며, 응답이 2 MiB를 넘을 경우 더 적은 항목과 `next_cursor`를 반환합니다. 마지막 페이지까지 같은 필터로 커서를 넘겨 조회하세요. 목록의 `l3_limit`은 기본 20, 최대 50입니다. 단일 에피소드나 다른 응답이 2 MiB를 초과하면 413입니다. 더 작은 `limit`·`l3_limit` 또는 상세 수준 `detail`로 다시 요청하세요.

### 공통 응답

성공: HTTP 200, `CommonResponse.data`에 Core 결과. 예: `{"success":true,"code":"200","message":"SUCCESS","data":{"results":[]}}`.

실패: `{"success":false,"code":"503","message":"CLASSIFIER_FAILED","data":null}`. `code`는 HTTP 상태의 문자열이고 `message`는 오류 설명 또는 Core 오류 코드입니다. `payload` 필드를 사용하지 않습니다.

| 상태 | 조건 |
|---|---|
| 400 | 필수 입력 누락이나 잘못된 JSON·파라미터 |
| 401 / 403 | JWT 없음·유효하지 않음 / 권한 부족 |
| 404 | 결과의 ID가 존재하지 않음 |
| 413 | 선택한 데이터를 한 응답으로 반환하기에 너무 큼 |
| 415 | 지원하지 않는 요청 Content-Type |
| 429 | LLM 비용 한도 도달 |
| 502 / 504 | Core 연결 실패·비정상 응답 / 전체 응답 시간 초과 |
| 503 | Core 데이터 저장소 또는 LLM 사용 불가 |

## Backend → Core

Spring WebClient가 고정 `CORE_BASE_URL`의 `/v1/...`로 전달합니다. 예를 들어 외부 `POST /api/tools/agentmem/v1/search`는 내부 `POST /v1/search`입니다. Core에는 별도의 서비스 전용 Bearer 자격 증명으로 인증합니다. Spring은 검색 로직을 실행하지 않으며, Core 장애를 정상 응답으로 바꾸지 않습니다.
