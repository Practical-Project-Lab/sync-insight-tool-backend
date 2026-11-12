# 도구 API 명세 — SAMPLE_CHATBOT_TOOL

## 1. 개요

- **도구 이름**: 챗봇 샘플 도구
- **toolCode**: `SAMPLE_CHATBOT_TOOL`
- **희망 Base URL**: `/api/tools/sample-chatbot`

## 2. 인증

- JWT Bearer 인증 (`Authorization: Bearer {accessToken}`)
- 도구 테스트·서비스 실행 시 세션 쿠키 병행 가능

## 3. 엔드포인트

| 메서드 | 경로 | 설명 |
|--------|------|------|
| POST | `/api/tools/sample-chatbot/messages` | 사용자 메시지 전송 및 봇 응답 |

### 요청 (ChatMessageRequest)

```json
{
  "sessionId": "optional-uuid-or-null",
  "message": "안녕하세요"
}
```

### 응답 (CommonResponse&lt;ChatMessageResponse&gt;)

```json
{
  "success": true,
  "code": "200",
  "message": "SUCCESS",
  "data": {
    "sessionId": "sess-abc123",
    "reply": "안녕하세요! 무엇을 도와드릴까요?",
    "processedAt": "2026-06-08T15:00:00"
  }
}
```

## 4. Core 연동

- **URL**: `{CORE_BASE_URL}{SAMPLE_CHATBOT_CORE_PATH}`
- **기본 경로**: `POST /tools/sample-chatbot/messages`
- **방식**: Spring WebClient
