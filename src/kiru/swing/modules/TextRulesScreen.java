package kiru.swing.modules;

import kiru.swing.hud.SettingsScreen;

public final class TextRulesScreen extends SettingsScreen {
    private String find="", replacement="";
    private TextRules.Rule editing;
    private String asset;
    private int look=-1;
    private static final java.util.List<String> STYLES=java.util.stream.Stream.concat(
            java.util.stream.Stream.of("Automatique"), PackGlyphs.LOOKS.stream()
            .map(s->s.replace('_',' ').toUpperCase(java.util.Locale.ROOT))).toList();
    public TextRulesScreen() { super("Remplacement de texte","Affichage local · Vos messages et commandes restent inchangés"); }

    @Override protected void describe() {
        var settings=ModuleSettings.data.textRules;
        group("Remplacement");
        if (!inWorkbench()) toggle("Activer","Afficher les remplacements",()->settings.enabled,()->ModuleControls.toggle("textrules"));
        action("Glyphe Minerite",asset==null?"Rechercher un badge, une icône ou un rang":asset,
                ()->asset==null?"Parcourir":new PackGlyphs.Entry(find,asset).name(),()->minecraft.gui.setScreen(new Picker(this)));
        if(asset==null)field("Texte à chercher","Respecte les majuscules et les espaces",()->find,v->find=v);
        else {
            choice("Police du badge","Automatique reprend le style de la rareté. Minecraft conserve la casse.",STYLES,()->look+1,i->look=i-1);
            action("Revenir au texte","Quitter la sélection de glyphe",()->"Texte simple",this::clearDraft);
        }
        field("Remplacer par","Exemple : &z&lVector&r &7★ · Laisser vide pour masquer",()->replacement,v->replacement=v);
        action("Enregistrer la règle","Un même texte remplace sa règle précédente",()->editing==null?"Ajouter":"Mettre à jour",this::saveRule);
        if (editing!=null) {
            action("Supprimer cette règle",label(editing),()->"Supprimer",()->{
                settings.rules.remove(editing);
                clearDraft();
                persist();
                message="Règle supprimée.";
            });
            action("Annuler la modification","Conserver la règle actuelle",()->"Annuler",this::clearDraft);
        }
        info("Codes couleur","&0–&f couleurs · &l gras · &o italique · &n souligné · &r réinitialiser",()->"&z arc-en-ciel");
        for (var rule:settings.rules) {
            action(label(rule),rule.replacement().isEmpty()?"Masqué":rule.replacement(),()->"Modifier",()->{
                editing=rule;
                asset=rule.asset();
                look=asset==null?-1:rule.look();
                find=rule.find();
                replacement=rule.replacement();
                message="Modifiez la règle en haut de la liste.";
            });
        }
    }

    @Override protected boolean submitTextField(){saveRule();return true;}
    private static String label(TextRules.Rule rule){
        if(rule.asset()==null)return rule.find();
        var glyph=new PackGlyphs.Entry(rule.find(),rule.asset());
        return glyph.name()+" · "+glyph.code();
    }
    private void clearDraft(){editing=null;find="";replacement="";asset=null;look=-1;}
    static final class Picker extends SettingsScreen implements kiru.swing.web.WebUi.InputHost {
        private final TextRulesScreen parent;
        Picker(TextRulesScreen parent){
            super("Glyphes Minerite","Recherchez un nom ou un code Unicode, par exemple NOEL ou A614");
            this.parent=parent;
        }
        @Override protected boolean glyphPicker(){return true;}
        @Override public boolean webModelUnchanged(){return true;}
        @Override protected String defaultStatus(){return "Choisissez un glyphe pour modifier son texte.";}
        protected void describe(){
            group("Glyphes");
            PackGlyphs.entries().entrySet().stream().map(e->new PackGlyphs.Entry(e.getKey(),e.getValue()))
                    .sorted(java.util.Comparator.comparing((PackGlyphs.Entry e)->!e.asset().contains("/rarities/"))
                    .thenComparing(e->!e.name().equals("NOEL")).thenComparing(PackGlyphs.Entry::asset)
                    .thenComparing(PackGlyphs.Entry::symbol)).forEach(g->
                    action(g.name()+" · "+g.code(),g.asset(),()->"Choisir",()->{
                        parent.asset=g.asset();
                        parent.find=g.symbol();
                        parent.look=-1;
                        if(parent.editing==null)for(var r:ModuleSettings.data.textRules.rules){
                            if(g.asset().equals(r.asset()) && g.symbol().equals(PackGlyphs.resolve(r.find(),r.asset()))){
                                parent.editing=r;
                                parent.replacement=r.replacement();
                                parent.look=r.look();
                                break;
                            }
                        }
                        onClose();
                    }));
        }
        @Override public void onClose(){minecraft.gui.setScreen(parent);}
    }
    private void saveRule(){
        if (find.isBlank()) {message="Indiquez le texte à chercher.";return;}
        var s=ModuleSettings.data.textRules;
        if (editing!=null) s.rules.remove(editing);
        s.rules.removeIf(r->r.find().equals(find));
        s.rules.addFirst(new TextRules.Rule(find,replacement,asset,asset==null?0:look));
        s.enabled=true;
        clearDraft();
        persist();
        message="Règle enregistrée et activée.";
    }
    static void persist(){
        TextRules.apply(ModuleSettings.data.textRules);
        kiru.swing.hud.ChatFeedRenderer.invalidateWidths();
        kiru.swing.web.WebHud.invalidate();
        ModuleSettings.save();
    }
}
