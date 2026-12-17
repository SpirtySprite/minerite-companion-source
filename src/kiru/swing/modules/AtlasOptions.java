package kiru.swing.modules;
import kiru.swing.hud.SettingsScreen;
final class AtlasOptions extends SettingsScreen {
    private final boolean lines;
    AtlasOptions(boolean lines){
        super(lines?"Bordures de chunks":"Atlas radar",lines?"Affichage natif des limites de chunks.":"Terrain à votre hauteur et relevés du radar du serveur.");
        this.lines=lines;
    }
    @Override protected void describe(){
        group("Affichage");
        if(lines){
            toggle("Bordures de chunks","Même affichage que F3 + G",ChunkAtlas::lines,ChunkAtlas::toggleLines);
            action("Raccourci","Afficher ou masquer les bordures",()->ChunkAtlas.borders.getTranslatedKeyMessage().getString(),()->minecraft.gui.setScreen(new KeybindScreen(this,"key.vector.borders")));
            return;
        }
        toggle("Mini-carte","Afficher le terrain en jeu",ChunkAtlas::visible,ChunkAtlas::toggle);
        action("Grande carte","Cliquez sur un chunk pour agrandir son relevé",()->"Ouvrir",ChunkAtlas::show);
        action("Raccourci","Ouvrir ou fermer la carte",()->ChunkAtlas.open.getTranslatedKeyMessage().getString(),()->minecraft.gui.setScreen(new KeybindScreen(this,"key.vector.atlas")));
        slider("Portée","Largeur du terrain visible sur le HUD",()->ModuleSettings.data.atlasRange,16,128," blocs",n->{ModuleSettings.data.atlasRange=(int)Math.round(n);ModuleSettings.save();});
        toggle("Grille","Afficher les limites des chunks non scannés",()->ModuleSettings.data.atlasGrid,()->{ModuleSettings.data.atlasGrid=!ModuleSettings.data.atlasGrid;ModuleSettings.save();});
        toggle("Surface","Voir les toits et le relief extérieur au lieu du niveau actuel",()->ModuleSettings.data.atlasSurface,()->{ModuleSettings.data.atlasSurface=!ModuleSettings.data.atlasSurface;ModuleSettings.save();});
        slider("Taille","Largeur de la mini-carte",()->ModuleSettings.data.atlasSize,72,220," px",n->{ModuleSettings.data.atlasSize=(int)Math.round(n);ModuleSettings.save();});
        slider("Position X","De gauche à droite",()->ModuleSettings.data.atlasX,0,100," %",n->{ModuleSettings.data.atlasX=(int)Math.round(n);ModuleSettings.save();});
        slider("Position Y","De haut en bas",()->ModuleSettings.data.atlasY,0,100," %",n->{ModuleSettings.data.atlasY=(int)Math.round(n);ModuleSettings.save();});
        action("Relevés du monde","Sauvegardés jusqu’à 6 h, heure de Paris",()->"Effacer",ChunkAtlas::clearRadar);
    }
}
