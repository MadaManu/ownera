package io.github.madamanu.ownable.example.security;

import io.github.madamanu.ownable.spring.security.OwnablePrincipal;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.User;

import java.util.Collection;

/**
 * Application user that implements OwnablePrincipal.
 * This bridges Spring Security with Ownable's authorization system.
 */
public class AppUser extends User implements OwnablePrincipal {

    private final String id;

    public AppUser(String id, String username, String password, Collection<? extends GrantedAuthority> authorities) {
        super(username, password, authorities);
        this.id = id;
    }

    @Override
    public String getId() {
        return id;
    }

    public static AppUser of(String id, String username, String password) {
        return new AppUser(id, username, password, java.util.Collections.emptyList());
    }
}

