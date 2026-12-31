# onboarding-todo-server

SSCCOps TODO API 서버입니다. Java 17, Spring Boot, Spring Data JPA를 사용합니다. 로컬 기본 DB는 SQLite이며 배포 DB는 `DATABASE_URL`로 지정합니다. 4회차 구현과 실습 자료는 `week4-final` 태그에서 확인할 수 있습니다.

## 로컬 실행

Java 17을 설치하고 `java -version`으로 확인합니다. 로컬 환경에서 `DATABASE_URL`을 지정하지 않으면 프로젝트의 `todo.db`를 사용합니다.

```bash
./gradlew bootRun
```

Windows PowerShell에서는 `./gradlew.bat bootRun`을 실행합니다. 기본 포트는 8000입니다. `GET /`에서 상태와 버전을, `GET /openapi.json`에서 API 정의를 확인할 수 있습니다.

## 구조와 API

| 경로 | 책임 |
|---|---|
| `src/main/java/com/sscc/todo/controller` | HTTP 엔드포인트와 오류 응답 |
| `src/main/java/com/sscc/todo/dto` | 요청과 응답 형식 |
| `src/main/java/com/sscc/todo/service` | TODO 업무 규칙 |
| `src/main/java/com/sscc/todo/repository` | Spring Data JPA 저장 및 조회 |
| `src/main/java/com/sscc/todo/entity` | TODO 영속 모델 |
| `src/main/java/com/sscc/todo/config` | DB 환경과 CORS |
| `src/test` | Gradle에서 실행하는 테스트 |
| `contract/` | 서버에 HTTP로 요청하는 API 계약과 테스트 |

TODO 생성, 조회, 수정, 삭제와 마감일·우선순위의 상세 계약은 [API 계약](contract/README.md)을 참조합니다.

## 테스트

```bash
./gradlew --no-daemon test bootJar
```

PowerShell에서는 `./gradlew.bat --no-daemon test bootJar`를 실행합니다. JAR로 별도의 로컬 SQLite DB에 서버를 띄우고 계약 테스트 19개를 실행하는 방법은 [계약 테스트 실행](contract/README.md#테스트)을 참조합니다.

## 환경변수

| 변수 | 동작 |
|---|---|
| `PORT` | HTTP 포트. 기본값은 `8000` |
| `DATABASE_URL` | SQLite 또는 PostgreSQL 접속 주소. 배포 모드에서 필수 |
| `REQUIRE_DATABASE_URL` | `1`이면 배포 모드. `deploy` Spring 프로필도 배포 모드를 활성화 |
| `DDL_AUTO` | 로컬 스키마 모드. 기본값은 `update`. 배포 모드는 `validate` 적용 |
| `ALLOWED_ORIGINS` | 쉼표로 구분한 웹 Origin. 기본값은 `http://localhost:5500,http://127.0.0.1:5500` |
| `GIT_SHA` | `GET /`의 버전. 기본값은 `dev` |
| `TZ` | 컨테이너 시간대. Dockerfile에서 `Asia/Seoul` 설정 |

## CI와 배포

GitHub Actions는 PR에서 Gradle 테스트, 로컬 API 계약 테스트, Docker 이미지 빌드를 실행합니다. `main`에 변경 사항이 들어오면 커밋 SHA로 태그한 이미지를 GHCR에 올리고 Render Deploy Hook을 호출합니다. 배포 확인 단계에서는 `GET /`에서 응답한 버전을 커밋 SHA와 비교합니다.

GitHub Actions에는 `RENDER_DEPLOY_HOOK` Secret과 `API_URL` Variable을 설정합니다. Render에는 PostgreSQL `DATABASE_URL`과 웹 배포 주소를 포함한 `ALLOWED_ORIGINS`를 설정합니다. 배포 시작 시 Hibernate가 스키마를 검증하므로, 스키마 변경이 필요한 경우 PR에 SQL과 적용 시점을 기록합니다.
