# Backend — Sample Chatbot

Spring Boot API — Frontend 요청을 받아 Core에 위임합니다.

**병합 위치:** `sync-insight-backend/src/main/java/kr/co/plani/sysncinsight/api/tools/samplechatbot/`

## 역할

- Frontend → `POST /api/tools/sample-chatbot/messages`
- Core → `POST /tools/sample-chatbot/messages` (WebClient)
- `CommonResponse` 래핑 후 반환
- Core 미연결 시 안내 fallback 응답

## 로컬 실행

```powershell
cd C:\sync-project\sync-insight-sample2\chatbot\backend
.\gradlew.bat bootRun --console=plain
```

> PowerShell에서는 반드시 **`.\gradlew.bat`** (`.\` 접두사 필수). `gradlew.bat` 만 입력하면 인식되지 않습니다.

- 기본 포트: **18082**
- Core(`:8010`)가 **먼저** 떠 있어야 정상 응답
- `80% EXECUTING` = 서버 실행 중 (오류 아님). 종료는 `Ctrl+C`
- 정상 기동 로그: `Sample Chatbot → Core 연동: http://localhost:8010/tools/sample-chatbot/messages`
- API 호출 시 DEBUG 로그는 `application.yml` 에서 출력

## API

| 메서드 | 경로 |
|--------|------|
| POST | `/api/tools/sample-chatbot/messages` |

### 요청

```json
{ "sessionId": null, "message": "서비스 소개해줘" }
```

### 응답

```json
{
  "success": true,
  "code": "200",
  "message": "SUCCESS",
  "data": {
    "sessionId": "sess-...",
    "reply": "...",
    "processedAt": "2026-06-08T09:00:00"
  }
}
```

## 설정 (`application.yml`)

```yaml
server:
  port: 18082

tool:
  sample-chatbot:
    core-base-url: ${CORE_BASE_URL:http://localhost:8010}
    core-path: ${SAMPLE_CHATBOT_CORE_PATH:/tools/sample-chatbot/messages}
```

## 빌드·테스트

```powershell
.\gradlew.bat clean build
.\gradlew.bat test
```

## 자주 나는 오류

| 증상 | 해결 |
|------|------|
| `Port 18082 was already in use` | 이미 실행 중 — 그대로 사용하거나 `Stop-Process` 후 재실행 |
| `[Backend] Core(:8010)에 연결되지 않았습니다` | `chatbot/core` 를 `:8010`으로 먼저 실행 |

전체 3축 가이드: [`../README.md`](../README.md)
