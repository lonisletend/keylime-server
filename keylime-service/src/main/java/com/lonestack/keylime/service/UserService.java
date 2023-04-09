package com.lonestack.keylime.service;


import com.lonestack.keylime.common.Result;
import com.lonestack.keylime.model.User;

import java.util.List;

public interface UserService {

    Result<User> getUserById(Long userId);

    Result<Boolean> addUser(User user);

    Result<Boolean> batchAddUser(List<User> userList);
}
