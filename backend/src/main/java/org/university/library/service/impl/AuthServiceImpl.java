package org.university.library.service.impl;

import org.university.library.common.BizException;
import org.university.library.dto.AuthDtos;
import org.university.library.entity.AuditLog;
import org.university.library.entity.Reader;
import org.university.library.entity.ReaderType;
import org.university.library.entity.Role;
import org.university.library.entity.User;
import org.university.library.mapper.AuditLogMapper;
import org.university.library.mapper.ReaderMapper;
import org.university.library.mapper.ReaderTypeMapper;
import org.university.library.mapper.RoleMapper;
import org.university.library.mapper.UserMapper;
import org.university.library.security.TokenBlacklistService;
import org.university.library.security.LoginUser;
import org.university.library.service.AuthService;
import org.university.library.service.SysConfigService;
import org.university.library.utils.HttpUtil;
import org.university.library.utils.JwtUtil;
import org.university.library.utils.PasswordUtil;
import org.university.library.utils.PasswordPolicy;
import org.university.library.utils.SecurityUtil;
import org.university.library.vo.LoginVO;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {
    private final UserMapper userMapper;
    private final RoleMapper roleMapper;
    private final ReaderMapper readerMapper;
    private final ReaderTypeMapper readerTypeMapper;
    private final AuditLogMapper auditLogMapper;
    private final SysConfigService sysConfigService;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final TokenBlacklistService tokenBlacklistService;
    private final ObjectMapper objectMapper;

    /** 中国大陆身份证号正则 */
    private static final Pattern ID_CARD_PATTERN = Pattern.compile("^[1-9]\\d{5}(19|20)\\d{2}(0[1-9]|1[0-2])(0[1-9]|[12]\\d|3[01])\\d{3}[\\dXx]$");
    /** 11 位电话号码正则 */
    private static final Pattern PHONE_PATTERN = Pattern.compile("^\\d{11}$");

    /**
     * 用户自主注册 — 同时创建读者和用户记录。
     * 默认角色为"读者"（role_id=3），默认读者类型为"学生"（reader_type_id=1）。
     */
    @Override
    @Transactional
    public void register(AuthDtos.RegisterRequest request) {
        // 校验用户名唯一
        if (userMapper.selectByUsername(request.username()) != null) {
            throw new BizException("用户名已被注册，请更换");
        }
        // 校验密码强度
        PasswordPolicy.validate(request.password());
        // 校验身份证号格式
        if (!ID_CARD_PATTERN.matcher(request.idCardNo()).matches()) {
            throw new BizException("身份证号格式不正确，请输入 18 位有效身份证号");
        }
        validatePhone(request.phone());
        // 校验身份证号未被注册
        if (readerMapper.countByIdCardNo(request.idCardNo()) > 0) {
            throw new BizException("该身份证号已被注册");
        }

        // 查找默认读者类型（优先按名称"学生"查找，找不到则取第一条）
        ReaderType defaultReaderType = readerTypeMapper.selectOne(
                new LambdaQueryWrapper<ReaderType>().eq(ReaderType::getTypeName, "学生"));
        if (defaultReaderType == null) {
            defaultReaderType = readerTypeMapper.selectOne(
                    new LambdaQueryWrapper<ReaderType>().last("LIMIT 1"));
        }
        if (defaultReaderType == null) {
            throw new BizException("系统未配置读者类型，请联系管理员先创建读者类型");
        }
        // 查找默认读者角色（优先按名称"读者"查找，找不到则取第一条）
        Role defaultReaderRole = roleMapper.selectOne(
                new LambdaQueryWrapper<Role>().eq(Role::getRoleName, "读者"));
        if (defaultReaderRole == null) {
            defaultReaderRole = roleMapper.selectOne(
                    new LambdaQueryWrapper<Role>().last("LIMIT 1"));
        }
        if (defaultReaderRole == null) {
            throw new BizException("系统未配置角色，请联系管理员先创建角色");
        }

        // 创建读者记录
        Reader reader = new Reader();
        reader.setReaderCardNo(generateReaderCardNo());
        reader.setReaderName(request.readerName());
        reader.setGender(request.gender());
        reader.setDepartment(request.department());
        reader.setPhone(request.phone());
        reader.setIdCardNo(request.idCardNo());
        reader.setReaderTypeId(defaultReaderType.getReaderTypeId());
        reader.setIssueDate(LocalDate.now());
        if (defaultReaderType.getValidYears() != null && defaultReaderType.getValidYears() > 0) {
            reader.setExpireDate(LocalDate.now().plusYears(defaultReaderType.getValidYears()));
        } else {
            reader.setExpireDate(LocalDate.now().plusYears(4));
        }
        reader.setReaderStatus("正常");
        if (readerMapper.insert(reader) != 1) {
            throw new BizException("读者注册数据写入失败");
        }

        // 创建用户记录
        User user = new User();
        user.setUsername(request.username());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setLinkedReaderCardNo(reader.getReaderCardNo());
        user.setRoleId(defaultReaderRole.getRoleId());
        user.setAccountStatus("正常");
        user.setLoginFailedCount(0);
        user.setMustChangePassword(false);
        if (userMapper.insert(user) != 1) {
            throw new BizException("用户注册数据写入失败");
        }
    }

    /** 生成唯一借书证号：R + 年份 + 4位序号 */
    private String generateReaderCardNo() {
        String prefix = "R" + LocalDate.now().getYear();
        long count = readerMapper.selectCount(
                new LambdaQueryWrapper<Reader>().likeRight(Reader::getReaderCardNo, prefix));
        String candidate;
        do {
            count++;
            candidate = prefix + String.format("%04d", count);
        } while (readerMapper.selectById(candidate) != null);
        return candidate;
    }

    private void validatePhone(String phone) {
        if (phone != null && !phone.isBlank() && !PHONE_PATTERN.matcher(phone).matches()) {
            throw new BizException("电话号码格式不正确，请输入 11 位数字");
        }
    }

    @Override
    @Transactional
    public LoginVO login(AuthDtos.LoginRequest request, HttpServletRequest httpRequest) {
        User user = userMapper.selectByUsername(request.username());
        if (user == null) {
            throw new BizException(401, "用户名或密码错误");
        }

        LocalDateTime now = LocalDateTime.now();
        if ("锁定".equals(user.getAccountStatus()) && user.getLockedUntil() != null && user.getLockedUntil().isAfter(now)) {
            throw new BizException(423, "账户已锁定，到期时间：" + user.getLockedUntil());
        }
        if ("禁用".equals(user.getAccountStatus())) {
            throw new BizException(403, "账户已禁用");
        }
        if ("锁定".equals(user.getAccountStatus()) && user.getLockedUntil() != null && !user.getLockedUntil().isAfter(now)) {
            user.setAccountStatus("正常");
            user.setLoginFailedCount(0);
            user.setLockedUntil(null);
        }

        String hash = user.getPasswordHash();
        boolean bcrypt = PasswordUtil.isBcrypt(hash);
        boolean salted = PasswordUtil.isSaltedSha256(hash);
        boolean matched;
        if (bcrypt) {
            matched = passwordEncoder.matches(request.password(), hash);
        } else if (salted) {
            matched = PasswordUtil.verifySaltedHash(request.password(), hash);
        } else {
            matched = PasswordUtil.sha256Hex(request.password()).equals(hash);
        }

        if (!matched) {
            int limit = sysConfigService.intValue("login_failed_limit", 5);
            int lockMinutes = sysConfigService.intValue("account_lock_minutes", 30);
            int failed = (user.getLoginFailedCount() == null ? 0 : user.getLoginFailedCount()) + 1;
            user.setLoginFailedCount(failed);
            if (failed >= limit) {
                user.setAccountStatus("锁定");
                user.setLockedUntil(now.plusMinutes(lockMinutes));
            }
            if (userMapper.updateById(user) != 1) {
                throw new BizException("登录失败次数更新失败");
            }
            throw new BizException(401, failed >= limit ? "登录失败次数过多，账户已锁定" : "用户名或密码错误");
        }

        Role role = roleMapper.selectById(user.getRoleId());
        String roleName = role == null ? "读者" : role.getRoleName();
        List<String> permissions = parsePermissions(role);
        if (!bcrypt) {
            user.setPasswordHash(passwordEncoder.encode(request.password()));
        }
        // 仅当账户因锁定而自动解锁时才恢复为正常，禁用账户不能通过登录恢复
        if (!"禁用".equals(user.getAccountStatus())) {
            user.setAccountStatus("正常");
        }
        user.setLoginFailedCount(0);
        user.setLockedUntil(null);
        if (userMapper.updateById(user) != 1) {
            throw new BizException("用户状态更新失败");
        }

        long timeoutMinutes = sysConfigService.intValue("session_timeout_minutes", 30);
        String token = jwtUtil.createToken(user.getUsername(), Map.of(
                "userId", user.getUserId(),
                "roleName", roleName,
                "readerCardNo", user.getLinkedReaderCardNo() == null ? "" : user.getLinkedReaderCardNo()
        ));

        AuditLog log = new AuditLog();
        log.setOperatorUserId(user.getUserId());
        log.setOperationType("登录");
        log.setIpAddress(HttpUtil.clientIp(httpRequest));
        log.setOperationSummary("用户 " + user.getUsername() + " 登录系统");
        if (auditLogMapper.insert(log) != 1) {
            throw new BizException("登录日志写入失败");
        }

        return new LoginVO(token, user.getUserId(), user.getUsername(), roleName, permissions, user.getLinkedReaderCardNo(), timeoutMinutes * 60, Boolean.TRUE.equals(user.getMustChangePassword()));
    }

    private List<String> parsePermissions(Role role) {
        if (role == null || role.getPermissionList() == null || role.getPermissionList().isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(role.getPermissionList(), new TypeReference<List<String>>() {
            });
        } catch (Exception e) {
            return List.of();
        }
    }

    @Override
    public LoginVO currentSession() {
        LoginUser current = SecurityUtil.currentUser();
        if (current == null) {
            throw new BizException(401, "未登录");
        }
        List<String> permissions = current.getAuthorities().stream()
                .map(authority -> authority.getAuthority())
                .toList();
        long timeoutMinutes = sysConfigService.intValue("session_timeout_minutes", 30);
        return new LoginVO(null, current.getUserId(), current.getUsername(), current.getRoleName(),
                permissions, current.getLinkedReaderCardNo(), timeoutMinutes * 60, current.getMustChangePassword());
    }

    @Override
    public void logout(HttpServletRequest httpRequest) {
        // 将 Cookie 中的当前 Token 加入黑名单，防止登出后继续使用。
        if (httpRequest.getCookies() != null) {
            for (jakarta.servlet.http.Cookie cookie : httpRequest.getCookies()) {
                if ("auth_token".equals(cookie.getName())) {
                    try {
                        long expiresAt = jwtUtil.parse(cookie.getValue()).getExpiration().getTime();
                        tokenBlacklistService.blacklist(cookie.getValue(), expiresAt);
                    } catch (Exception ignored) {
                        // Token 已过期则无需加入黑名单。
                    }
                    break;
                }
            }
        }
    }

    @Override
    @Transactional
    public void changePassword(AuthDtos.ChangePasswordRequest request) {
        Long userId = SecurityUtil.currentUserId();
        if (userId == null) {
            throw new BizException(401, "未登录");
        }
        User user = userMapper.selectById(userId);
        String hash = user.getPasswordHash();
        boolean bcrypt = PasswordUtil.isBcrypt(hash);
        boolean salted = PasswordUtil.isSaltedSha256(hash);
        boolean matched;
        if (bcrypt) {
            matched = passwordEncoder.matches(request.oldPassword(), hash);
        } else if (salted) {
            matched = PasswordUtil.verifySaltedHash(request.oldPassword(), hash);
        } else {
            matched = PasswordUtil.sha256Hex(request.oldPassword()).equalsIgnoreCase(hash);
        }
        if (!matched) {
            throw new BizException("原密码错误");
        }
        PasswordPolicy.validate(request.newPassword());
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        user.setMustChangePassword(false);
        if (userMapper.updateById(user) != 1) {
            throw new BizException("用户状态更新失败");
        }
    }

}
