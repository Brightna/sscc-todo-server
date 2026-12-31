# AGENTS.md

## 프로젝트 구조

- Java 17과 Spring Boot로 운영하는 TODO API 서버다. 배포는 GHCR과 Render를 사용한다.
- `src/main/java/com/sscc/todo/`의 `controller`는 HTTP 요청과 응답을, `dto`는 JSON 계약을 맡는다.
- `service`는 업무 규칙을, `repository`와 `entity`는 데이터 접근과 영속 모델을 맡는다. Controller → Service → Repository 방향을 유지한다.
- `config`와 `src/main/resources/application.properties`에서 DB, CORS, HTTP 설정을 관리한다.

## API와 DB

- [API 계약](contract/README.md)에 맞춰 기존 JSON 키, 상태 코드, 선택 필드의 의미를 유지한다.
- 마감일은 한국 날짜 기준으로 판정한다. 마감일과 우선순위가 생략된 경우의 계약을 보존한다.
- 로컬 DB는 기본적으로 SQLite와 `update`를 사용한다. 배포는 `DATABASE_URL`이 필요하고 `validate`로 스키마를 점검한다.
- 스키마 변경이 필요한 경우 SQL과 적용 시점을 PR에 기록한다. 운영 DB 변경과 자동 마이그레이션 추가는 별도로 승인받는다.
- DB 비밀번호, 접속 문자열, Deploy Hook을 출력하거나 저장소에 넣지 않는다.

## 검증과 Git

- `./gradlew test`로 Java 테스트를 실행한다. PowerShell에서는 `./gradlew.bat test`를 실행한다.
- 새 API 동작은 성공, 실패, 저장 결과를 검증한다. 계약 테스트는 전용 로컬 DB에 연결한 서버에서 실행한다.
- Issue 번호를 브랜치, 커밋, PR에 연결한다. PR에는 `Closes #번호`와 검증 결과를 기록한다.
- 검토와 CI를 통과한 뒤 Squash Merge한다. 커밋, 푸시, 병합, 배포는 사용자 승인 범위를 따른다.
