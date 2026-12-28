"""우선순위(priority) 계약. 4회차 심화에서 추가한 기능이라 기본 계약과 파일을 나눠 둔다."""


def test_priority_default_normal(api):
    todo = api.post("/todos", json={"title": "계약 테스트"}).json()
    assert todo["priority"] == "normal"


def test_priority_create_and_patch(api):
    todo = api.post("/todos", json={"title": "계약 테스트", "priority": "low"}).json()
    assert todo["priority"] == "low"
    res = api.patch(f"/todos/{todo['id']}", json={"priority": "high"})
    assert res.status_code == 200
    assert res.json() == {**todo, "priority": "high"}
    res = api.patch(f"/todos/{todo['id']}", json={"completed": True})
    assert res.json()["priority"] == "high"  # 보내지 않은 값은 그대로


def test_priority_wrong_value_422(api):
    todo_id = api.post("/todos", json={"title": "계약 테스트"}).json()["id"]
    for bad in ["urgent", "", "HIGH"]:
        assert api.post("/todos", json={"title": "x", "priority": bad}).status_code == 422, bad
        assert api.patch(f"/todos/{todo_id}", json={"priority": bad}).status_code == 422, bad
