package com.hetanshi.splitwise.user;

import com.hetanshi.splitwise.security.CurrentUser;
import com.hetanshi.splitwise.user.dto.UserResponse;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    /** The logged-in user's profile. Who "me" is comes from the token, never from the request. */
    @GetMapping("/me")
    public UserResponse me(@AuthenticationPrincipal CurrentUser me) {
        return userService.get(me.id());
    }
}
