package kiru.swing.hud;
public final class PlayerStatusSettings {
    public enum Layout {COMPACT,FULL}
    public boolean enabled=true,numbers=true;
    public boolean hideAll;
    public boolean healthVisible=true,foodVisible=true,armorVisible=true,xpVisible=true,airVisible=true,mountVisible=true;
    public int mainIndicators(){return (healthVisible?1:0)+(foodVisible?1:0)+(armorVisible?1:0)+(xpVisible?1:0);}
    public boolean anyIndicators(){return mainIndicators()>0||airVisible||mountVisible;}
    public Layout layout=Layout.COMPACT;
    public double opacity=.8;
    public int offset=4;
    public String health="D7868F",food="D3AD76",armor="91AFCE",xp="AACB91";
    public void sanitize(){if(layout==null)layout=Layout.COMPACT;opacity=Math.clamp(Double.isFinite(opacity)?opacity:.8,0,1);offset=Math.clamp(offset,2,60);health=NameplateSettings.hex(health,"D7868F");food=NameplateSettings.hex(food,"D3AD76");armor=NameplateSettings.hex(armor,"91AFCE");xp=NameplateSettings.hex(xp,"AACB91");}
}
