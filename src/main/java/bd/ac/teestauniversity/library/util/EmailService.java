package bd.ac.teestauniversity.library.util;

import jakarta.mail.Authenticator;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;

import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public class EmailService {

    private final Properties mailProps;
    private final String username;
    private final String password;

    public EmailService() {
        Properties cfg = new Properties();
        try (InputStream is = EmailService.class.getResourceAsStream("/config.properties")) {
            if (is != null) cfg.load(is);
        } catch (IOException ignored) {}

        mailProps = new Properties();
        String host = cfg.getProperty("email.smtp.host", "localhost");
        String port = cfg.getProperty("email.smtp.port", "25");
        username = cfg.getProperty("email.username", "");
        password = cfg.getProperty("email.password", "");

        mailProps.put("mail.smtp.auth", cfg.getProperty("email.smtp.auth", "true"));
        mailProps.put("mail.smtp.starttls.enable", cfg.getProperty("email.smtp.starttls.enable", "true"));
        mailProps.put("mail.smtp.host", host);
        mailProps.put("mail.smtp.port", port);

        // optional: allow insecure for local testing
        mailProps.put("mail.smtp.ssl.trust", cfg.getProperty("email.smtp.ssl.trust", host));
    }

    public void sendSimple(String to, String subject, String body) throws MessagingException {
        Session session;
        if (username != null && !username.isEmpty()) {
            session = Session.getInstance(mailProps, new Authenticator() {
                @Override
                protected PasswordAuthentication getPasswordAuthentication() {
                    return new PasswordAuthentication(username, password);
                }
            });
        } else {
            session = Session.getInstance(mailProps);
        }

        Message msg = new MimeMessage(session);
        msg.setFrom(new InternetAddress(username.isEmpty() ? "noreply@localhost" : username));
        msg.setRecipients(Message.RecipientType.TO, InternetAddress.parse(to, false));
        msg.setSubject(subject);
        msg.setText(body);
        Transport.send(msg);
    }
}
