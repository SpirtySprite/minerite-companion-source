package kiru.swing.modules;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import kiru.swing.mixin.NoelDialogAccess;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.dialog.DialogScreen;
import net.minecraft.client.gui.screens.dialog.WaitingForResponseScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.server.dialog.body.PlainMessage;
import net.minecraft.server.dialog.input.TextInput;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;

/** One explicit calendar click authorizes at most one matching dialog submission. */
public final class NoelRedeem {
    static final Map<Integer,String> CODES=Map.ofEntries(
        Map.entry(1,"zf7p5x"),Map.entry(2,"68fhn7"),Map.entry(3,"s4q29s"),
        Map.entry(4,"kjg997"),Map.entry(5,"8qh8q2"),Map.entry(6,"5jpd29"),
        Map.entry(7,"5rp6p3"),Map.entry(8,"6p6eaq"),Map.entry(9,"e3ha45"),
        Map.entry(10,"4ra2jk"),Map.entry(11,"x7m7zg"),Map.entry(12,"bb4s4r"),
        Map.entry(13,"h2cb87"));
    private static final Pattern DAY=Pattern.compile("\\b(?:jour|day|case)\\s*(?:n[o°]?\\s*|#\\s*)?(\\d{1,2})\\b");
    private static final Pattern DECEMBER=Pattern.compile("\\b(\\d{1,2})(?:er)?\\s+decembre\\b");
    private static final Pattern CONFIRM=Pattern.compile("(?:valider|confirmer|envoyer|verifier|soumettre|validate|confirm|submit|redeem|ok)(?: (?:le |mon |ce )?code)?");
    private static NoelRedeem pending;
    private final long clickedAt=System.nanoTime();
    private final String code;
    private final int day;
    private final Screen calendar;
    private int remaining=60, returnDelay;
    private Screen submitted;

