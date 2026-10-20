package kiru.swing.ui;

public enum SurfaceStyle {
    INHERIT("Style global"),SOLID("Plein"),GLASS("Verre fumé"),OUTLINE("Contour"),TEXT("Texte seul"),LINE("Ligne"),ACCENT("Accent latéral"),GRADIENT("Dégradé");
    private final String label;
    SurfaceStyle(String label){this.label=label;}
    public String label(){return label;}
    public static java.util.List<SurfaceStyle> choices(){return java.util.Arrays.stream(values()).filter(s->s!=INHERIT).toList();}
    public boolean minimal(){return this==TEXT;}
}
