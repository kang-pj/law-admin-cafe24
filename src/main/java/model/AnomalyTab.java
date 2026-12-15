package model;

/** 선언 순서가 이상체크 사이드바 표시 순서다. */
public enum AnomalyTab {
    BLACKLIST("blacklist", "블랙리스트"),
    CAPTCHA_HISTORY("captcha-history", "캡챠이력"),
    WHITELIST("whitelist", "화이트리스트");

    public static final String BASE_PATH = "/admin/anomaly";
    private final String key;
    private final String label;

    AnomalyTab(String key, String label) {
        this.key = key;
        this.label = label;
    }

    public String getPath() { return BASE_PATH + "/" + key; }
    public String getLabel() { return label; }

    public static AnomalyTab forPathInfo(String pathInfo) {
        for (AnomalyTab tab : values()) {
            if (("/" + tab.key).equals(pathInfo)) return tab;
        }
        return null;
    }

    public boolean canReadIpList(Admin viewer) {
        return viewer != null && viewer.canViewAnomaly()
            && (this == BLACKLIST || (this == WHITELIST && "MASTER".equals(viewer.getRole())));
    }

    /** blacklist.list_type 값. 캡챠 이벤트는 이 테이블의 목록 유형이 아니다. */
    public String listType() {
        if (this == CAPTCHA_HISTORY) throw new IllegalStateException("캡챠이력은 IP 목록이 아닙니다.");
        return key;
    }
}
