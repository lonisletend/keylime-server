package com.lonestack.keylime.controller;

import com.lonestack.keylime.service.UserService;
import com.lonestack.keylime.common.Result;
import com.lonestack.keylime.model.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/test")
public class HelloController {

    private static final Logger logger = LoggerFactory.getLogger(HelloController.class);

    @Autowired
    UserService userService;

    @GetMapping("/hello")
    Object hello(){
        return "hello world~";
    }

    @GetMapping("/getUser/{id}")
    Result<User> getUser(@PathVariable Long id) {
        logger.info("getUser, id={}", id);
        return userService.getUserById(id);
    }

}
