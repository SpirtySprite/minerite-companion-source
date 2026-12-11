package kiru.swing.ui;

import kiru.swing.hud.SettingsScreen;
import java.util.List;
import java.util.function.IntConsumer;
import net.minecraft.client.gui.screens.Screen;

/** Native and embedded fallback for a direct choice, including keyboard navigation. */
public final class SettingChoiceScreen extends SettingsScreen {
    private final Screen parent;
    private final List<String> labels;
    private final int selected;
    private final IntConsumer apply;
    public SettingChoiceScreen(Screen parent,String title,String help,List<String> labels,int selected,IntConsumer apply){
        super(title,help);this.parent=parent;this.labels=List.copyOf(labels);this.selected=selected;this.apply=apply;
    }
    @Override protected void describe(){
        group("Choisir une valeur","Sélectionnez directement le résultat souhaité.");
        for(int i=0;i<labels.size();i++){int index=i;action(labels.get(i),i==selected?"Valeur actuelle":"Appliquer cette valeur",()->index==selected?"Sélectionné":"Choisir",()->{apply.accept(index);minecraft.gui.setScreen(parent);});}
    }
    @Override public void onClose(){minecraft.gui.setScreen(parent);}
}
