
import re
from datetime import date

from pydantic import BaseModel, ConfigDict, Field, field_validator
from pydantic.json_schema import SkipJsonSchema

from app.models.todo import TodoPriority


class TodoDueDateInput(BaseModel):
    due_date: date | None = None

    @field_validator("due_date", mode="before")
    @classmethod
    def validate_due_date_format(cls, value: object) -> object:
        if value is None:
            return None
        if not isinstance(value, str) or not re.fullmatch(r"[0-9]{4}-[0-9]{2}-[0-9]{2}", value):
            raise ValueError("due_date must use YYYY-MM-DD")
        return value


class TodoCreate(TodoDueDateInput):
    title: str
    priority: TodoPriority = "normal"


class TodoUpdate(TodoDueDateInput):
    title: str | None = None
    completed: bool | None = None
    priority: TodoPriority | SkipJsonSchema[None] = Field(default_factory=lambda: None)

    @field_validator("priority")
    @classmethod
    def reject_null_priority(cls, value: TodoPriority | None) -> TodoPriority:
        if value is None:
            raise ValueError("priority must be low, normal, or high")
        return value


class TodoResponse(BaseModel):
    model_config = ConfigDict(from_attributes=True)

    id: int
    title: str
    completed: bool
    created_at: str
    due_date: date | None
    priority: TodoPriority
