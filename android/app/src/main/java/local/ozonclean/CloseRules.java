package local.ozonclean;

import java.util.Locale;
import java.util.regex.Pattern;

/** Deliberately conservative: no blind coordinate taps. */
final class CloseRules {
    static final String PACKAGE = "ru.ozon.app.android";
    static final String TITLE = "Поблагодарите продавца";
    private static final Pattern CLOSE_ID = Pattern.compile(
        "(?:^|[_./:-])(?:close|dismiss)(?:$|[_./:-])|(?:^|[_./:-])(?:closebutton|buttonclose|dismissbutton|buttondismiss)(?:$|[_./:-])");
    private CloseRules() {}
    static String normalize(CharSequence s) {
        return s == null ? "" : s.toString().replace('\u00a0', ' ').trim().replaceAll("\\s+", " ");
    }
    static boolean title(CharSequence s) { return TITLE.equals(normalize(s)); }
    static boolean closeLabel(CharSequence s) {
        String v = normalize(s).toLowerCase(Locale.ROOT);
        return v.equals("закрыть") || v.equals("закрыть карточку") || v.equals("закрыть блок")
            || v.equals("скрыть") || v.equals("скрыть карточку") || v.equals("скрыть блок")
            || v.equals("close") || v.equals("dismiss") || v.equals("×") || v.equals("✕") || v.equals("✖");
    }
    static boolean closeId(String s) { return s != null && CLOSE_ID.matcher(s.toLowerCase(Locale.ROOT)).find(); }
    static boolean geometry(int tl, int tt, int tr, int tb, int bl, int bt, int br, int bb, int maxSize, int slack) {
        if (tr<=tl || tb<=tt || br<=bl || bb<=bt || br-bl>maxSize || bb-bt>maxSize) return false;
        // Small button, to the right of the title, on approximately the same line.
        int tx=(tl+tr)/2, ty=(tt+tb)/2, bx=(bl+br)/2, by=(bt+bb)/2;
        return bx>tx && bl>=tr-slack && Math.abs(ty-by)<=Math.max(slack,(tb-tt)/2);
    }
}
