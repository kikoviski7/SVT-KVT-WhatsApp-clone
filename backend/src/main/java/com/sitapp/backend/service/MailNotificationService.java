package com.sitapp.backend.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class MailNotificationService {

	private static final Logger log = LoggerFactory.getLogger(MailNotificationService.class);

	private final JavaMailSender mailSender;
	private final String fromAddress;

	public MailNotificationService(
			JavaMailSender mailSender,
			@Value("${app.mail.from:sitapp@localhost}") String fromAddress) {
		this.mailSender = mailSender;
		this.fromAddress = fromAddress;
	}

	public void sendRegistrationDecision(String toEmail, String firstName, boolean approved) {
		String subject = approved
				? "SitApp — registration approved"
				: "SitApp — registration rejected";
		String body = approved
				? "Hello " + firstName + ",\n\nYour SitApp registration has been approved. You can now sign in.\n\nSitApp"
				: "Hello " + firstName + ",\n\nYour SitApp registration has been rejected. Contact the system administrator if you believe this is a mistake.\n\nSitApp";

		send(toEmail, subject, body);
	}

	public void sendPasswordChanged(String toEmail, String firstName) {
		String subject = "SitApp — password changed";
		String body = "Hello " + firstName
				+ ",\n\nYour SitApp password was changed successfully. If you did not do this, contact the system administrator.\n\nSitApp";
		send(toEmail, subject, body);
	}

	private void send(String toEmail, String subject, String body) {
		try {
			SimpleMailMessage message = new SimpleMailMessage();
			message.setFrom(fromAddress);
			message.setTo(toEmail);
			message.setSubject(subject);
			message.setText(body);
			mailSender.send(message);
			log.info("Sent mail to {} with subject '{}'", toEmail, subject);
		} catch (Exception ex) {
			// Local setup may not have SMTP (e.g. MailHog). Do not fail the business action.
			log.warn("Could not send mail to {}. Subject='{}'. Body:\n{}", toEmail, subject, body);
			log.debug("Mail send failure", ex);
		}
	}
}
