"""API 계약 테스트. 계약의 내용은 contract/README.md에 있다.

서버를 띄워 두고 실행한다. 서버가 FastAPI든 Spring Boot든 같은 테스트를 쓴다.

    BASE_URL=http://localhost:8000 pytest -v contract/

DB에 이미 데이터가 있을 수 있으므로 테스트가 직접 만든 TODO만 확인한다.
"""

import re


def create(api, **body):
    res = api.post("/todos", json={"title": "계약 테스트", **body})
    assert res.status_code == 201
    return res.json()


def find(api, todo_id):
    """목록에서 다시 찾는다. DB에 저장됐는지 확인할 때 쓴다."""
    res = api.get("/todos")
    assert res.status_code == 200
    return next((t for t in res.json() if t["id"] == todo_id), None)


def test_root_status_and_version(api):
    res = api.get("/")
    assert res.status_code == 200
    assert res.json()["status"] == "ok"
    assert "version" in res.json()  # CD가 배포 완료를 확인할 때 쓴다


# 등록


def test_create_201_and_json_keys(api):
    res = api.post("/todos", json={"title": "계약 테스트"})
    assert res.status_code == 201
    todo = res.json()
    assert {"id", "title", "completed", "created_at", "due_date"} <= todo.keys()
    assert type(todo["id"]) is int
    assert todo["title"] == "계약 테스트"
    assert todo["completed"] is False
    assert todo["due_date"] is None
    assert re.fullmatch(r"\d{4}-\d\d-\d\dT\d\d:\d\d:\d\d", todo["created_at"])
    assert find(api, todo["id"]) == todo


def test_create_trims_title(api):
    assert create(api, title="  공부하기 ")["title"] == "공부하기"


def test_create_blank_title_400(api):
    res = api.post("/todos", json={"title": "   "})
    assert res.status_code == 400
    assert res.json() == {"detail": "제목을 입력하세요"}


def test_create_without_title_422(api):
    res = api.post("/todos", json={"due_date": "2099-01-01"})
    assert res.status_code == 422
    assert "detail" in res.json()


def test_create_with_due_date(api, day):
    todo = create(api, due_date=day(0))  # 오늘도 된다
    assert todo["due_date"] == day(0)
    assert find(api, todo["id"])["due_date"] == day(0)


def test_create_past_due_400(api, day):
    res = api.post("/todos", json={"title": "x", "due_date": day(-1)})
    assert res.status_code == 400
    assert res.json() == {"detail": "마감일은 오늘이나 그 뒤로 정하세요"}


def test_create_bad_date_422(api):
    for bad in ["내일", "", "2099/01/01", "2099-02-30"]:
        res = api.post("/todos", json={"title": "x", "due_date": bad})
        assert res.status_code == 422, bad
        assert "detail" in res.json()


# 목록


def test_list_newest_first(api):
    first, second = create(api)["id"], create(api)["id"]
    ids = [t["id"] for t in api.get("/todos").json()]
    assert ids.index(second) < ids.index(first)


# 수정


def test_patch_title(api):
    todo = create(api)
    res = api.patch(f"/todos/{todo['id']}", json={"title": " 복습하기 "})
    assert res.status_code == 200
    assert res.json() == {**todo, "title": "복습하기"}
    assert api.patch(f"/todos/{todo['id']}", json={"title": " "}).status_code == 400
    assert find(api, todo["id"])["title"] == "복습하기"


def test_patch_completed_keeps_the_rest(api, day):
    todo = create(api, due_date=day(1))
    res = api.patch(f"/todos/{todo['id']}", json={"completed": True})
    assert res.status_code == 200
    assert res.json() == {**todo, "completed": True}
    assert find(api, todo["id"]) == {**todo, "completed": True}
    res = api.patch(f"/todos/{todo['id']}", json={"due_date": None})  # null은 보내지 않은 것으로 본다
    assert res.json() == {**todo, "completed": True}


def test_patch_due_date_and_past_400(api, day):
    todo = create(api)
    res = api.patch(f"/todos/{todo['id']}", json={"due_date": day(1)})
    assert res.status_code == 200
    assert res.json()["due_date"] == day(1)

    res = api.patch(f"/todos/{todo['id']}", json={"title": "바뀌면 안 됨", "due_date": day(-1)})
    assert res.status_code == 400
    assert res.json() == {"detail": "마감일은 오늘이나 그 뒤로 정하세요"}
    assert find(api, todo["id"]) == {**todo, "due_date": day(1)}  # 제목도 그대로


def test_patch_missing_404(api):
    res = api.patch("/todos/999999999", json={"completed": True})
    assert res.status_code == 404
    assert res.json() == {"detail": "없는 TODO입니다"}


# 삭제


def test_delete_204(api):
    todo_id = create(api)["id"]
    res = api.delete(f"/todos/{todo_id}")
    assert res.status_code == 204
    assert res.content == b""
    assert find(api, todo_id) is None


def test_delete_missing_404(api):
    res = api.delete("/todos/999999999")
    assert res.status_code == 404
    assert res.json() == {"detail": "없는 TODO입니다"}


# 화면에서 부를 수 있는가 (CORS)


def test_cors_allows_web(api, origin):
    assert api.get("/todos", headers={"Origin": origin}).headers["access-control-allow-origin"] == origin
    for method in ["POST", "PATCH", "DELETE"]:
        res = api.options(
            "/todos/1",
            headers={
                "Origin": origin,
                "Access-Control-Request-Method": method,
                "Access-Control-Request-Headers": "content-type",
            },
        )
        assert res.status_code == 200
        assert res.headers["access-control-allow-origin"] == origin
        assert method in res.headers["access-control-allow-methods"]
