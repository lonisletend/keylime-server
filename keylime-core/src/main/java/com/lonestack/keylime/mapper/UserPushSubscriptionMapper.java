package com.lonestack.keylime.mapper;

import com.lonestack.keylime.model.UserPushSubscription;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface UserPushSubscriptionMapper {
    int upsert(UserPushSubscription subscription);

    List<UserPushSubscription> listByUserId(@Param("userId") Long userId);

    UserPushSubscription getByUserIdAndEndpointHash(@Param("userId") Long userId,
                                                    @Param("endpointHash") String endpointHash);

    int deleteByUserIdAndEndpointHash(@Param("userId") Long userId,
                                      @Param("endpointHash") String endpointHash);

    int deleteByIdAndUserId(@Param("id") Long id, @Param("userId") Long userId);

    int deleteById(@Param("id") Long id);
}
