"""계약 테스트 준비. 이미 떠 있는 서버에 HTTP로 요청하므로 서버가 어떤 언어로 되어 있든 상관없다.

BASE_URL  테스트할 서버 주소. 없으면 계약 테스트를 건너뛴다. 그래서 pytest만 실행해도 실패하지 않는다
ORIGIN    그 서버가 허용한 화면 주소 (기본값 http://localhost:5500)
"""

import os
from datetime import datetime, timedelta, timezone

import httpx
import pytest

BASE_URL = os.environ.get("BASE_URL")


@pytest.fixture()
def api():
    """요청을 보내는 client. 테스트가 만든 TODO는 끝나면 지워서, 데이터가 있는 DB에서도 돌릴 수 있다."""
    if not BASE_URL:
        pytest.skip("BASE_URL이 없어서 건너뜁니다")
    created = []

    def remember(response):
        if response.request.method == "POST" and response.status_code == 201:
            response.read()
            created.append(response.json()["id"])

    with httpx.Client(base_url=BASE_URL, timeout=60, event_hooks={"response": [remember]}) as client:
        try:
            client.get("/")
        except httpx.ConnectError:
            pytest.exit(f"{BASE_URL} 에 연결할 수 없습니다. 서버를 먼저 실행하세요.", returncode=1)
        yield client
        for todo_id in created:
            client.delete(f"/todos/{todo_id}")


@pytest.fixture()
def origin():
    return os.environ.get("ORIGIN", "http://localhost:5500")


@pytest.fixture()
def day():
    """day(0)은 오늘, day(-1)은 어제. 서버 시간대와 상관없이 한국 날짜로 계산한다."""
    today = datetime.now(timezone(timedelta(hours=9))).date()
    return lambda offset: (today + timedelta(days=offset)).isoformat()
