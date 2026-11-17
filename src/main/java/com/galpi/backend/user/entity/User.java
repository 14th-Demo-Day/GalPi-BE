package com.galpi.backend.user.entity;

import com.galpi.backend.global.common.BaseTimeEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 회원. {@code user}는 예약어라 테이블명은 {@code users}.
 */
@Getter
@Entity
@Table(name = "users")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class User extends BaseTimeEntity {

    public static final int LOGIN_ID_MAX_LENGTH = 20;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = LOGIN_ID_MAX_LENGTH)
    private String loginId;

    /** BCrypt 해시 */
    @Column(nullable = false, length = 100)
    private String password;

    private User(String loginId, String encodedPassword) {
        this.loginId = loginId;
        this.password = encodedPassword;
    }

    public static User create(String loginId, String encodedPassword) {
        return new User(loginId, encodedPassword);
    }

    public void changePassword(String encodedPassword) {
        this.password = encodedPassword;
    }
}
