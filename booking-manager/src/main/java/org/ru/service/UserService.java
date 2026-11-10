package org.ru.service;


import lombok.RequiredArgsConstructor;
import org.ru.handler.exception.UserAlreadyExistsException;
import org.ru.handler.exception.UserNotFoundException;
import org.ru.mapper.UserEntityMapper;
import org.ru.model.dto.UserFullInfoDto;
import org.ru.model.dto.UserPatchRequestDto;
import org.ru.model.entity.UserEntity;
import org.ru.model.enums.UserRole;
import org.ru.repository.UserInfoRepository;
import org.springframework.lang.NonNull;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class UserService {

    private final PasswordEncoder encoder;
    private final UserInfoRepository userInfoRepository;
    private final UserEntityMapper userMapper;

    @Transactional
    public UserFullInfoDto signUpUser(@NonNull String username,
                                      @NonNull String email,
                                      @NonNull String password,
                                      @NonNull List<UserRole> roles) {
        if (userInfoRepository.existsByEmail(email)) {
            throw new UserAlreadyExistsException(email);
        }
        UserEntity userEntity = new UserEntity();
        userEntity.setUsername(username);
        userEntity.setEmail(email);
        userEntity.setPassword(encoder.encode(password));
        userEntity.setRoles(roles);
        userInfoRepository.save(userEntity);

        return userMapper.userEntityToDto(userEntity);
    }

    @Transactional
    public UserFullInfoDto updateUser(@NonNull UserPatchRequestDto patchRequestDto){
        UserEntity userEntity = userInfoRepository.findByEmail(patchRequestDto.email())
                .orElseThrow(() -> new UserNotFoundException("Пользователь с указанным имейл не может быть найден", null));
        if (patchRequestDto.username() != null) {
            userEntity.setUsername(patchRequestDto.username());
        }
        if (patchRequestDto.password() != null) {
            userEntity.setPassword(encoder.encode(patchRequestDto.password()));
        }
        if (patchRequestDto.roles() != null) {
            userEntity.setRoles(patchRequestDto.roles());
        }
        userInfoRepository.save(userEntity);

        return userMapper.userEntityToDto(userEntity);
    }

    @Transactional
    public void deleteUserById(@NonNull Long id){
        UserEntity userEntity = userInfoRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException(id));
        userInfoRepository.delete(userEntity);
    }

    @Transactional(readOnly = true)
    public Optional<UserEntity> findUserById(@NonNull Long id){
        return userInfoRepository.findById(id);
    }

    @Transactional(readOnly = true)
    public Optional<UserEntity> findUserByEmail(@NonNull String email){
        return userInfoRepository.findByEmail(email);
    }
}
