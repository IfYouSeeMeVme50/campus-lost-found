package com.campus.lostfound.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campus.lostfound.common.BizException;
import com.campus.lostfound.dto.Dtos;
import com.campus.lostfound.entity.CampusVerification;
import com.campus.lostfound.entity.User;
import com.campus.lostfound.mapper.CampusVerificationMapper;
import com.campus.lostfound.mapper.UserMapper;
import com.campus.lostfound.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserMapper userMapper;
    private final CampusVerificationMapper verificationMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    public Map<String, Object> register(Dtos.RegisterReq req) {
        Long exists = userMapper.selectCount(Wrappers.<User>lambdaQuery().eq(User::getUsername, req.username()));
        if (exists != null && exists > 0) {
            throw new BizException("用户名已存在");
        }
        User user = new User();
        user.setUsername(req.username());
        user.setPassword(passwordEncoder.encode(req.password()));
        user.setNickname(req.nickname() == null || req.nickname().isBlank() ? req.username() : req.nickname());
        user.setRole("STUDENT");
        user.setStatus("ACTIVE");
        userMapper.insert(user);

        if (req.studentNo() != null && !req.studentNo().isBlank()) {
            CampusVerification v = new CampusVerification();
            v.setUserId(user.getId());
            v.setStudentNo(req.studentNo());
            v.setRealName(req.realName());
            v.setCollege(req.college());
            v.setStatus("PENDING");
            verificationMapper.insert(v);
        }
        return tokenPayload(user);
    }

    public Map<String, Object> login(Dtos.LoginReq req) {
        User user = userMapper.selectOne(Wrappers.<User>lambdaQuery().eq(User::getUsername, req.username()));
        if (user == null || !passwordEncoder.matches(req.password(), user.getPassword())) {
            throw new BizException(401, "用户名或密码错误");
        }
        if (!"ACTIVE".equals(user.getStatus())) {
            throw new BizException(403, "账号已被禁用");
        }
        return tokenPayload(user);
    }

    public Map<String, Object> me(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BizException(401, "用户不存在");
        }
        CampusVerification verification = verificationMapper.selectOne(
                Wrappers.<CampusVerification>lambdaQuery()
                        .eq(CampusVerification::getUserId, userId)
                        .orderByDesc(CampusVerification::getId)
                        .last("limit 1"));
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("user", user);
        result.put("verification", verification);
        return result;
    }

    public CampusVerification submitVerification(Long userId, Dtos.VerifyReq req) {
        CampusVerification existing = verificationMapper.selectOne(
                Wrappers.<CampusVerification>lambdaQuery()
                        .eq(CampusVerification::getUserId, userId)
                        .orderByDesc(CampusVerification::getId)
                        .last("limit 1"));
        if (existing == null) {
            existing = new CampusVerification();
            existing.setUserId(userId);
        }
        existing.setStudentNo(req.studentNo());
        existing.setRealName(req.realName());
        existing.setCollege(req.college());
        existing.setStatus("PENDING");
        existing.setRemark(null);
        existing.setUpdatedAt(LocalDateTime.now());
        if (existing.getId() == null) {
            verificationMapper.insert(existing);
        } else {
            verificationMapper.updateById(existing);
        }
        return existing;
    }

    private Map<String, Object> tokenPayload(User user) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("token", jwtUtil.generate(user.getId(), user.getRole()));
        result.put("user", user);
        return result;
    }
}
