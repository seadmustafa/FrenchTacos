package al.frenchtacos.loyalty.mail;

import al.frenchtacos.loyalty.config.AppProperties;
import al.frenchtacos.loyalty.customer.Language;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.context.MessageSource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class MailService {

    private final JavaMailSender sender;
    private final MessageSource messages;
    private final AppProperties properties;

    public void sendCode(String to, String code, Language language) {
        Locale locale = language.locale();
        String body = text("code.body", locale);
        String ignore = text("code.ignore", locale);
        send(to, text("code.subject", locale, code),
                body + "\n\n" + code + "\n\n" + ignore,
                html(text("code.title", locale), body, """
                        <p style="font-size:36px;font-weight:800;letter-spacing:8px;margin:24px 0">%s</p>
                        <p style="color:#6B4A3A;font-size:14px">%s</p>""".formatted(code, ignore)));
    }

    /** I njëjti veprim si te një llogari ekzistuese, që faqja e hyrjes të mos tregojë kush ka kartë. */
    public void sendNoCard(String to, Language language) {
        Locale locale = language.locale();
        String body = text("nocard.body", locale);
        String url = properties.publicUrl() + "/regjistrohu";
        send(to, text("nocard.subject", locale), body + "\n\n" + url,
                html(text("nocard.title", locale), body, "<p><a href=\"%1$s\">%1$s</a></p>".formatted(url)));
    }

    private void send(String to, String subject, String plain, String html) {
        MimeMessage message = sender.createMimeMessage();
        try {
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(properties.mailFrom());
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(plain, html);
        } catch (MessagingException e) {
            throw new IllegalStateException(e);
        }
        sender.send(message);
    }

    private String text(String key, Locale locale, Object... args) {
        return messages.getMessage(key, args, locale);
    }

    private static String html(String title, String body, String extra) {
        return """
                <div style="background:#FCEBD0;padding:32px;font-family:Arial,sans-serif;color:#2B1710">
                <div style="max-width:440px;margin:auto;background:#fff;border-radius:20px;padding:32px">
                <p style="color:#E85020;font-weight:900;font-size:20px;margin:0 0 16px">FRENCH TACOS</p>
                <h1 style="font-size:24px;margin:0 0 12px">%s</h1><p>%s</p>%s</div></div>"""
                .formatted(title, body, extra);
    }
}
