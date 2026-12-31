# API 계약

서버와 화면(`onboarding-todo-web`)이 약속한 내용입니다. 서버를 다른 Framework로 바꿔도 이 약속은 그대로여야 합니다.

## 테스트

Java 17로 실행 JAR를 만든 뒤 전용 로컬 SQLite DB를 지정해 서버를 실행합니다.

```bash
./gradlew bootJar
scratch=$(mktemp -d)
REQUIRE_DATABASE_URL=0 DATABASE_URL="sqlite:///$scratch/todo.db" \
  java -jar build/libs/*.jar --server.address=127.0.0.1 --server.port=8000
```

Windows PowerShell에서는 다음 명령을 사용합니다.

```powershell
./gradlew.bat bootJar
$env:REQUIRE_DATABASE_URL = "0"
$env:DATABASE_URL = "jdbc:sqlite:build/contract-$([guid]::NewGuid().ToString('N')).db"
$jar = Get-ChildItem build/libs/*.jar | Select-Object -First 1
java -jar $jar.FullName --server.address=127.0.0.1 --server.port=8000
```

다른 터미널에서 `python -m pip install -r contract/requirements.txt`로 의존성을 설치합니다. Bash에서는 `BASE_URL=http://127.0.0.1:8000 python -m pytest -v contract/`를 실행합니다. PowerShell에서는 `$env:BASE_URL = "http://127.0.0.1:8000"`을 설정한 뒤 `python -m pytest -v contract/`를 실행합니다.

| 파일 | 테스트 | 내용 |
|---|---|---|
| `test_contract.py` | 16개 | 목록, 등록, 수정, 삭제, 마감일, CORS |
| `test_contract_priority.py` | 3개 | 우선순위 |

`BASE_URL`이 없으면 계약 테스트가 건너뜁니다. `ORIGIN` 기본값은 `http://localhost:5500`입니다.

## 계약 표

| 요청 | 본문 | 성공 | 실패 |
|---|---|---|---|
| `GET /todos` | 없음 | 200, TODO 배열 (최신순) | — |
| `POST /todos` | `title` 필수, `due_date`와 `priority` 선택 | 201, 생성된 TODO. 제목 앞뒤 공백 제거, `completed` 기본값 `false`, `due_date` 기본값 `null`, `priority` 기본값 `normal` | 400 규칙 위반, 422 요청 검증 실패 |
| `PATCH /todos/{id}` | `title`, `completed`, `due_date`, `priority` 중 수정할 필드. 생략한 값과 `due_date: null`은 기존 값을 유지 | 200, 수정된 TODO. 제목 앞뒤 공백 제거 | 400 규칙 위반, 404 없는 ID, 422 요청 검증 실패 |
| `DELETE /todos/{id}` | 없음 | 204, 응답 본문 없음 | 404 없는 ID, 422 요청 검증 실패 |

`due_date`는 `YYYY-MM-DD` 형식이며 한국 날짜 기준으로 오늘부터 지정할 수 있습니다. `priority`는 `low`, `normal`, `high` 중 하나입니다. TODO 응답 필드는 `id`, `title`, `completed`, `created_at`, `due_date`, `priority`입니다. `id`는 정수이고 `created_at`은 `YYYY-MM-DDTHH:MM:SS` 형식입니다.

| 상태 코드 | 언제 | 오류 본문 |
|---|---|---|
| 400 | 제목이 비어 있거나 마감일이 오늘보다 이전 | 제목은 `{"detail": "제목을 입력하세요"}`, 마감일은 `{"detail": "마감일은 오늘이나 그 뒤로 정하세요"}` |
| 404 | 수정 또는 삭제할 TODO가 없음 | `{"detail": "없는 TODO입니다"}` |
| 422 | 요청 검증 실패. 예를 들어 등록 시 `title` 누락, 잘못된 날짜 형식이나 존재하지 않는 날짜, 허용되지 않는 `priority`, 정수로 해석할 수 없는 ID | `detail` 키에 검증 오류 목록을 담은 JSON 객체 |
