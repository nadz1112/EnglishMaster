package com.DA.EngMaster.Security;

import com.DA.EngMaster.Models.User;
import com.DA.EngMaster.Repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.io.IOException;
import java.util.Objects;

@Configuration
public class AccountSessionConfig implements WebMvcConfigurer {
    private final UserRepository users;

    public AccountSessionConfig(UserRepository users) {
        this.users = users;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new HandlerInterceptor() {
            @Override
            public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
                    throws IOException {
                var session = request.getSession(false);
                if (!(handler instanceof HandlerMethod) || session == null
                        || !(session.getAttribute("User") instanceof User user) || user.getId() == null
                        || !("learner".equals(user.getRole()) || "lecturer".equals(user.getRole()))) {
                    return true;
                }

                var account = users.findSessionStateById(user.getId()).orElse(null);
                if (account != null && !account.isLocked()
                        && Objects.equals(account.getAccessRevision(), user.getAccessRevision())) {
                    return true;
                }

                session.invalidate();
                String accept = request.getHeader("Accept");
                if ("GET".equals(request.getMethod()) && accept != null && accept.contains("text/html")) {
                    response.sendRedirect(request.getContextPath() + "/User/LogIn");
                } else {
                    response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                }
                return false;
            }
        }).excludePathPatterns("/User/LogIn", "/User/LogInUser", "/MainUI/Logout", "/error");
    }
}
