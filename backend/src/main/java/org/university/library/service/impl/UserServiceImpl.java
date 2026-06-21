package org.university.library.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.university.library.common.BizException;
import org.university.library.dto.UserDtos;
import org.university.library.entity.User;
import org.university.library.mapper.ReaderMapper;
import org.university.library.mapper.UserMapper;
import org.university.library.service.UserService;
import org.university.library.utils.PasswordPolicy;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Set;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {
    private final PasswordEncoder passwordEncoder;
    private final ReaderMapper readerMapper;
    private static final Set<String> VALID_ACCOUNT_STATUSES = Set.of("正常", "锁定", "禁用");

    @Override
    public Page<User> search(long pageNo, long pageSize, String username, Long roleId, String status) {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<User>()
                .like(StringUtils.hasText(username), User::getUsername, username)
                .eq(roleId != null, User::getRoleId, roleId)
                .eq(StringUtils.hasText(status), User::getAccountStatus, status)
                .orderByDesc(User::getCreatedAt);
        Page<User> page = page(new Page<>(pageNo, pageSize), wrapper);
        page.getRecords().forEach(item -> item.setPasswordHash(null));
        return page;
    }

    @Override
    @Transactional
    public void createUser(UserDtos.UserCreateRequest request) {
        if (lambdaQuery().eq(User::getUsername, request.username()).count() > 0) {
            throw new BizException("用户名已存在，请更换");
        }
        PasswordPolicy.validate(request.password());
        User user = new User();
        user.setUsername(request.username());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        // 校验关联读者是否存在，防止产生指向不存在的读者的外键
        String linkedReaderCardNo = StringUtils.hasText(request.linkedReaderCardNo()) ? request.linkedReaderCardNo() : null;
        if (linkedReaderCardNo != null && readerMapper.selectById(linkedReaderCardNo) == null) {
            throw new BizException("关联读者不存在，请检查借书证号：" + linkedReaderCardNo);
        }
        user.setLinkedReaderCardNo(linkedReaderCardNo);
        user.setRoleId(request.roleId());
        String createStatus = StringUtils.hasText(request.accountStatus()) ? request.accountStatus() : "正常";
        if (!VALID_ACCOUNT_STATUSES.contains(createStatus)) {
            throw new BizException("无效的账户状态：" + createStatus + "，有效值为：正常、锁定、禁用");
        }
        user.setAccountStatus(createStatus);
        user.setLoginFailedCount(0);
        user.setMustChangePassword(false);
        if (!save(user)) {
            throw new BizException("用户数据写入失败，请重试");
        }
    }

    @Override
    @Transactional
    public void updateUser(Long userId, UserDtos.UserUpdateRequest request) {
        User user = getById(userId);
        if (user == null) {
            throw new BizException("用户不存在");
        }
        user.setUsername(request.username());
        // 校验关联读者是否存在
        String linkedReaderCardNo = StringUtils.hasText(request.linkedReaderCardNo()) ? request.linkedReaderCardNo() : null;
        if (linkedReaderCardNo != null && readerMapper.selectById(linkedReaderCardNo) == null) {
            throw new BizException("关联读者不存在，请检查借书证号：" + linkedReaderCardNo);
        }
        user.setLinkedReaderCardNo(linkedReaderCardNo);
        user.setRoleId(request.roleId());
        String updateStatus = StringUtils.hasText(request.accountStatus()) ? request.accountStatus() : "正常";
        if (!VALID_ACCOUNT_STATUSES.contains(updateStatus)) {
            throw new BizException("无效的账户状态：" + updateStatus + "，有效值为：正常、锁定、禁用");
        }
        user.setAccountStatus(updateStatus);
        if (!"锁定".equals(user.getAccountStatus())) {
            user.setLockedUntil(null);
        }
        if (!updateById(user)) {
            throw new BizException("用户数据未更新，请刷新后重试");
        }
    }

    @Override
    @Transactional
    public void disable(Long userId) {
        User user = getById(userId);
        if (user == null) {
            throw new BizException("用户不存在");
        }
        user.setAccountStatus("禁用");
        if (!updateById(user)) {
            throw new BizException("用户数据未更新，请刷新后重试");
        }
    }

    @Override
    @Transactional
    public String resetPassword(Long userId) {
        User user = getById(userId);
        if (user == null) {
            throw new BizException("用户不存在");
        }
        String temporaryPassword = PasswordPolicy.generateTemporaryPassword();
        user.setPasswordHash(passwordEncoder.encode(temporaryPassword));
        user.setLoginFailedCount(0);
        user.setLockedUntil(null);
        user.setAccountStatus("正常");
        user.setMustChangePassword(true);
        if (!updateById(user)) {
            throw new BizException("用户数据未更新，请刷新后重试");
        }
        return temporaryPassword;
    }
}
