package kiru.swing.modules;

 
public record PickaxePose(double x,double y,double z,double pitch,double yaw,double roll,double scaleX,double scaleY,double scaleZ) {
    public static PickaxePose of(ModuleSettings.Appearance settings,boolean thirdPerson,int handSign){
        double sign=settings.mirrorLeftHand?handSign:1;
        if(thirdPerson){var p=settings.thirdPerson;return new PickaxePose(p.x*sign,p.y,p.z,p.pitch,p.yaw*sign,p.roll*sign,p.size*p.stretchX,p.size*p.stretchY,p.size*p.stretchZ);}
        return new PickaxePose(settings.x*sign,settings.y,settings.z,settings.pitch,settings.yaw*sign,settings.roll*sign,settings.size*settings.stretchX,settings.size*settings.stretchY,settings.size*settings.stretchZ);
    }
}
