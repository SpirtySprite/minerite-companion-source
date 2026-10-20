package kiru.swing.craft;
import kiru.swing.hud.SettingsScreen;
import net.minecraft.client.gui.screens.Screen;
public final class ExtraOwnedScreen extends SettingsScreen {
    private final Screen parent;
    public ExtraOwnedScreen(Screen parent){super("Extra owned","Optional additions for storage you cannot scan");this.parent=parent;}
    @Override protected void describe(){
        group("Manual counts");for(var item:CraftRecipes.ITEMS.values())field(item.name().replace("netherite fragment","frag.").replace("netherite ingot","ingot"),item.name()+" / Added to live and cached counts; zero removes",()->Long.toString(CraftingTracker.profile().extra.getOrDefault(item.id(),0L)),v->{try{long n=Long.parseLong(v);if(n<0||n>1_000_000_000_000L)throw new NumberFormatException();CraftingTracker.profile().extra.put(item.id(),n);CraftingTracker.changed();message="Manual addition saved";}catch(Exception e){message="Use a positive whole number, or zero";}});
        group("Reset");action("Clear manual additions","Keeps live inventory and storage snapshots",()->"Clear",()->{CraftingTracker.profile().extra.clear();CraftingTracker.changed();});
    }
    @Override protected String backLabel(){return "Calculator";}
    @Override public void onClose(){minecraft.gui.setScreen(parent);}
}
