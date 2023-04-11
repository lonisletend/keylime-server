package com.lonestack.keylime.service.impl;

import com.alibaba.fastjson.JSON;
import com.lonestack.keylime.service.UserService;
import com.lonestack.keylime.common.Result;
import com.lonestack.keylime.mapper.UserMapper;
import com.lonestack.keylime.model.User;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserMapper userMapper;

    private final RedisTemplate redisTemplate;

    @Override
    public Result<User> getUserById(Long userId) {
        String key = "user-" + userId;
        ValueOperations<String, User> operations = redisTemplate.opsForValue();
        User user = operations.get(key);
        log.info("cached user: {}", JSON.toJSONString(user));
        if (user != null) {
            return new Result<>(user);
        }
        user = userMapper.selectByPrimaryKey(userId);
        if (user != null) {
            operations.set("user-" + user.getId(), user, 20, TimeUnit.SECONDS);
        }
        return new Result<>(user);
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
