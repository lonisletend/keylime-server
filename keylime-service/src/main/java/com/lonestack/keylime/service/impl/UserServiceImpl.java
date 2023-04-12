package com.lonestack.keylime.service.impl;

import com.lonestack.keylime.common.Result;
import com.lonestack.keylime.mapper.UserMapper;
import com.lonestack.keylime.model.User;
import com.lonestack.keylime.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserMapper userMapper;

    @Override
    public Result<User> getUserById(Long userId) {
        return new Result<>(userMapper.selectByPrimaryKey(userId));
    }

    @Override
    public Result<Boolean> addUser(User user) {
        userMapper.insert(user);
        return new Result<>(true);
    }

    @Override
    public Result<Boolean> batchAddUser(List<User> userList) {
        userMapper.batchInsert(userList);
        return new Result<>(true);
    }
}
