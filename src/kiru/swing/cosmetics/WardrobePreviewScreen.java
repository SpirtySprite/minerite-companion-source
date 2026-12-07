package kiru.swing.cosmetics;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import kiru.swing.modules.ModuleSettings;
import kiru.swing.stats.StatsScreen.FlatButton;

public final class WardrobePreviewScreen extends Screen {
    private final Screen parent;
    private boolean back;
    private CosmeticAsset framedWing;
    private CosmeticAsset.Bounds wingBounds;
    private CosmeticAsset framedHat;
    private float hatTop;
    private FlatButton signatureButton;
    public WardrobePreviewScreen(Screen parent){this(parent,false);}
    public WardrobePreviewScreen(Screen parent, boolean back){
        super(Component.literal("Aperçu des cosmétiques"));
        this.parent=parent;
        this.back=back;
    }
    @Override protected void init(){
        int center=width/2;
        addRenderableWidget(new FlatButton(center-145,height-32,104,"Ailes précédentes",()->changeWing(-1)));
        addRenderableWidget(new FlatButton(center-36,height-32,72,"Retour",this::onClose));
        addRenderableWidget(new FlatButton(center+41,height-32,104,"Ailes suivantes",()->changeWing(1)));
        addRenderableWidget(new FlatButton(center-145,36,113,"Déployer / replier",()->{var s=LocalCosmetics.settings();s.wings=s.wings.equals("open")?"folded":"open";ModuleSettings.save();}));
        addRenderableWidget(new FlatButton(center-27,36,86,"Avant / dos",()->back=!back));
        signatureButton = addRenderableWidget(new FlatButton(center+64,36,81,"Signature",LocalCosmetics::playSignature));
    }
    private void changeWing(int direction) {
        LocalCosmetics.settings().stepWing(direction);
        ModuleSettings.save();
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
        g.fillGradient(0,0,width,height,kiru.swing.ui.UiOptions.current.tint(kiru.swing.ui.ClientSkin.PANEL),kiru.swing.ui.UiOptions.current.tint(kiru.swing.ui.ClientSkin.CANVAS));
        var settings=LocalCosmetics.settings();
        signatureButton.visible = LocalCosmetics.hasSignature();
        signatureButton.active = signatureButton.visible && !LocalCosmetics.signatureBusy();
        String title=settings.nocturne ? settings.currentWing().label : getTitle().getString();
        kiru.swing.hud.UiTheme.label(g,title,24,15,width-48,1.1f,kiru.swing.hud.UiTheme.TEXT,true);
        if(minecraft.player!=null){
            var renderer=minecraft.getEntityRenderDispatcher().getRenderer(minecraft.player);
            var state=renderer.createRenderState(minecraft.player,1);
            if(state instanceof net.minecraft.client.renderer.entity.state.AvatarRenderState avatar){
                avatar.bodyRot=(back?0:180)+(width/2f-mx)*.035f;avatar.yRot=0;avatar.xRot=0;
                avatar.walkAnimationSpeed=0;
                var wing = settings.nocturne ? LocalCosmetics.selectedWing() : null;
                if (wing != framedWing) {
                    framedWing = wing;
                    wingBounds = wing == null ? null : wing.bounds("folded_idle", "unfurl", "open_idle", "flourish");
                }
                float bottom = 0, top = avatar.boundingBoxHeight, radius = .6f;
                if (settings.braise) top += .14f;
                var hat = LocalCosmetics.accessory(CosmeticSettings.Slot.HAT);
                if (hat != framedHat) {
                    framedHat = hat;
                    hatTop = hat == null ? 0 : hat.y() / 16 + hat.bounds("idle").top() * hat.scale();
                }
                top = Math.max(top, hatTop);
                if (wingBounds != null) {
                    float size = wing.scale() * (float) settings.size;
                    bottom = Math.min(bottom, wing.y() / 16 + wingBounds.bottom() * size);
                    top = Math.max(top, wing.y() / 16 + wingBounds.top() * size);
                    radius = (float) Math.hypot(wing.x(), wing.z()) / 16 + wingBounds.radius() * size;
                }
                int scale = Math.max(1, (int) Math.min((height - 110) * .9f / (top - bottom),
                    (width - 40) * .94f / (2 * radius)));
                g.entity(avatar,scale,new org.joml.Vector3f(0,(top+bottom)/2,0),new org.joml.Quaternionf().rotateZ((float)Math.PI),new org.joml.Quaternionf(),20,66,width-20,height-44);
            }
        }
        super.extractRenderState(g,mx,my,delta);
    }
    @Override public void onClose(){minecraft.gui.setScreen(parent);}
    @Override public boolean isPauseScreen(){return false;}
}
