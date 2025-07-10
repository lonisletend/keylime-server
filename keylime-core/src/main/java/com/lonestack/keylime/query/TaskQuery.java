package com.lonestack.keylime.query;

import com.lonestack.keylime.model.Task;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

@Getter
@Setter
public class TaskQuery extends Task implements Serializable {

    private Integer startScheduleTime;

    private Integer endScheduleTime;

}
