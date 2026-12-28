package com.lonestack.keylime.service;

import com.lonestack.keylime.common.Result;
import com.lonestack.keylime.dto.RecurringTaskDeleteRequest;
import com.lonestack.keylime.dto.RecurringTaskDto;

import java.util.List;

public interface RecurringTaskService {

    Result<List<RecurringTaskDto>> list(Long userId, Long planId, Integer status);

    Result<RecurringTaskDto> add(Long userId, RecurringTaskDto dto);

    Result<RecurringTaskDto> update(Long userId, RecurringTaskDto dto);

    Result<RecurringTaskDto> toggle(Long userId, Long id);

    Result<Void> delete(Long userId, RecurringTaskDeleteRequest request);

    Result<Integer> generateNow(Long userId, Long id);

    int generateAllActive();
}
