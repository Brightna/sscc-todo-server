package com.sscc.todo.repository;

import java.util.List;

import com.sscc.todo.entity.Todo;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TodoRepository extends JpaRepository<Todo, Integer> {
    List<Todo> findAllByOrderByIdDesc();
}
