package com.lonestack.keylime.query;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.lonestack.keylime.model.Plan;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

@Getter
@Setter
public class PlanQuery extends Plan implements Serializable {

    private List<Integer> statusList;

}
