
"""API 계약 테스트 — 2회차 README의 API 계약을 그대로 시험한다.

구조를 바꿔도(리팩터링) 밖에서 보는 동작은 그대로여야 한다.
이 테스트가 그 약속을 지킨다.
화면(onboarding-todo-web)은 이 계약만 믿고 API를 부른다.
"""


from datetime import date, timedelta

import pytest


def create(client, title):
    return client.post("/todos", json={"title": title})


def test_health(client):
    r = client.get("/")
    assert r.status_code == 200
    assert r.json()["status"] == "ok"


def test_list_is_empty_at_first(client):
    assert client.get("/todos").json() == []


def test_create_strips_title(client):
    r = create(client, "  공부하기 ")
    assert r.status_code == 201
    body = r.json()
    assert body["title"] == "공부하기"
    assert body["completed"] is False
    assert isinstance(body["id"], int)


def test_create_blank_title_is_400(client):
    assert create(client, "   ").status_code == 400


def test_list_is_newest_first(client):
    create(client, "첫째")
    create(client, "둘째")
    assert [t["title"] for t in client.get("/todos").json()] == ["둘째", "첫째"]


def test_due_date_is_saved_and_listed(client):
    today = date.today()
    tomorrow = (today + timedelta(days=1)).isoformat()
    without_date = create(client, "마감일 없음").json()
    assert without_date["due_date"] is None

    created = client.post("/todos", json={"title": "마감일 있음", "due_date": today.isoformat()})
    assert created.status_code == 201
    assert created.json()["due_date"] == today.isoformat()

    url = f"/todos/{created.json()['id']}"
    updated = client.patch(url, json={"due_date": tomorrow})
    assert updated.status_code == 200
    assert updated.json()["due_date"] == tomorrow
    assert client.patch(url, json={"completed": True}).json()["due_date"] == tomorrow
    assert [todo["due_date"] for todo in client.get("/todos").json()] == [tomorrow, None]
    assert client.patch("/todos/99999", json={"due_date": tomorrow}).status_code == 404


@pytest.mark.parametrize(
    ("value", "status"),
    [
        ((date.today() - timedelta(days=1)).isoformat(), 400),
        ("2099-1-01", 422),
        ("2099-02-30", 422),
    ],
)
def test_invalid_due_date_is_rejected(client, value, status):
    todo = create(client, "공부하기").json()
    assert client.post("/todos", json={"title": "복습하기", "due_date": value}).status_code == status
    assert client.patch(f"/todos/{todo['id']}", json={"due_date": value}).status_code == status
    assert client.get("/todos").json() == [todo]


def test_null_due_date_is_treated_as_omitted(client):
    created = client.post("/todos", json={"title": "공부하기", "due_date": None})
    assert created.status_code == 201
    assert created.json()["due_date"] is None

    url = f"/todos/{created.json()['id']}"
    due_date = (date.today() + timedelta(days=1)).isoformat()
    dated = client.patch(url, json={"due_date": due_date}).json()
    assert dated["due_date"] == due_date

    updated = client.patch(url, json={"due_date": None})
    assert updated.status_code == 200
    assert updated.json() == dated
    assert client.get("/todos").json() == [dated]


def test_priority_defaults_to_normal(client):
    created = create(client, "공부하기")
    assert created.status_code == 201
    assert created.json()["priority"] == "normal"
    assert client.get("/todos").json() == [created.json()]


@pytest.mark.parametrize(
    ("initial", "updated"),
    [("low", "normal"), ("normal", "high"), ("high", "low")],
)
def test_priority_is_saved_and_updated_independently(client, initial, updated):
    created = client.post("/todos", json={"title": "공부하기", "priority": initial})
    assert created.status_code == 201
    todo = created.json()
    assert todo["priority"] == initial

    url = f"/todos/{todo['id']}"
    changed = client.patch(url, json={"priority": updated})
    assert changed.status_code == 200
    assert changed.json() == {**todo, "priority": updated}

    completed = client.patch(url, json={"completed": True})
    assert completed.status_code == 200
    assert client.get("/todos").json() == [
        {**todo, "priority": updated, "completed": True}
    ]


@pytest.mark.parametrize("value", ["urgent", "HIGH", "", None, 1, True, []])
def test_invalid_priority_is_rejected_without_saving(client, value):
    todo = create(client, "공부하기").json()
    assert client.post("/todos", json={"title": "복습하기", "priority": value}).status_code == 422
    assert client.patch(
        f"/todos/{todo['id']}", json={"completed": True, "priority": value}
    ).status_code == 422
    assert client.get("/todos").json() == [todo]


def test_update_priority_on_missing_todo_is_404(client):
    assert client.patch("/todos/99999", json={"priority": "high"}).status_code == 404


def test_priority_openapi_contract(client):
    schemas = client.get("/openapi.json").json()["components"]["schemas"]

    for name in ("TodoCreate", "TodoUpdate", "TodoResponse"):
        schema = schemas[name]
        priority = schema["properties"]["priority"]
        assert priority["type"] == "string"
        assert priority["enum"] == ["low", "normal", "high"]
        assert ("priority" in schema.get("required", [])) == (name == "TodoResponse")

    assert schemas["TodoCreate"]["properties"]["priority"]["default"] == "normal"
    assert "default" not in schemas["TodoUpdate"]["properties"]["priority"]


def test_update_title(client):
    todo_id = create(client, "공부하기").json()["id"]
    r = client.patch(f"/todos/{todo_id}", json={"title": "복습하기"})
    assert r.status_code == 200
    assert r.json()["title"] == "복습하기"


def test_update_completed_keeps_title(client):
    todo_id = create(client, "공부하기").json()["id"]
    r = client.patch(f"/todos/{todo_id}", json={"completed": True})
    assert r.status_code == 200
    assert r.json()["completed"] is True
    assert r.json()["title"] == "공부하기"
    saved = [t for t in client.get("/todos").json() if t["id"] == todo_id]
    assert saved[0]["completed"] is True  # 다시 조회해도 저장되어 있다 (commit)


def test_update_missing_is_404(client):
    assert client.patch("/todos/99999", json={"completed": True}).status_code == 404


def test_delete(client):
    todo_id = create(client, "공부하기").json()["id"]
    assert client.delete(f"/todos/{todo_id}").status_code == 204
    assert todo_id not in [t["id"] for t in client.get("/todos").json()]


def test_delete_missing_is_404(client):
    assert client.delete("/todos/99999").status_code == 404


def test_cors_allows_local_web(client):
    r = client.get("/todos", headers={"Origin": "http://localhost:5500"})
    assert r.headers.get("access-control-allow-origin") == "http://localhost:5500"
