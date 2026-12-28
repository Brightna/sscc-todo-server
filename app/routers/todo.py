from fastapi import APIRouter, Depends, HTTPException
from sqlalchemy.orm import Session

from app.database import get_session
from app.repositories.todo_repository import TodoRepository
from app.services.todo_service import (
    TodoService,
    InvalidTitleError,
    PastDueDateError,
    TodoNotFoundError,
)
from app.schemas.todo import TodoResponse, TodoCreate, TodoUpdate


router = APIRouter(prefix="/todos", tags=["todos"])


def get_service(session: Session = Depends(get_session)) -> TodoService:
    return TodoService(TodoRepository(session))


@router.get("", response_model=list[TodoResponse])
def list_todos(service: TodoService = Depends(get_service)):
    return service.list_todos()


@router.post("", status_code=201, response_model=TodoResponse)
def create_todo(body: TodoCreate, service: TodoService = Depends(get_service)):
    try:
        return service.create_todo(
            body.title, due_date=body.due_date, priority=body.priority
        )
    except PastDueDateError:
        raise HTTPException(status_code=400, detail="마감일은 오늘이나 그 뒤로 정하세요")
    except InvalidTitleError:
        raise HTTPException(status_code=400, detail="제목을 입력하세요")


@router.patch("/{todo_id}", response_model=TodoResponse)
def update_todo(
    todo_id: int,
    body: TodoUpdate,
    service: TodoService = Depends(get_service),
):
    try:
        return service.update_todo(
            todo_id,
            title=body.title,
            completed=body.completed,
            due_date=body.due_date,
            priority=body.priority,
        )
    except PastDueDateError:
        raise HTTPException(status_code=400, detail="마감일은 오늘이나 그 뒤로 정하세요")
    except InvalidTitleError:
        raise HTTPException(status_code=400, detail="제목을 입력하세요")
    except TodoNotFoundError:
        raise HTTPException(status_code=404, detail="없는 TODO입니다")


@router.delete("/{todo_id}", status_code=204)
def delete_todo(
    todo_id: int,
    service: TodoService = Depends(get_service),
):
    try:
        service.delete_todo(todo_id)
    except TodoNotFoundError:
        raise HTTPException(status_code=404, detail="없는 TODO입니다")
