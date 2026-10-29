package com.smartcity360.security;

import jakarta.annotation.Priority;
import jakarta.inject.Inject;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.container.ResourceInfo;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;
import jakarta.ws.rs.ext.Provider;
import java.io.IOException;
import java.lang.reflect.Method;
import java.security.Principal;
import java.util.Arrays;

/**
 * Request filter enforcing JWT authentication and role-based access control.
 */
@Secured
@Provider
@Priority(Priorities.AUTHENTICATION)
public class SecurityFilter implements ContainerRequestFilter {

    private static final String AUTH_SCHEME = "Bearer";

    @Inject
    private JwtTokenService jwtTokenService;

    @Context
    private ResourceInfo resourceInfo;

    @Override
    public void filter(ContainerRequestContext requestContext) throws IOException {
        String authHeader = requestContext.getHeaderString(HttpHeaders.AUTHORIZATION);

        if (authHeader == null || !authHeader.startsWith(AUTH_SCHEME + " ")) {
            requestContext.abortWith(Response.status(Response.Status.UNAUTHORIZED)
                    .entity("Missing or invalid Authorization header. Expected 'Bearer <token>'")
                    .build());
            return;
        }

        String token = authHeader.substring(AUTH_SCHEME.length()).trim();

        if (!jwtTokenService.validateToken(token)) {
            requestContext.abortWith(Response.status(Response.Status.UNAUTHORIZED)
                    .entity("Invalid or expired JWT token")
                    .build());
            return;
        }

        String username = jwtTokenService.extractUsername(token);
        UserRole userRole = jwtTokenService.extractRole(token);

        // Check required roles from @Secured annotation
        Method method = resourceInfo.getResourceMethod();
        Secured securedMethod = method.getAnnotation(Secured.class);
        Secured securedClass = resourceInfo.getResourceClass().getAnnotation(Secured.class);

        UserRole[] allowedRoles = securedMethod != null ? securedMethod.value()
                : (securedClass != null ? securedClass.value() : new UserRole[0]);

        if (allowedRoles.length > 0 && Arrays.stream(allowedRoles).noneMatch(r -> r == userRole)) {
            requestContext.abortWith(Response.status(Response.Status.FORBIDDEN)
                    .entity("Access denied: User does not possess the required role")
                    .build());
            return;
        }

        // Attach custom SecurityContext
        final SecurityContext currentSecurityContext = requestContext.getSecurityContext();
        requestContext.setSecurityContext(new SecurityContext() {
            @Override
            public Principal getUserPrincipal() {
                return () -> username;
            }

            @Override
            public boolean isUserInRole(String role) {
                return userRole.name().equalsIgnoreCase(role);
            }

            @Override
            public boolean isSecure() {
                return currentSecurityContext.isSecure();
            }

            @Override
            public String getAuthenticationScheme() {
                return AUTH_SCHEME;
            }
        });
    }
}
