package com.criticast.criticast_backend.security;

import com.criticast.criticast_backend.dto.AuthResponseDto;
import com.criticast.criticast_backend.entity.RefreshToken;
import com.criticast.criticast_backend.entity.User;
import com.criticast.criticast_backend.entity.enums.UserRole;
import com.criticast.criticast_backend.repository.UserRepository;
import com.criticast.criticast_backend.service.RefreshTokenService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.UUID;

@Component
public class OAuthSuccessHandler extends SimpleUrlAuthenticationSuccessHandler {

    private final UserRepository userRepository;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.frontend.url:https://criticast-frontend.vercel.app}")
    private String frontendUrl;

    public OAuthSuccessHandler(UserRepository userRepository,
                               JwtService jwtService,
                               RefreshTokenService refreshTokenService,
                               PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.jwtService = jwtService;
        this.refreshTokenService = refreshTokenService;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request,
                                        HttpServletResponse response,
                                        Authentication authentication) throws IOException {
        OAuth2AuthenticationToken token = (OAuth2AuthenticationToken) authentication;
        OAuth2User oauthUser = token.getPrincipal();
        String provider = token.getAuthorizedClientRegistrationId(); // "google" or "github"

        String email    = extractEmail(oauthUser, provider);
        String name     = extractName(oauthUser, provider);
        String providerId = extractProviderId(oauthUser, provider);

        if (email == null || email.isBlank()) {
            // GitHub users with private email — redirect with error
            getRedirectStrategy().sendRedirect(request, response,
                    frontendUrl + "/login?error=no_email");
            return;
        }

        boolean isNewUser = userRepository.findByEmail(email).isEmpty();

        User user = userRepository.findByEmail(email).orElseGet(() -> {
            User u = new User();
            u.setEmail(email.toLowerCase().trim());
            u.setName(name != null ? name : email.split("@")[0]);
            u.setRole(UserRole.CRITIC);
            // OAuth users get a random password they can never use
            u.setPasswordHash(passwordEncoder.encode(UUID.randomUUID().toString()));
            u.setEmailVerified(true); // OAuth providers verify email
            u.setAuthProvider(provider.toUpperCase());
            u.setProviderId(providerId);
            return userRepository.save(u);
        });

        String accessToken = jwtService.generateToken(user.getEmail());
        RefreshToken rt = refreshTokenService.issue(user);
        AuthResponseDto auth = refreshTokenService.buildResponse(accessToken, rt, user);

        HttpSession session = request.getSession(false);
        String mobileCallbackUrl = session != null ? (String) session.getAttribute("mobileCallbackUrl") : null;
        if (mobileCallbackUrl != null && session != null) {
            session.removeAttribute("mobileCallbackUrl");
        }

        String base = (mobileCallbackUrl != null) ? mobileCallbackUrl : (frontendUrl + "/auth/callback");
        String redirectUrl = base
                + "?token=" + auth.getToken()
                + "&refreshToken=" + auth.getRefreshToken()
                + "&userId=" + user.getId()
                + "&role=" + user.getRole().name()
                + "&isNewUser=" + isNewUser;

        getRedirectStrategy().sendRedirect(request, response, redirectUrl);
    }

    private String extractEmail(OAuth2User user, String provider) {
        return switch (provider) {
            case "google"   -> user.getAttribute("email");
            case "github"   -> user.getAttribute("email");
            case "facebook" -> user.getAttribute("email");
            case "twitter"  -> {
                // Twitter basic API does not expose email — use a synthetic placeholder
                // so the account can be created. Users can add a real email in Settings.
                String id = extractProviderId(user, "twitter");
                yield id != null ? "twitter_" + id + "@x-auth.criticast" : null;
            }
            default -> null;
        };
    }

    private String extractName(OAuth2User user, String provider) {
        return switch (provider) {
            case "google"   -> user.getAttribute("name");
            case "facebook" -> user.getAttribute("name");
            case "github"   -> {
                String name = user.getAttribute("name");
                yield name != null ? name : user.getAttribute("login");
            }
            case "twitter"  -> {
                java.util.Map<String, Object> data = user.getAttribute("data");
                if (data == null) yield null;
                String name = (String) data.get("name");
                yield name != null ? name : (String) data.get("username");
            }
            default -> null;
        };
    }

    private String extractProviderId(OAuth2User user, String provider) {
        return switch (provider) {
            case "google"   -> {
                Object sub = user.getAttribute("sub");
                yield sub != null ? sub.toString() : null;
            }
            case "github", "facebook" -> {
                Object id = user.getAttribute("id");
                yield id != null ? id.toString() : null;
            }
            case "twitter"  -> {
                java.util.Map<String, Object> data = user.getAttribute("data");
                if (data == null) yield null;
                Object id = data.get("id");
                yield id != null ? id.toString() : null;
            }
            default -> null;
        };
    }
}
