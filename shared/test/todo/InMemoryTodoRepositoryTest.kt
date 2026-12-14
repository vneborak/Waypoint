package com.vlad.neborak.waypoint.todo

class InMemoryTodoRepositoryTest : TodoRepositoryContract() {
    override fun createRepository(): TodoRepository = InMemoryTodoRepository()
}
