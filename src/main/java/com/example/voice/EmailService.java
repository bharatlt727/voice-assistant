package com.example.voice;

import jakarta.mail.Address;
import jakarta.mail.Authenticator;
import jakarta.mail.Flags;
import jakarta.mail.Folder;
import jakarta.mail.Message;
import jakarta.mail.Multipart;
import jakarta.mail.Part;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Store;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.search.FlagTerm;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

@Service
public class EmailService {
    public record Mail(String from, String address, String subject, String preview) {}

    private String env(String k) {
        String v = System.getenv(k);
        return (v == null || v.isBlank()) ? null : v;
    }

    public boolean configured() {
        return env("MAIL_USER") != null && env("MAIL_APP_PASSWORD") != null;
    }

    private String text(Part p) throws Exception {
        if (p.isMimeType("text/plain")) return String.valueOf(p.getContent());
        if (p.isMimeType("multipart/*")) {
            Multipart mp = (Multipart) p.getContent();
            for (int i = 0; i < mp.getCount(); i++) {
                String t = text(mp.getBodyPart(i));
                if (!t.isEmpty()) return t;
            }
        }
        return "";
    }

    public List<Mail> unread(int max) throws Exception {
        String host = env("MAIL_HOST") != null ? env("MAIL_HOST") : "imap.gmail.com";
        Properties props = new Properties();
        props.put("mail.store.protocol", "imaps");
        props.put("mail.imaps.port", "993");
        props.put("mail.imaps.connectiontimeout", "15000");
        props.put("mail.imaps.timeout", "20000");
        Session session = Session.getInstance(props);
        Store store = session.getStore("imaps");
        try {
            store.connect(host, env("MAIL_USER"), env("MAIL_APP_PASSWORD"));
            Folder inbox = store.getFolder("INBOX");
            inbox.open(Folder.READ_ONLY);
            try {
                Message[] found = inbox.search(new FlagTerm(new Flags(Flags.Flag.SEEN), false));
                List<Mail> out = new ArrayList<>();
                for (int i = found.length - 1; i >= 0 && out.size() < max; i--) {
                    Message m = found[i];
                    String who = "unknown";
                    String addr = "";
                    Address[] from = m.getFrom();
                    if (from != null && from.length > 0) {
                        if (from[0] instanceof InternetAddress ia) {
                            who = ia.getPersonal() != null ? ia.getPersonal() : ia.getAddress();
                            addr = ia.getAddress();
                        } else {
                            who = from[0].toString();
                        }
                    }
                    Address[] reply = m.getReplyTo();
                    if (reply != null && reply.length > 0 && reply[0] instanceof InternetAddress ra) {
                        addr = ra.getAddress();
                    }
                    String body = text(m).replaceAll("\\s+", " ").trim();
                    if (body.length() > 300) body = body.substring(0, 300);
                    out.add(new Mail(who, addr, String.valueOf(m.getSubject()), body));
                }
                return out;
            } finally {
                inbox.close(false);
            }
        } finally {
            store.close();
        }
    }

    public String unreadDigest(int max) throws Exception {
        StringBuilder sb = new StringBuilder();
        int n = 0;
        for (Mail m : unread(max)) {
            n++;
            sb.append(n).append(". From: ").append(m.from())
              .append(" | Subject: ").append(m.subject())
              .append(" | Preview: ").append(m.preview()).append("\n");
        }
        return sb.toString();
    }

    public void send(String to, String subject, String body) throws Exception {
        final String user = env("MAIL_USER");
        final String pass = env("MAIL_APP_PASSWORD");
        Properties props = new Properties();
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.starttls.enable", "true");
        props.put("mail.smtp.host", env("MAIL_SMTP_HOST") != null ? env("MAIL_SMTP_HOST") : "smtp.gmail.com");
        props.put("mail.smtp.port", "587");
        props.put("mail.smtp.connectiontimeout", "15000");
        props.put("mail.smtp.timeout", "20000");
        Session session = Session.getInstance(props, new Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(user, pass);
            }
        });
        MimeMessage msg = new MimeMessage(session);
        msg.setFrom(new InternetAddress(user));
        msg.setRecipients(Message.RecipientType.TO, InternetAddress.parse(to));
        msg.setSubject(subject, "UTF-8");
        msg.setText(body, "UTF-8");
        Transport.send(msg);
    }
}
