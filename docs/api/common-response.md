# API 공통 응답

JSON 응답 본문에 아래 형식을 적용합니다. HTTP 상태 코드는 개별 API 명세를 따릅니다. `204 No Content`처럼 본문이 없는 응답에는 공통 필드를 담지 않습니다.

| 필드 | 타입 | 성공 | 실패 |
| --- | --- | --- | --- |
| `success` | `boolean` | `true` | `false` |
| `code` | `string` | `SUCCESS` (`201 Created`는 `RESOURCE_CREATED`) | 개별 API 명세의 오류 코드 |
| `message` | `string` | 요청이 성공적으로 처리되었습니다. | 사용자에게 전달할 오류 메시지 |
| `data` | API별 타입 또는 `null` | API별 응답 데이터. 반환할 데이터가 없으면 `null` | `null` |
| `errors` | `array<object>` | 생략 | 필드별 검증 오류가 있을 때 포함. 각 항목은 입력 필드명 `field`와 실패 사유 `reason`을 문자열로 담음 |

클라이언트는 `code`로 오류를 구분합니다. 입력값 검증 실패에는 `400 Bad Request`와 `INVALID_INPUT_VALUE`를 사용합니다.

## 성공 예시

```json
{
  "success": true,
  "code": "SUCCESS",
  "message": "요청이 성공적으로 처리되었습니다.",
  "data": {
    "nickname": "유니",
    "contactPhone": "010-0000-0000"
  }
}
```

## 실패 예시

```json
{
  "success": false,
  "code": "INVALID_INPUT_VALUE",
  "message": "입력값이 올바르지 않습니다.",
  "data": null,
  "errors": [
    {
      "field": "contactPhone",
      "reason": "올바른 전화번호 형식이 아닙니다."
    }
  ]
}
```
