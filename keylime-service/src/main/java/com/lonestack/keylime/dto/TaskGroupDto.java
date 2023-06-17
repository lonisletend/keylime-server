package com.lonestack.keylime.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TaskGroupDto {

    List<TaskDto> awaitTaskList;

    List<TaskDto> finishedTaskList;

}
