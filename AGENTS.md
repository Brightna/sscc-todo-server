# AGENTS.md

## 프로젝트
- Python 3.12, FastAPI, SQLAlchemy를 사용하는 TODO API 서버다.
- sscc-todo-web2와 HTTP 및 JSON으로 통신한다.

## 구조와 Layer 책임
- app/models/: DB 모델 정의
- app/schemas/: 요청과 응답의 데이터 형식 정의
- app/repositories/: DB 조회 및 저장
- app/services/: 비즈니스 로직과 유효성 검사
- app/routers/: HTTP 요청 처리와 상태 코드 반환
- Router → Service → Repository 의존 방향을 유지한다.
- 새 기능은 Model, Schema, Repository, Service, Router 순으로 필요한 부분만 수정한다.

## API 계약
- GET /todos: 200
- POST /todos: 201, 잘못된 제목은 400
- PATCH /todos/{id}: 200, 없는 TODO는 404
- DELETE /todos/{id}: 204, 없는 TODO는 404
- 기존 JSON 키와 상태 코드를 유지한다.
- 새 계약이 생기면 웹 저장소에도 변경 내용을 알린다.

## DB 변경
- create_all은 기존 테이블에 새로운 열을 추가하지 않는다.
- 필드를 추가할 때 필요한 ALTER TABLE 문을 PR에 기록한다.
- 임의로 자동 마이그레이션을 추가하거나 운영 DB를 변경하지 않는다.

## Git과 PR
- Issue 생성 후 유형/#번호-작업명 Branch를 만든다.
- Commit 메시지는 #번호 유형: 작업내용 형식을 사용한다.
- PR에 Closes #번호와 테스트 결과를 기록한다.
- 검토와 CI 통과 후 Squash Merge한다.

## 테스트와 배포
- python -m pytest -q를 실행한다.
- 기능 추가 시 정상 및 실패 상황의 테스트를 추가한다.
- GitHub Actions에서 테스트와 Docker 빌드를 수행한다.
- main Merge 후 GHCR과 Render를 통해 배포한다.

## 하지 말 것
- 비밀번호, DATABASE_URL, Deploy Hook을 노출하지 않는다.
- 요청 범위 밖의 리팩터링을 하지 않는다.
- 테스트를 삭제하거나 실패를 숨기지 않는다.
- 허락 없이 Commit, Push, Merge하지 않는다.

## 완료 전 확인
- API 계약과 Layer 구조를 지켰는가?
- 기존 테스트와 추가 테스트가 통과하는가?
- DB 변경과 기존 데이터에 미치는 영향을 확인했는가?
- 변경 파일과 테스트 결과를 보고했는가?
