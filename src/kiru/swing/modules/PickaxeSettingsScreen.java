package kiru.swing.modules;

import kiru.swing.hud.SettingsScreen;
import java.util.List;
import java.util.function.DoubleSupplier;
import java.util.function.DoubleConsumer;

public final class PickaxeSettingsScreen extends SettingsScreen {
    private String presetName="Custom";private int preset;
    public PickaxeSettingsScreen(int section){super("Pickaxe settings","Precise poses, motion and profiles for every model");initialGroup(section);}
    private ModuleSettings.Appearance s(){return ModuleSettings.data.appearance;}
    private void control(String name,String help,DoubleSupplier value,double min,double max,String unit,DoubleConsumer change){
        sliderDefault(name,unit.equals("%")?100:0);
        preciseSlider(name,help,value,min,max,unit,v->{change.accept(v);save();});
    }
    @Override protected void describe(){
        group("General");
        action("Model library","Choose a bundled or imported pickaxe",()->"Browse",()->minecraft.gui.setScreen(new AppearanceScreen(this)));
        action("Player preview","Orbit your character with the current third-person pose",()->"Preview",()->minecraft.gui.setScreen(new PickaxePreviewScreen(this,new PreviewOrbit())));
        toggle("Appearance enabled","Apply this model and its appearance settings",()->s().enabled,()->{s().enabled=!s().enabled;save();});
        toggle("Remember each model","Restore each pickaxe's own pose, glint and motion",()->ModuleSettings.data.perModelAppearance,()->{ModuleSettings.rememberAppearance();ModuleSettings.data.perModelAppearance=!ModuleSettings.data.perModelAppearance;save();});
        toggle("Enchantment glint","Show enchantment shine on pickaxes",()->s().glint,()->{s().glint=!s().glint;save();});
        toggle("Mirror left hand","Mirror horizontal position, yaw and roll for the left arm",()->s().mirrorLeftHand,()->{s().mirrorLeftHand=!s().mirrorLeftHand;save();});

        group("First person");
        control("Model size","Scale in first person",()->s().size*100,40,160,"%",v->s().size=v/100);
        control("Left / right","Horizontal offset from the authored grip",()->s().x,-.6,.6,"",v->s().x=v);
        control("Up / down","Vertical offset from the authored grip",()->s().y,-.6,.6,"",v->s().y=v);
        control("Near / far","Depth offset from the authored grip",()->s().z,-.6,.6,"",v->s().z=v);
        control("Pitch","Tilt forwards or backwards",()->s().pitch,-180,180," degrees",v->s().pitch=v);
        control("Yaw","Turn the pickaxe left or right",()->s().yaw,-180,180," degrees",v->s().yaw=v);
        control("Roll","Rotate around the handle",()->s().roll,-180,180," degrees",v->s().roll=v);
        control("Width","Stretch the model on its X axis",()->s().stretchX*100,20,300,"%",v->s().stretchX=v/100);
        control("Height","Stretch the model on its Y axis",()->s().stretchY*100,20,300,"%",v->s().stretchY=v/100);
        control("Thickness","Stretch the model on its Z axis",()->s().stretchZ*100,20,300,"%",v->s().stretchZ=v/100);
        action("Reset first person","Restore the authored pose for this view",()->"Reset",()->{s().size=1;s().x=s().y=s().z=s().pitch=s().yaw=s().roll=0;s().stretchX=s().stretchY=s().stretchZ=1;save();});

        group("Third person");
        action("Player preview","Check the pose on your character",()->"Preview",()->minecraft.gui.setScreen(new PickaxePreviewScreen(this,new PreviewOrbit())));
        control("Model size","Scale in third person and the player preview",()->s().thirdPerson.size*100,20,250,"%",v->s().thirdPerson.size=v/100);
        control("Left / right","Offset at the player's hand",()->s().thirdPerson.x,-1,1,"",v->s().thirdPerson.x=v);
        control("Up / down","Offset at the player's hand",()->s().thirdPerson.y,-1,1,"",v->s().thirdPerson.y=v);
        control("Near / far","Offset at the player's hand",()->s().thirdPerson.z,-1,1,"",v->s().thirdPerson.z=v);
        control("Pitch","Tilt forwards or backwards",()->s().thirdPerson.pitch,-180,180," degrees",v->s().thirdPerson.pitch=v);
        control("Yaw","Turn the pickaxe left or right",()->s().thirdPerson.yaw,-180,180," degrees",v->s().thirdPerson.yaw=v);
        control("Roll","Rotate around the handle",()->s().thirdPerson.roll,-180,180," degrees",v->s().thirdPerson.roll=v);
        control("Width","Stretch on the X axis",()->s().thirdPerson.stretchX*100,20,300,"%",v->s().thirdPerson.stretchX=v/100);
        control("Height","Stretch on the Y axis",()->s().thirdPerson.stretchY*100,20,300,"%",v->s().thirdPerson.stretchY=v/100);
        control("Thickness","Stretch on the Z axis",()->s().thirdPerson.stretchZ*100,20,300,"%",v->s().thirdPerson.stretchZ=v/100);
        action("Reset third person","Restore the authored pose for this view",()->"Reset",()->{s().thirdPerson=new ModuleSettings.HandPose();save();});

        group("Animation");
        if(kiru.swing.weapons.ButterflyKnife.selected()){
            action("Inspecter Vesper","Jouer l’inspection du couteau. Une touche peut être assignée dans les contrôles Minecraft.",()->"Inspecter",()->{kiru.swing.weapons.ButterflyKnife.play("inspect");minecraft.gui.setScreen(null);});
            action("Faire tourner le couteau","Jouer la rotation des poignées",()->"Lancer",()->{kiru.swing.weapons.ButterflyKnife.play("fan");minecraft.gui.setScreen(null);});
            action("Lancer et rattraper","Jouer le lancer du couteau",()->"Lancer",()->{kiru.swing.weapons.ButterflyKnife.play("aerial");minecraft.gui.setScreen(null);});
            action("Ouvrir ou fermer Vesper","Replier la lame ou ouvrir le couteau",()->"Basculer",()->{kiru.swing.weapons.ButterflyKnife.fold();minecraft.gui.setScreen(null);});
        }
        action("Swing style","Choose your first-person arm motion",()->s().style,()->{var styles=List.of("Existing","Chop","Sweep","Snap","Vanilla","Still");s().style=styles.get((styles.indexOf(s().style)+1)%styles.size());save();});
        toggle("Model animations","Use the model's authored animations",()->s().authoredAnimation,()->{s().authoredAnimation=!s().authoredAnimation;save();});
        control("Swing strength","Overall strength for studio swing styles",()->s().swing*100,0,150,"%",v->s().swing=v/100);
        control("Swing travel","Movement amount for Existing, Chop, Sweep and Snap",()->s().swingTravel*100,0,300,"%",v->s().swingTravel=v/100);
        control("Swing pitch","Forwards and backwards rotation amount",()->s().swingPitch*100,0,300,"%",v->s().swingPitch=v/100);
        control("Swing yaw","Sideways rotation amount",()->s().swingYaw*100,0,300,"%",v->s().swingYaw=v/100);
        control("Swing roll","Handle rotation amount",()->s().swingRoll*100,0,300,"%",v->s().swingRoll=v/100);
        action("Reset motion","Restore the original motion settings",()->"Reset",()->{s().style="Existing";s().authoredAnimation=true;s().swing=s().swingTravel=s().swingPitch=s().swingYaw=s().swingRoll=1;save();});

        group("Presets");
        field("Preset name","Give this saved appearance a name",()->presetName,v->presetName=v);
        action("Save appearance","Save model, both views, glint and motion",()->"Save",()->{String name=presetName.strip();if(name.isEmpty())name="Custom";ModuleSettings.data.presets.put(name,ModuleSettings.copy(s()));save();message="Preset saved";});
        var names=new java.util.ArrayList<>(ModuleSettings.data.presets.keySet());
        if(!names.isEmpty()){
            preset=Math.min(preset,names.size()-1);
            action("Selected preset","Choose an appearance",()->names.get(preset),()->preset=(preset+1)%names.size());
            action("Load preset","Restore the model and all its settings",()->"Load",()->{ModuleSettings.rememberAppearance();ModuleSettings.data.appearance=ModuleSettings.copy(ModuleSettings.data.presets.get(names.get(preset)));s().sanitize();save();message="Preset loaded";});
            action("Delete preset","Remove the selected saved appearance",()->"Delete",()->{ModuleSettings.data.presets.remove(names.get(preset));preset=0;save();message="Preset deleted";});
        }
        action("Reset this model","Keep the model; reset its poses, glint and motion",()->"Reset",()->{String model=s().model;ModuleSettings.data.appearance=new ModuleSettings.Appearance();s().model=model;save();message="Model settings reset";});
    }
    private void save(){s().sanitize();ModuleSettings.save();}
    @Override protected String backLabel(){return "Pickaxe studio";}
    @Override protected String defaultStatus(){return ModuleSettings.data.perModelAppearance?"Saved for this model":"Shared across models";}
    @Override public void onClose(){if(inWorkbench())super.onClose();else minecraft.gui.setScreen(new AppearanceScreen());}
}
