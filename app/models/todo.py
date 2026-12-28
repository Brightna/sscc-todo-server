
from datetime import date
from typing import Literal

from sqlalchemy import String
from sqlalchemy.orm import Mapped, mapped_column

from app.database import Base

TodoPriority = Literal["low", "normal", "high"]


class Todo(Base):
    __tablename__ = "todo"

    id: Mapped[int] = mapped_column(primary_key=True)
    title: Mapped[str] = mapped_column(String(200))
    completed: Mapped[bool] = mapped_column(default=False)
    created_at: Mapped[str] = mapped_column(String(32))
    due_date: Mapped[date | None]
    priority: Mapped[TodoPriority] = mapped_column(String(10), server_default="normal")
