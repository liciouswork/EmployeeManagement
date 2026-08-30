package com.example.employeemanagement.security;

import com.example.employeemanagement.entity.UserCredential;
import com.example.employeemanagement.repository.UserCredentialRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final UserCredentialRepository userCredentialRepository;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        UserCredential credential = userCredentialRepository.findActiveByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException(
                        "no active user found with username: " + username));
        return new CustomUserDetails(credential);
    }
}
