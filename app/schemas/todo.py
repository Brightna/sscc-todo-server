
import re
from datetime import date

from pydantic import BaseModel, ConfigDict, field_validator
from pydantic.json_schema import SkipJsonSchema


class TodoDueDateInput(BaseModel):
    due_date: date | SkipJsonSchema[None] = None

    @field_validator("due_date", mode="before")
    @classmethod
    def validate_due_date_format(cls, value: object) -> object:
        if not isinstance(value, str) or not re.fullmatch(r"[0-9]{4}-[0-9]{2}-[0-9]{2}", value):
            raise ValueError("due_date must use YYYY-MM-DD")
        return value


class TodoCreate(TodoDueDateInput):
    title: str


class TodoUpdate(TodoDueDateInput):
    title: str | None = None
    completed: bool | None = None


class TodoResponse(BaseModel):
    model_config = ConfigDict(from_attributes=True)

    id: int
    title: str
    completed: bool
    created_at: str
    due_date: date | None
