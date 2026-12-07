package kiru.swing.hud;
public final class CrosshairScreen extends SettingsScreen {
    public CrosshairScreen(){super("Viseur","Un viseur pr\u00e9cis, avec un style distinct pour les blocs et les entit\u00e9s");}
    private CrosshairSettings s(){return CrosshairRenderer.settings();}
    private void save(){PlayUiSettings.save();}
    @Override protected void describe(){
        group("G\u00e9n\u00e9ral");toggle("Viseur personnalis\u00e9","Conserve les r\u00e8gles d'affichage et l'indicateur d'attaque de Minecraft",()->s().enabled,()->{s().enabled=!s().enabled;save();});
        toggle("Style sur un bloc","Utiliser les r\u00e9glages de la cat\u00e9gorie Bloc",()->s().blockOverride,()->{s().blockOverride=!s().blockOverride;save();});
        toggle("Style sur une entit\u00e9","Uniquement lorsque le viseur cible r\u00e9ellement une entit\u00e9",()->s().entityOverride,()->{s().entityOverride=!s().entityOverride;save();});
        style("Normal",s().normal);style("Bloc",s().block);style("Entit\u00e9",s().entity);
    }
    private void style(String title,CrosshairSettings.Style style){
        group(title);
        action("Forme","Croix, point, carr\u00e9 ou T",()->switch(style.shape){case CROSS->"Croix";case DOT->"Point";case SQUARE->"Carr\u00e9";case T->"T";},()->{style.shape=CrosshairSettings.Shape.values()[(style.shape.ordinal()+1)%4];save();});
        action("Couleur","Choisir la couleur du viseur",()->"#"+style.color,()->minecraft.gui.setScreen(new kiru.swing.appearance.ColourPickerScreen(this,style.color,v->{style.color=v;save();})));
        field("Code hexad\u00e9cimal","Six caract\u00e8res, par exemple FFFFFF",()->style.color,v->{String clean=v.replace("#","").strip();if(clean.matches("[0-9a-fA-F]{6}")){style.color=clean;save();}});
        sliderDefault("\u00c9cart",3);slider("\u00c9cart","Espace au centre",()->style.gap,0,16," px",v->{style.gap=(int)v;save();});
        sliderDefault("Longueur",5);slider("Longueur","Longueur des branches",()->style.length,1,20," px",v->{style.length=(int)v;save();});
        sliderDefault("\u00c9paisseur",1);slider("\u00c9paisseur","\u00c9paisseur des branches ou du point",()->style.thickness,1,5," px",v->{style.thickness=(int)v;save();});
        sliderDefault("Contour",1);slider("Contour","Contour noir pour rester lisible",()->style.outline,0,3," px",v->{style.outline=(int)v;save();});
        sliderDefault("Opacit\u00e9",100);slider("Opacit\u00e9","Transparence du viseur",()->style.opacity*100,0,100,"%",v->{style.opacity=v/100;save();});
        toggle("Point central","Ajouter un point au centre de la forme",()->style.dot,()->{style.dot=!style.dot;save();});
    }
    @Override protected com.google.gson.JsonObject webPreview(){var style=currentGroup()==2?s().block:currentGroup()==3?s().entity:s().normal;return kiru.swing.web.WebUi.object("type","crosshair","title","Aperçu du viseur","color",style.color,"shape",style.shape.name(),"gap",style.gap,"length",style.length,"width",style.thickness,"outline",style.outline,"opacity",style.opacity,"dot",style.dot);}
    @Override protected boolean hasNativePreview(){return true;}
    @Override public void extractRenderState(net.minecraft.client.gui.GuiGraphicsExtractor g,int mx,int my,float dt){
        super.extractRenderState(g,mx,my,dt);if(kiru.swing.web.WebUi.active(this))return;if(menu.rail()<100||menu.height()<330)return;
        int x=menu.x()+menu.rail()/2,y=menu.y()+menu.height()-114;
        UiTheme.rounded(g,x-38,y-38,76,76,0xFF272E36);UiTheme.rule(g,x-30,y,60);
        var style=currentGroup()==2?s().block:currentGroup()==3?s().entity:s().normal;
        CrosshairRenderer.draw(g,x,y,style);UiTheme.label(g,"APER\u00c7U",x-34,y+45,68,.65f,UiTheme.MUTED,false);
    }
}
