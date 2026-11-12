# Core — Sample Chatbot

FastAPI 기반 챗봇 메시지 처리 로직입니다.

**병합 위치:** `sync-insight-core/app/tools/sample_chatbot/`

## 역할

- Backend에서 `POST /tools/sample-chatbot/messages` 로 호출
- 키워드·랜덤 기반 샘플 응답 생성 (LLM 연동 전 단계)
- `sessionId` 유지·발급

## main.py 등록 (플랫폼 병합 시)

```python
from app.tools.sample_chatbot.router import router as sample_chatbot_router

app.include_router(sample_chatbot_router)
```

## 로컬 실행

```powershell
cd C:\sync-project\sync-insight-sample2\chatbot\core
poetry install --extras dev
poetry run uvicorn app.main:app --reload --port 8010
```

- 기본 포트: **8010** (Basic Echo Core `:8000`과 분리)
- 정상 기동: `Uvicorn running on http://127.0.0.1:8010`
- Swagger: `http://localhost:8010/docs`

## 엔드포인트

| 메서드 | 경로 | 설명 |
|--------|------|------|
| POST | `/tools/sample-chatbot/messages` | 메시지 처리 및 봇 응답 |

### 요청 예시

```json
{ "sessionId": "sess-optional", "message": "안녕하세요" }
```

### 응답 예시

```json
{
  "sessionId": "sess-abc123",
  "reply": "안녕하세요! 챗봇 샘플 Core입니다. ...",
  "processedAt": "2026-06-08T09:00:00Z"
}
```

## 샘플 응답 규칙

`app/tools/sample_chatbot/router.py` 의 `_build_reply()` 가 처리합니다.

| 입력 유형 | 키워드 예시 | 동작 |
|-----------|-------------|------|
| 인사 | 안녕, hello, hi | 환영 메시지 풀에서 랜덤 |
| 서비스 소개 | 소개, 서비스, 기능 | 3축 구조 안내 중 랜덤 |
| 지원 문의 | 문의, 지원, 연락 | FAQ·상담 안내 중 랜덤 |
| 사용 방법 | 방법, 사용, 실행 | README·기동 순서 안내 중 랜덤 |
| 일반 | 그 외 | 에코 + 안내 문구 중 랜덤 |

## 로컬 검증

```powershell
poetry run pytest -q
```

## 환경 변수 (Backend에서 설정)

| 변수 | 기본값 |
|------|--------|
| `CORE_BASE_URL` | `http://localhost:8010` |
| `SAMPLE_CHATBOT_CORE_PATH` | `/tools/sample-chatbot/messages` |

전체 3축 가이드: [`../README.md`](../README.md)
