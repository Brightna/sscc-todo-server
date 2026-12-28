
"""DB 연결 — engine과 Session을 만드는 곳입니다."""

from collections.abc import Iterator

from sqlalchemy import create_engine, inspect
from sqlalchemy.orm import DeclarativeBase, Session, sessionmaker

from app.config import settings

# echo=True — SQLAlchemy가 실제로 실행하는 SQL을 터미널에 보여 줍니다(2회차와 같다).
engine = create_engine(settings.database_url, echo=True)
SessionLocal = sessionmaker(engine)


class Base(DeclarativeBase):
    pass


def init_db() -> None:
    """테이블을 만들고 기존 TODO 테이블에 마감일 컬럼을 추가한다."""
    from app.models import todo  # noqa: F401

    with engine.begin() as connection:
        if connection.dialect.name == "sqlite":
            connection.exec_driver_sql("BEGIN IMMEDIATE")

        Base.metadata.create_all(connection)
        columns = inspect(connection).get_columns("todo")
        if any(column["name"] == "due_date" for column in columns):
            return

        if connection.dialect.name == "postgresql":
            connection.exec_driver_sql("ALTER TABLE todo ADD COLUMN IF NOT EXISTS due_date DATE")
        else:
            connection.exec_driver_sql("ALTER TABLE todo ADD COLUMN due_date DATE")


def get_session() -> Iterator[Session]:
    """요청 하나에 Session 하나 — 요청이 끝나면 닫는다 (FastAPI의 Depends로 쓴다)."""
    with SessionLocal() as session:
        yield session
