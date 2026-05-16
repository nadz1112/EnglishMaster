package com.DACS4.EngMaster.Services;

import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

@Service
public class EmailService {
    @Autowired
    private JavaMailSender emailSender;

    public EmailService() {

    }
    public void sendEmail(String to, String from, String subject, String body) {
        try {
            // Create a new email message
            MimeMessage mimeMessage = this.emailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true);
            helper.setFrom(from);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(body, true);
            this.emailSender.send(mimeMessage);

        } catch (Exception var7) {
            var7.printStackTrace();
        }
    }
}
