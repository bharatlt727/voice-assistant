package com.example.voice;

import jakarta.mail.Address;
import jakarta.mail.Flags;
import jakarta.mail.Folder;
import jakarta.mail.Message;
import jakarta.mail.Multipart;
import jakarta.mail.Part;
import jakarta.mail.Session;
import jakarta.mail.Store;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.search.FlagTerm;
import org.springframework.stereotype.Service;

import java.util.Properties;

@Service
public class EmailService {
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

    public String unreadDigest(int max) throws Exception {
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
                Message[] unread = inbox.search(new FlagTerm(new Flags(Flags.Flag.SEEN), false));
                StringBuilder sb = new StringBuilder();
                int n = 0;
                for (int i = unread.length - 1; i >= 0 && n < max; i--, n++) {
                    Message m = unread[i];
                    Address[] from = m.getFrom();
                    String who = "unknown";
                    if (from != null && from.length > 0) {
                        if (from[0] instanceof InternetAddress ia && ia.getPersonal() != null) who = ia.getPersonal();
                        else who = from[0].toString();
                    }
                    String body = text(m).replaceAll("\\s+", " ").trim();
                    if (body.length() > 300) body = body.substring(0, 300);
                    sb.append(n + 1).append(". From: ").append(who)
                      .append(" | Subject: ").append(m.getSubject())
                      .append(" | Preview: ").append(body).append("\n");
                }
                return sb.toString();
            } finally {
                inbox.close(false);
            }
        } finally {
            store.close();
        }
    }
}
