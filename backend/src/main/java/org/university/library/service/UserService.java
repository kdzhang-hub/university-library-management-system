package org.university.library.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import org.university.library.dto.UserDtos;
import org.university.library.entity.User;

public interface UserService extends IService<User> {
    Page<User> search(long pageNo, long pageSize, String username, Long roleId, String status);

    void createUser(UserDtos.UserCreateRequest request);

    void updateUser(Long userId, UserDtos.UserUpdateRequest request);

    void disable(Long userId);

    String resetPassword(Long userId);
}
