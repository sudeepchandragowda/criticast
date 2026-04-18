package com.criticast.criticast_backend.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    @Value("${resend.api.key:}")
    private String apiKey;

    @Value("${app.frontend.url:https://criticast-frontend.vercel.app}")
    private String frontendUrl;

    private final RestClient restClient = RestClient.create();

    /**
     * Sends an email verification link to the user.
     * Fails silently if RESEND_API_KEY is not configured (e.g. local dev without email).
     */
    public void sendVerificationEmail(String toEmail, String name, String token) {
        if (apiKey == null || apiKey.isBlank()) {
            log.warn("RESEND_API_KEY not set — skipping verification email to {}", toEmail);
            return;
        }

        String verifyUrl = frontendUrl + "/verify-email?token=" + token;

        Map<String, Object> body = Map.of(
                "from", "Criticast <noreply@criticast.com>",
                "to", List.of(toEmail),
                "subject", "Verify your Criticast email",
                "html", buildHtml(name, verifyUrl)
        );

        try {
            restClient.post()
                    .uri("https://api.resend.com/emails")
                    .header("Authorization", "Bearer " + apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(String.class);

            log.info("Verification email sent to {}", toEmail);
        } catch (Exception e) {
            // Don't fail registration if email sending fails
            log.error("Failed to send verification email to {}: {}", toEmail, e.getMessage());
        }
    }

    public void sendShortlistNotification(String toEmail, String creatorName, String ideaTitle, Long ideaId) {
        if (apiKey == null || apiKey.isBlank()) {
            log.warn("RESEND_API_KEY not set — skipping shortlist notification to {}", toEmail);
            return;
        }

        String ideaUrl = frontendUrl + "/ideas/" + ideaId;

        Map<String, Object> body = Map.of(
                "from", "Criticast <noreply@criticast.com>",
                "to", List.of(toEmail),
                "subject", "Your idea was shortlisted on Criticast! 🎉",
                "html", buildShortlistHtml(creatorName, ideaTitle, ideaUrl)
        );

        try {
            restClient.post()
                    .uri("https://api.resend.com/emails")
                    .header("Authorization", "Bearer " + apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(String.class);

            log.info("Shortlist notification sent to {}", toEmail);
        } catch (Exception e) {
            log.error("Failed to send shortlist notification to {}: {}", toEmail, e.getMessage());
        }
    }

    public void sendScoutRequest(String requesterEmail, String requesterName, String message) {
        if (apiKey == null || apiKey.isBlank()) {
            log.warn("RESEND_API_KEY not set — skipping Scout request notification");
            return;
        }
        Map<String, Object> body = Map.of(
                "from", "Criticast <noreply@criticast.com>",
                "to", List.of("sudeepchandrabs@gmail.com"),
                "subject", "Scout Access Request from " + requesterName,
                "html", """
                        <div style="font-family:sans-serif;max-width:480px;margin:0 auto;padding:32px">
                          <h2 style="color:#1a1a1a">New Scout Access Request</h2>
                          <p><strong>Name:</strong> %s</p>
                          <p><strong>Email:</strong> %s</p>
                          <p><strong>Message:</strong></p>
                          <p style="background:#f5f5f5;padding:16px;border-radius:8px;color:#333">%s</p>
                          <p style="color:#999;font-size:12px;margin-top:24px">
                            Go to the admin panel to approve this request.
                          </p>
                        </div>
                        """.formatted(requesterName, requesterEmail, message)
        );
        try {
            restClient.post()
                    .uri("https://api.resend.com/emails")
                    .header("Authorization", "Bearer " + apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(String.class);
            log.info("Scout request notification sent for {}", requesterEmail);
        } catch (Exception e) {
            log.error("Failed to send Scout request notification: {}", e.getMessage());
        }
    }

    private String buildShortlistHtml(String name, String ideaTitle, String browseUrl) {
        return """
                <div style="font-family:sans-serif;max-width:480px;margin:0 auto;padding:32px">
                  <h2 style="color:#1a1a1a">Great news, %s!</h2>
                  <p style="color:#555">
                    A producer has shortlisted your idea <strong>"%s"</strong> on Criticast.
                    This means they're interested and may reach out soon.
                  </p>
                  <a href="%s"
                     style="display:inline-block;background:#000;color:#fff;padding:12px 24px;
                            border-radius:6px;text-decoration:none;font-weight:600;margin:16px 0">
                    View on Criticast
                  </a>
                  <p style="color:#999;font-size:12px;margin-top:24px">
                    Keep creating — the best ideas get noticed.
                  </p>
                </div>
                """.formatted(name, ideaTitle, browseUrl);
    }

    private String buildHtml(String name, String verifyUrl) {
        return """
                <div style="font-family:sans-serif;max-width:480px;margin:0 auto;padding:32px">
                  <h2 style="color:#1a1a1a">Welcome to Criticast, %s!</h2>
                  <p style="color:#555">Please verify your email address to get started.</p>
                  <a href="%s"
                     style="display:inline-block;background:#000;color:#fff;padding:12px 24px;
                            border-radius:6px;text-decoration:none;font-weight:600;margin:16px 0">
                    Verify Email
                  </a>
                  <p style="color:#999;font-size:12px;margin-top:24px">
                    This link expires in 24 hours.<br>
                    If you didn't create a Criticast account, you can safely ignore this email.
                  </p>
                </div>
                """.formatted(name, verifyUrl);
    }
}
