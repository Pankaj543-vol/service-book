package in.pankaj.camguard;

/** Decides what a Tapo notification is about. No Android code here, so it can be tested on any computer. */
public class Rules {
    public static final int NONE = 0, PERSON = 1, TAMPER = 2;
    public static final String TAMPER_WORDS = "obstruct, tamper, blocked, covered, offline, disconnected";
    public static final String PERSON_WORDS = "person, people, human, someone";

    public static int kind(String text, String tamperWords, String personWords) {
        String t = text == null ? "" : text.toLowerCase();
        if (has(t, tamperWords)) return TAMPER;   // checked first: "Someone obstructed the camera" is tampering
        if (has(t, personWords)) return PERSON;
        return NONE;
    }

    static boolean has(String text, String words) {
        for (String w : words.toLowerCase().split(",")) {
            w = w.trim();
            if (w.length() > 0 && text.contains(w)) return true;
        }
        return false;
    }

    public static boolean isTapo(String pkg) {
        return pkg != null && pkg.startsWith("com.tplink.");
    }
}
