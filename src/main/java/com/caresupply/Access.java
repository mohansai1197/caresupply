package com.caresupply;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import java.util.Arrays;
import static com.caresupply.Domain.Role.*;

@Component
public class Access {
    private final AppUserRepository users;
    public Access(AppUserRepository users) { this.users = users; }
    public AppUser current() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) throw new AccessDeniedException("Please sign in.");
        return users.findByUsername(auth.getName()).filter(u -> u.enabled)
            .orElseThrow(() -> new AccessDeniedException("Account is unavailable."));
    }
    public AppUser require(Domain.Role... roles) {
        var user = current();
        if (user.role != ADMIN && Arrays.stream(roles).noneMatch(r -> r == user.role))
            throw new AccessDeniedException("Your staff role cannot perform this action.");
        return user;
    }
    public boolean can(Domain.Role... roles) {
        var user = current();
        return user.role == ADMIN || Arrays.asList(roles).contains(user.role);
    }
    public void view(SupplyRequest request) {
        var user = current();
        if (user.role == REQUESTER && !request.requester.id.equals(user.id))
            throw new AccessDeniedException("You can view only your own department requests.");
        if (user.role == APPROVER && !request.department.equals(user.department))
            throw new AccessDeniedException("This request belongs to another department.");
    }
}
