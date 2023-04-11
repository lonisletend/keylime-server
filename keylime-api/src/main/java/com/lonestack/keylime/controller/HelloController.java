package com.lonestack.keylime.controller;

import com.lonestack.keylime.common.Result;
import com.lonestack.keylime.model.User;
import com.lonestack.keylime.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.concurrent.TimeUnit;

@Slf4j
@RestController
@RequestMapping("/test")
@RequiredArgsConstructor
public class HelloController {

    private final UserService userService;

    private final StringRedisTemplate stringRedisTemplate;

    @GetMapping("/hello")
    Object hello(){
        return "hello world~";
    }

    @GetMapping("/getUser/{id}")
    Result<User> getUser(@PathVariable Long id) {
        log.info("getUser, id={}", id);
        return userService.getUserById(id);
    }

    @GetMapping("/redisTest")
    Object redisTest(){
        stringRedisTemplate.opsForValue().set("aaa", "111", 10, TimeUnit.SECONDS);
        log.info(stringRedisTemplate.opsForValue().get("aaa"));
        return "redisTest~";
    }
}
