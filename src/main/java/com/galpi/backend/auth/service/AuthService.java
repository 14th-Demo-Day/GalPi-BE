package com.galpi.backend.auth.service;

import com.galpi.backend.auth.dto.LoginRequest;
import com.galpi.backend.auth.dto.LoginResponse;
import com.galpi.backend.auth.dto.SignupRequest;
import com.galpi.backend.auth.dto.SignupResponse;
import com.galpi.backend.global.error.BusinessException;
import com.galpi.backend.global.error.ErrorCode;
import com.galpi.backend.global.security.JwtProvider;
import com.galpi.backend.user.entity.User;
import com.galpi.backend.user.repository.UserRepository;
import com.galpi.backend.user.service.PasswordPolicy;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtProvider jwtProvider;

    @Transactional
    public SignupResponse signup(SignupRequest request) {
        PasswordPolicy.validate(request.password());
        if (userRepository.existsByLoginId(request.loginId())) {
            throw new BusinessException(ErrorCode.DUPLICATE_LOGIN_ID);
        }
        try {
            User user = userRepository.saveAndFlush(
                    User.create(request.loginId(), passwordEncoder.encode(request.password())));
            return new SignupResponse(user.getId());
        } catch (DataIntegrityViolationException e) {
            // 동시에 같은 아이디로 가입한 경우 (unique 제약)
            throw new BusinessException(ErrorCode.DUPLICATE_LOGIN_ID);
        }
    }

    /** 보안상 아이디 없음과 비밀번호 불일치를 구분하지 않는다. */
    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        User user = userRepository.findByLoginId(request.loginId())
                .filter(found -> passwordEncoder.matches(request.password(), found.getPassword()))
                .orElseThrow(() -> new BusinessException(ErrorCode.LOGIN_FAILED));
        return LoginResponse.bearer(jwtProvider.createAccessToken(user.getId()));
    }
}
