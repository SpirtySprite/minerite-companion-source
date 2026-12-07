package kiru.swing.wiki;

import java.net.URI;

public final class WikiWebsite {
    public static final String HOME = "https://mineritecommunity.fr/wiki/";

    public static boolean external(String value) {
        if(value==null||value.length()>4096||value.chars().anyMatch(c->c<=32||c==127))return false;
        try{var uri=URI.create(value);return "https".equalsIgnoreCase(uri.getScheme())&&uri.getHost()!=null&&uri.getRawUserInfo()==null&&(uri.getPort()==-1||uri.getPort()==443);}catch(IllegalArgumentException invalid){return false;}
    }

    public static boolean allowed(String value) {
        if (value == null || value.length() > 4096 || value.chars().anyMatch(c -> c <= 32 || c == 127)) return false;
        try {
            var uri = URI.create(value);
            return "https".equalsIgnoreCase(uri.getScheme()) && uri.getRawUserInfo() == null
                    && (uri.getPort() == -1 || uri.getPort() == 443)
                    && ("mineritecommunity.fr".equalsIgnoreCase(uri.getHost()) || "www.mineritecommunity.fr".equalsIgnoreCase(uri.getHost()));
        } catch (IllegalArgumentException invalid) { return false; }
    }

    private WikiWebsite() {}
}
