package com.lonestack.keylime.mapper;


import com.lonestack.keylime.model.User;

import java.util.List;

public interface UserMapper {
    int insert(User record);

    int batchInsert(List<User> list);

    User selectByPrimaryKey(Long id);

    User selectByUsername(String username);

    int updateByPrimaryKey(User record);
}