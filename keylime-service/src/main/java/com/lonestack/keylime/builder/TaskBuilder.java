package com.lonestack.keylime.builder;

import com.lonestack.keylime.dto.TaskDto;
import com.lonestack.keylime.enums.TaskEnum;
import com.lonestack.keylime.model.Task;
import com.lonestack.keylime.tools.BeanUtil;

import java.util.Objects;

public class TaskBuilder {

    private TaskDto taskDto;

    public TaskBuilder(TaskDto taskDto) {
        this.taskDto = taskDto;
    }

    public Task buildNewTask() {
        Task task = BeanUtil.copy(taskDto, Task::new);
        if (Objects.isNull(task.getContent())) {
            task.setContent("");
        }
        task.setStatus(TaskEnum.Status.AWAIT.getKey());
        task.setComplTime(0L);
        return task;

    }

}
