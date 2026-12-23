package com.example.voice;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class HindiLayer {
    private HindiLayer() {}

    private static final String NUM = "([0-9\\u0966-\\u096F]+|एक|दो|तीन|चार|पांच|पाँच|छह|छः|सात|आठ|नौ|दस)";
    private static final String DRAFT = "(?:ड्राफ्ट|ड्राफ़्ट)";
    private static final String[][] WORDS = {{"दस","10"},{"नौ","9"},{"आठ","8"},{"सात","7"},{"छह","6"},{"छः","6"},{"पांच","5"},{"पाँच","5"},{"चार","4"},{"तीन","3"},{"दो","2"},{"एक","1"}};

    static boolean isHindi(String s) {
        return s != null && s.codePoints().anyMatch(c -> c >= 0x0900 && c <= 0x097F);
    }

    private static String n(String t) {
        StringBuilder sb = new StringBuilder();
        boolean digits = true;
        for (char c : t.toCharArray()) {
            if (c >= '0' && c <= '9') sb.append(c);
            else if (c >= '\u0966' && c <= '\u096F') sb.append((char) ('0' + (c - '\u0966')));
            else digits = false;
        }
        if (digits) return sb.toString();
        for (String[] w : WORDS) if (w[0].equals(t)) return w[1];
        return t;
    }

    private static Matcher m(String regex, String s) {
        Matcher x = Pattern.compile(regex).matcher(s);
        return x.find() ? x : null;
    }

    public static String command(String msg) {
        if (!isHindi(msg)) return msg;
        String s = msg.trim().replaceAll("[।.!?,]+$", "").trim();
        Matcher x;
        if (s.matches(".*(पैसे|भुगतान|पेमेंट|ट्रांसफर).*")) return "pay " + s;
        if ((x = m("^" + DRAFT + "\\s*" + NUM + "\\s*(?:भेजो|भेज दो|भेजें)$", s)) != null) return "send draft " + n(x.group(1));
        if ((x = m("^" + DRAFT + "\\s*" + NUM + "\\s*(?:हटाओ|रद्द करो|डिलीट करो|मिटाओ)$", s)) != null) return "discard draft " + n(x.group(1));
        if (s.matches("^" + DRAFT + ".*(?:दिखाओ|दिखाइए|लिस्ट).*")) return "show drafts";
        if ((x = m("^(?:ईमेल|मेल)\\s*" + NUM + "\\s*का जवाब\\s*(?:दो|लिखो)\\s*[,:]?\\s*(.+)$", s)) != null) return "reply to email " + n(x.group(1)) + " saying " + x.group(2);
        if (s.matches(".*(वापस आ गया|वापस आ गई|बाहर मोड बंद|अवे मोड बंद|अनुपस्थित मोड बंद).*")) return "away off";
        if (s.matches(".*(बाहर हूं|बाहर हूँ|बाहर मोड चालू|अवे मोड चालू|अनुपस्थित मोड चालू).*")) return "away on";
        if (s.matches("^(?:सारांश|समरी).*")) return "summary";
        if (s.matches("^(?:लंबित|पेंडिंग).*")) return "pending";
        if ((x = m("^(?:मंज़ूर|मंजूर|अप्रूव|स्वीकार)(?:\\s*(?:करो|करें))?\\s*" + NUM + "$", s)) != null) return "approve " + n(x.group(1));
        if ((x = m("^(?:अस्वीकार|रिजेक्ट|रद्द)(?:\\s*(?:करो|करें))?\\s*" + NUM + "$", s)) != null) return "reject " + n(x.group(1));
        if ((x = m("^(?:टास्क|काम)?\\s*" + NUM + "\\s*(?:पूरा|खत्म)(?:\\s*(?:करो|हुआ|हो गया))?$", s)) != null) return "done " + n(x.group(1));
        if ((x = m("^(?:टास्क|काम)\\s*(?:जोड़ो|जोड़ें|जोड़|जोडो|बनाओ)\\s*(.+)$", s)) != null) return "add task " + x.group(1);
        if ((x = m("^(?:याद रखो|नोट करो|नोट कर लो)\\s*[,:]?\\s*(.+)$", s)) != null) return "remember " + x.group(1);
        if ((x = m("^(.+?)\\s*(?:हटाओ|डिलीट करो|मिटाओ)$", s)) != null) return "delete " + x.group(1);
        if ((x = m("^(.+?)\\s*(?:भेजो|भेज दो)$", s)) != null) return "send " + x.group(1);
        return msg;
    }

    private static String kind(String k) {
        switch (k) {
            case "send": return "संदेश भेजना";
            case "delete": return "हटाना";
            case "money": return "पैसे";
            case "task": return "टास्क";
            case "note": return "नोट";
            default: return k;
        }
    }

    private static final String[][] RX = {
        {"^Task #(\\d+) added: ", "टास्क #$1 जोड़ा गया: "},
        {"^Saved note: ", "नोट सहेजा गया: "},
        {"^Marked done: ", "पूरा हुआ: "},
        {"^Needs your approval #(\\d+): ", "मंज़ूरी चाहिए #$1: "},
        {"\\. Reply: approve (\\d+) or reject \\d+$", "। कहें: 'मंज़ूर करो $1' या 'अस्वीकार करो $1'"},
        {"^Sent draft #(\\d+) to (.+)\\.$", "ड्राफ्ट #$1 $2 को भेज दिया गया।"},
        {"^Draft #(\\d+) to (\\S+), subject: ", "ड्राफ्ट #$1, प्राप्तकर्ता $2, विषय: "},
        {" -- Say 'send draft (\\d+)' to send it, or 'discard draft \\d+'\\.$", " -- भेजने के लिए कहें 'ड्राफ्ट $1 भेजो', हटाने के लिए 'ड्राफ्ट $1 हटाओ'।"}
    };

    private static final String[][] LIT = {
        {"Away mode is ON. I will do auto actions, queue the rest for your approval, keep money blocked, and log everything.", "अनुपस्थित मोड चालू है। मैं ऑटो काम करूँगा, बाकी आपकी मंज़ूरी के लिए रखूँगा, पैसे वाले काम रोके रखूँगा, और सब कुछ दर्ज करूँगा।"},
        {"Welcome back, away mode is OFF. ", "वापसी पर स्वागत है, अनुपस्थित मोड बंद है। "},
        {"Away mode is OFF.", "अनुपस्थित मोड बंद है।"},
        {"Away mode is ON.", "अनुपस्थित मोड चालू है।"},
        {"While you were away: ", "आपके पीछे: "},
        {"Nothing happened.", "कुछ नहीं हुआ।"},
        {"Still waiting for approval:", "अभी भी मंज़ूरी का इंतज़ार:"},
        {"Waiting for your approval #", "मंज़ूरी का इंतज़ार #"},
        {"Did task:", "किया गया टास्क:"},
        {"Did note:", "किया गया नोट:"},
        {"Did send:", "किया गया संदेश:"},
        {"Did delete:", "किया गया डिलीट:"},
        {"Blocked money:", "रोका गया पैसे:"},
        {"Nothing pending.", "कुछ भी लंबित नहीं है।"},
        {"No notes yet.", "अभी कोई नोट नहीं है।"},
        {"No pending item #", "कोई लंबित आइटम नहीं #"},
        {"No task with that number.", "इस नंबर का कोई टास्क नहीं है।"},
        {"Rejected #", "अस्वीकार किया #"},
        {"Policy updated: ", "नीति बदली: "},
        {"Done (placeholder, no real action yet): ", "हो गया (अभी असली कार्रवाई नहीं जुड़ी): "},
        {"You have no unread email.", "आपका कोई अपठित ईमेल नहीं है।"},
        {"You have no drafts.", "आपका कोई ड्राफ्ट नहीं है।"},
        {"There is no draft #", "कोई ड्राफ्ट नहीं है #"},
        {"Discarded draft #", "ड्राफ्ट हटाया गया #"},
        {"There is no unread email number ", "इस नंबर का कोई अपठित ईमेल नहीं है: "},
        {"Email is not set up yet. Set MAIL_USER and MAIL_APP_PASSWORD, then restart the app.", "ईमेल अभी सेट नहीं है। MAIL_USER और MAIL_APP_PASSWORD सेट करके ऐप दोबारा चलाएँ।"}
    };

    public static String reply(String original, String r) {
        if (!isHindi(original) || r == null) return r;
        Matcher b = Pattern.compile("^Blocked: (\\w+) actions are set to never\\.$").matcher(r);
        if (b.find()) return "रोका गया: " + kind(b.group(1)) + " वाले काम 'कभी नहीं' पर सेट हैं।";
        for (String[] p : RX) r = r.replaceAll(p[0], p[1]);
        for (String[] p : LIT) r = r.replace(p[0], p[1]);
        Matcher k = Pattern.compile("(#\\d+:? )(send|delete|money|task|note) - ").matcher(r);
        StringBuffer sb = new StringBuffer();
        while (k.find()) k.appendReplacement(sb, Matcher.quoteReplacement(k.group(1) + kind(k.group(2)) + " - "));
        k.appendTail(sb);
        return sb.toString();
    }

    public static byte[] responseBody(ObjectMapper mapper, String original, byte[] body) {
        if (!isHindi(original)) return body;
        try {
            JsonNode tree = mapper.readTree(body);
            if (tree.has("reply") && tree.get("reply").isTextual()) {
                ObjectNode o = mapper.createObjectNode();
                o.put("reply", reply(original, tree.get("reply").asText()));
                return mapper.writeValueAsBytes(o);
            }
        } catch (Exception ignored) {
        }
        return body;
    }
}