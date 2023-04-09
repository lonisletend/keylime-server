package com.lonestack.keylime.service.impl;

import com.lonestack.keylime.service.UserService;
import com.lonestack.keylime.common.Result;
import com.lonestack.keylime.mapper.UserMapper;
import com.lonestack.keylime.model.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class UserServiceImpl implements UserService {

    Logger logger = LoggerFactory.getLogger(UserServiceImpl.class);


    @Autowired
    UserMapper userMapper;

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
