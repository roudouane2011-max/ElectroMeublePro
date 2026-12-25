package com.electrofurniture.retail.auth;

import com.electrofurniture.retail.users.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.UUID;

/**
 * Custom UserDetailsService that loads users by username + storeId.
 * storeId is encoded in username as "storeId:username" during auth lookup.
 */
@Service
@RequiredArgsConstructor
public class RetailUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    @Override
    public UserDetails loadUserByUsername(String usernameWithStore) throws UsernameNotFoundException {
        // Format: "storeId:username"
        String[] parts = usernameWithStore.split(":", 2);
        if (parts.length != 2) {
            throw new UsernameNotFoundException("Invalid username format");
        }
        UUID storeId;
        try {
            storeId = UUID.fromString(parts[0]);
        } catch (IllegalArgumentException e) {
            throw new UsernameNotFoundException("Invalid store ID");
        }
        String username = parts[1];

        return userRepository.findByUsernameAndStoreIdAndDeletedAtIsNull(username, storeId)
            .orElseThrow(() -> new UsernameNotFoundException("User not found: " + username));
    }
}