    private NoelRedeem(int day,String code,Screen calendar){
        this.day=day;this.code=code;this.calendar=calendar;
    }
    static void cancel(){pending=null;AutoNoel.clear();}
    private static boolean allowed(int id){
        return NoelCalendar.openFor(id)&&NoelCalendar.settings().autoRedeem&&NoelCalendar.minerite();
    }
    static int dayAt(ChestMenu menu,int index){
        if(index<0||index>=menu.getRowCount()*9)return 0;
        var item=menu.getSlot(index).getItem();
        if(item.isEmpty())return 0;
        String name=item.getHoverName().getString();
        int named=NoelHolograms.day(name);
        if(named!=0)return named;
        var label=DAY.matcher(normalize(name));
        if(label.find()){
            int number=Integer.parseInt(label.group(1));
            return number>=1&&number<=24?number:0;
        }
        // Six columns of numbered items around the empty centre of the 9x6 calendar.
        int col=index%9,row=index/9;
        if(menu.getRowCount()!=6||row<1||row>4||col<1||col>7||col==4)return 0;
        int expected=(row-1)*6+col-(col>4?1:0);
        return item.getCount()==expected?expected:0;
    }
    public static void select(ChestMenu menu,int day){
        var mc=Minecraft.getInstance();
        if(!allowed(menu.containerId)||!NoelCalendar.codes().containsKey(day)||mc.player==null
                ||mc.gameMode==null||mc.player.containerMenu!=menu||!menu.getCarried().isEmpty())return;
        int selected=-1;
        for(int i=0;i<menu.getRowCount()*9;i++)if(dayAt(menu,i)==day){
            if(selected!=-1)return;
            selected=i;
        }
        if(selected>=0)mc.gameMode.handleContainerInput(menu.containerId,selected,0,ContainerInput.PICKUP,mc.player);
    }
    public static void clicked(Player player,int id,int slot){
        if(!allowed(id)||!(player.containerMenu instanceof ChestMenu menu)||menu.containerId!=id)return;
        AutoNoel.onClick();
        pending=null;
        if(!menu.getCarried().isEmpty())return;
        int day=dayAt(menu,slot);
        if(day==0)return;
        String code=NoelCalendar.codes().get(day);
        if(code!=null&&NoelHolograms.code(code))pending=new NoelRedeem(day,code,Minecraft.getInstance().gui.screen());
    }
    static void tick(Minecraft mc){
        var request=pending;
        if(request==null&&!AutoNoel.active())return;
        if(mc.player==null||mc.gameMode==null||!NoelCalendar.enabled()||!NoelCalendar.settings().autoRedeem){
            cancel();return;
        }
        if(request==null){AutoNoel.tick(mc);return;}
        if(--request.remaining<=0){
            AutoNoel.finish("Délai dépassé pour le jour "+request.day);
            cancel();return;
        }
        var screen=mc.gui.screen();
        if(request.submitted!=null){
            if(screen==request.submitted||screen instanceof WaitingForResponseScreen)return;
            if(screen!=null){pending=null;AutoNoel.tick(mc);return;}
            if(mc.player.containerMenu!=mc.player.inventoryMenu)return;
            if(AutoNoel.active()){
                if(!NoelPacing.canReopen(request.clickedAt,System.nanoTime()))return;
            }else if(request.returnDelay-->0)return;
            pending=null;
            mc.player.connection.sendCommand("noel");
            return;
        }
        if(AutoNoel.active()&&screen==request.calendar&&request.remaining<=40
                &&mc.player.containerMenu.getCarried().isEmpty()){
            // An unresponsive, already claimed tile must not be clicked repeatedly.
            pending=null;
            return;
        }
        if(screen==null||screen==request.calendar)return;
        pending=null;
        if(screen instanceof DialogScreen<?> dialog)request.submit(dialog);
        if(pending==null)AutoNoel.finish("Fenêtre non reconnue pour le jour "+request.day);
    }
    private static void collect(ContainerEventHandler root,List<GuiEventListener> widgets){
        for(var child:root.children()){
            if(child instanceof Button||child instanceof EditBox)widgets.add(child);
            else if(child instanceof ContainerEventHandler group)collect(group,widgets);
        }
    }
    private static String normalize(String value){
        return ModuleCatalog.normalize(NoelHolograms.clean(value)).replaceAll("\\h+"," ");
    }
    private boolean matches(String title,String label,String body,String key){
        String context=title+" "+label+" "+body;
        var days=DAY.matcher(context);
        while(days.find())if(Integer.parseInt(days.group(1))!=day)return false;
        var dates=DECEMBER.matcher(context);
        while(dates.find())if(Integer.parseInt(dates.group(1))!=day)return false;
        // Minerite calls the calendar field "Mot de passe". Never fill an ordinary password prompt.
        if(context.contains("mot de passe"))
            return title.contains("case")&&DAY.matcher(title).find()&&DECEMBER.matcher(body).find();
        return context.contains("code")||context.contains("noel")||context.contains("avent")||key.equalsIgnoreCase("code");
    }
    private void submit(DialogScreen<?> screen){
        var data=((NoelDialogAccess)screen).companion$dialog().common();
        if(data.inputs().size()!=1)return;
        var input=data.inputs().getFirst();
        if(!(input.control() instanceof TextInput text))return;
        var body=new StringBuilder();
        for(var element:data.body())if(element instanceof PlainMessage message)body.append(message.contents().getString()).append(' ');
        if(!matches(normalize(data.title().getString()),normalize(text.label().getString()),normalize(body.toString()),input.key()))return;
        var widgets=new ArrayList<GuiEventListener>();
        collect(screen,widgets);
        Button confirm=null;
        EditBox field=null;
        for(var widget:widgets){
            if(widget instanceof EditBox box&&box.visible&&box.active){
                if(field!=null)return;
                field=box;
            }else if(widget instanceof Button button&&button.visible){
                String label=ModuleCatalog.normalize(NoelHolograms.clean(button.getMessage().getString())).replaceAll("[^a-z ]","").strip();
                if(CONFIRM.matcher(label).matches()){
                    if(confirm!=null)return;
                    confirm=button;
                }
            }
        }
        if(field==null||!field.getValue().equals(text.initial()))return;
        field.setValue(code);
        if(!field.getValue().equals(code)||confirm==null||!confirm.active)return;
        submitted=screen;
        remaining=60;
        returnDelay=1;
        pending=this;
        AutoNoel.submitted();
        confirm.onPress(new KeyEvent(com.mojang.blaze3d.platform.InputConstants.KEY_RETURN,0,0));
    }
}
