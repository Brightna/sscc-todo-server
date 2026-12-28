from datetime import date, datetime

from app.models.todo import Todo, TodoPriority
from app.repositories.todo_repository import TodoRepository


class InvalidTitleError(Exception):
    """제목이 비어 있다."""


class TodoNotFoundError(Exception):
    """그 id의 TODO가 없다."""


class PastDueDateError(Exception):
    """마감일이 오늘보다 앞선다."""


def validate_due_date(due_date: date) -> None:
    if due_date < date.today():
        raise PastDueDateError()


def clean_title(title: str) -> str:
    title = title.strip()
    if not title:
        raise InvalidTitleError()
    return title


class TodoService:
    def __init__(self, repository: TodoRepository):
        self.repository = repository

    def list_todos(self):
        return self.repository.find_all()

    def create_todo(
        self, title: str, due_date: date | None = None, priority: TodoPriority = "normal"
    ):
        title = clean_title(title)

        if due_date is not None:
            validate_due_date(due_date)

        todo = Todo(
            title=title,
            completed=False,
            created_at=datetime.now().isoformat(timespec="seconds"),
            due_date=due_date,
            priority=priority,
        )

        return self.repository.save(todo)

    def update_todo(
        self,
        todo_id: int,
        title=None,
        completed=None,
        due_date: date | None = None,
        priority: TodoPriority | None = None,
    ):
        todo = self.repository.find_by_id(todo_id)

        if todo is None:
            raise TodoNotFoundError()

        if due_date is not None:
            validate_due_date(due_date)

        if title is not None:
            todo.title = clean_title(title)

        if due_date is not None:
            todo.due_date = due_date

        if completed is not None:
            todo.completed = completed

        if priority is not None:
            todo.priority = priority

        return self.repository.save(todo)

    def delete_todo(self, todo_id: int):
        todo = self.repository.find_by_id(todo_id)

        if todo is None:
            raise TodoNotFoundError()

        self.repository.delete(todo)
