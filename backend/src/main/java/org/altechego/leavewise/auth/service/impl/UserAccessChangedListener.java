package org.altechego.leavewise.auth.service.impl;

import lombok.RequiredArgsConstructor;
import org.altechego.leavewise.auth.service.TokenService;
import org.altechego.leavewise.user.event.UserAccessChangedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class UserAccessChangedListener {

    private final TokenService tokenService;


    @EventListener
    void revokeRefreshTokens(UserAccessChangedEvent event) {
        tokenService.revokeAll(event.userId());
    }
}
