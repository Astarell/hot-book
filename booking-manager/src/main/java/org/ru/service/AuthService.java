package org.ru.service;

import lombok.RequiredArgsConstructor;
import org.ru.model.dto.AuthInfoDto;
import org.ru.model.dto.UserRegisterRequestDto;
import org.ru.model.entity.UserEntity;
import org.ru.security.JwtService;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.ru.model.enums.UserRole.ROLE_USER;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final UserService userService;

    public String authenticateAndGetToken(@NonNull String email,
                                          @NonNull String password) {
        UserEntity userEntity = userService.findUserByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("Пользователь не найден"));
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(String.valueOf(userEntity.getId()), password)
        );
        if (authentication.isAuthenticated()) {
            return jwtService.generateToken(String.valueOf(userEntity.getId()),
                    userEntity.getRoles().stream().map(Enum::name).toList());
        } else {
            throw new UsernameNotFoundException("Пользователь не найден");
        }
    }

    @Transactional
    public AuthInfoDto registerUser(@NonNull UserRegisterRequestDto userInfo) {
        userService.signUpUser(userInfo.username(), userInfo.email(), userInfo.password(), List.of(ROLE_USER));
        return new AuthInfoDto("Успешная регистрация", authenticateAndGetToken(userInfo.email(), userInfo.password()));
    }
}
