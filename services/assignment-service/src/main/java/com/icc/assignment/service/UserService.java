package com.icc.assignment.service;

import com.icc.assignment.dto.UserResponse;
import com.icc.assignment.dto.UserSummaryResponse;
import com.icc.assignment.mapper.UserMapper;
import com.icc.assignment.dao.UserDao;
import com.icc.common.error.NotFoundException;
import com.icc.common.jwt.JwtClaims;
import org.springframework.stereotype.Service;

import java.util.List;
import com.icc.assignment.dto.InternalUserResponse;

@Service
public class UserService {

    private final UserDao userDao;
    private final UserMapper userMapper;

    public UserService(UserDao userDao, UserMapper userMapper) {
        this.userDao = userDao;
        this.userMapper = userMapper;
    }

    public UserResponse getMe(JwtClaims claims) {
        return userDao.findById(claims.userId())
                .map(user -> userMapper.toResponse(user, claims.roles()))   // the roles come from the token (D50)
                .orElseThrow(() -> new NotFoundException("User", claims.userId()));
    }

    /**
     * The people with these ServiceNow ids (D44). An id that is not known here (a person who never logged in to ICC) is left out.
     * ICC's own numeric id of the person comes with each answer.
     */
    public List<InternalUserResponse> usersBySn(List<String> serviceNowIds) {
        if (serviceNowIds == null || serviceNowIds.isEmpty()) {
            return List.of();
        }
        return userDao.findByExternalIds(serviceNowIds).stream()
                .map(userMapper::toInternal)
                .toList();
    }

    /** The people with these ICC ids (D44): the other services need the ServiceNow id of a person to write them into a record. */
    public List<InternalUserResponse> usersById(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        return userDao.findByIds(ids).stream()
                .map(userMapper::toInternal)
                .toList();
    }

    public List<UserSummaryResponse> listUsers() {
        return userDao.findAllOrderedById().stream()
                .map(userMapper::toSummary)
                .toList();
    }
}
