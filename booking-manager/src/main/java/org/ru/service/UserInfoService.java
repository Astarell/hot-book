package org.ru.service;

import lombok.RequiredArgsConstructor;
import org.ru.model.UserInfoDetails;
import org.ru.model.entity.UserEntity;
import org.ru.repository.UserInfoRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UserInfoService implements UserDetailsService {

    private final UserInfoRepository repository;

    @Override
    public UserDetails loadUserByUsername(String userId) throws UsernameNotFoundException {
        UserEntity user = repository.findById(Long.valueOf(userId))
                .orElseThrow(() -> new UsernameNotFoundException("User with id could not be found: " + userId));

        return new UserInfoDetails(user);
    }
}
