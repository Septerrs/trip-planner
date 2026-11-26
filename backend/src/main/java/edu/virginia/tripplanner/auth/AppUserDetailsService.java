package edu.virginia.tripplanner.auth;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class AppUserDetailsService implements UserDetailsService {

    private final UserRepository users;

    public AppUserDetailsService(UserRepository users) {
        this.users = users;
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        return users.findCredentialsByEmail(AuthService.normalizeEmail(email))
                .map(c -> new AppUserPrincipal(c.userId(), c.email(), c.passwordHash()))
                .orElseThrow(() -> new UsernameNotFoundException("No user with that email"));
    }
}