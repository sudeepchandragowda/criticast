package com.criticast.criticast_backend.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;

@RestController
@RequestMapping("/api/auth")
public class MobileOAuthController {

    private static final String DEFAULT_MOBILE_CALLBACK = "criticast://auth/callback";

    @GetMapping("/mobile-oauth")
    public void mobileOAuth(
            @RequestParam String provider,
            @RequestParam(required = false) String callbackUrl,
            HttpServletRequest request,
            HttpServletResponse response
    ) throws IOException {

        String resolvedCallback = (callbackUrl != null && !callbackUrl.isBlank())
                ? callbackUrl : DEFAULT_MOBILE_CALLBACK;

        // Guard against redirect injection — only allow our app schemes
        if (!resolvedCallback.startsWith("criticast://") && !resolvedCallback.startsWith("exp://")) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid callback URL scheme");
            return;
        }

        String safeProvider = provider.replaceAll("[^a-zA-Z]", "");
        request.getSession(true).setAttribute("mobileCallbackUrl", resolvedCallback);
        response.sendRedirect("/oauth2/authorization/" + safeProvider);
    }
}
