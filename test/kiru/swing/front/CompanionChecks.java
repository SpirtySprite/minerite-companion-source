package kiru.swing.front;

import com.google.gson.Gson;
import kiru.swing.i18n.FrenchUI;

public final class CompanionChecks {
    private static void require(boolean condition,String message){if(!condition)throw new AssertionError(message);}
    public static void main(String[] args){
        var favourites=new FrontSettings();favourites.favourites.add(FrontSettings.address(" PLAY.MINERITE.FR:25565 "));
        require(favourites.favourite("play.minerite.fr")&&favourites.favourite("play.minerite.fr:25565"),"Default port aliases split favourites");
        require(!favourites.favourite("play.minerite.fr:25566"),"Different server ports merged");
        require(FrontSettings.address("2001:db8::25565").equals("2001:db8::25565"),"Bare IPv6 address truncated");
        require(FrontSettings.address("[2001:db8::1]:25565").equals("[2001:db8::1]"),"Bracketed IPv6 port not normalised");
        var restored=new Gson().fromJson(new Gson().toJson(favourites),FrontSettings.class);
        require(restored.enabled&&restored.favourite("play.minerite.fr"),"Favourites lost after settings reload");
        var nativeOrder=java.util.List.of("other.fr","play.minerite.fr","last.fr");
        require(favourites.favouritesFirst(nativeOrder,s->s).equals(java.util.List.of("play.minerite.fr","other.fr","last.fr")),"Favourites are not first or remaining order changed");
        require(nativeOrder.getFirst().equals("other.fr"),"Favourite view changed Minecraft's stored order");
        require(new Gson().fromJson("{}",FrontSettings.class).favourites.isEmpty(),"Existing config migration");
        for(int sw:new int[]{320,427,640,854,960,1280,1920})for(int sh:new int[]{240,300,360,480,540,720,1080}){
            for(boolean pause:new boolean[]{false,true}){
                var landing=FrontLayout.fit(sw,sh,pause);
                require(landing.logoY()+landing.logoSize()+29<=landing.y(),"Landing branding overlaps primary actions");
                require(landing.y()+landing.row()+12<=landing.dockY(),"Landing actions overlap utility dock");
                require(landing.actionX(0,2)+landing.width()<landing.actionX(1,2)&&landing.actionX(1,2)+landing.width()<=sw,"Play actions overlap or clip");
                require(landing.dockX(0)>=0&&landing.dockX(4)+landing.dockSize()<=sw,"Utility dock escaped viewport");
                require(landing.dockY()+landing.dockSize()<sh,"Utility dock clipped");
                require(landing.x()>=0&&landing.x()+landing.width()<=sw,"Central actions clipped");
            }
            for(int count=2;count<=16;count++){
                var menu=FrontGeometry.menu(sw,sh,count);
                for(int i=0;i<count;i++){
                    require(menu.buttonX(i)>=menu.x()&&menu.buttonX(i)+menu.buttonWidth(i)<=menu.x()+menu.width(),"Front menu action outside horizontal bounds");
                    require(menu.buttonY(i)>=menu.y()+42&&menu.buttonY(i)+menu.buttonHeight(i)<=menu.y()+menu.height()-6,"Front menu action overlaps masthead or footer");
                    for(int j=0;j<i;j++)require(menu.buttonX(i)+menu.buttonWidth(i)<=menu.buttonX(j)||menu.buttonX(j)+menu.buttonWidth(j)<=menu.buttonX(i)||menu.buttonY(i)+menu.buttonHeight(i)<=menu.buttonY(j)||menu.buttonY(j)+menu.buttonHeight(j)<=menu.buttonY(i),"Native menu actions overlap");
                }
                require(!menu.split()||menu.height()>=340,"Profile details do not fit short menu");
            }
            var browser=FrontGeometry.browser(sw,sh);
            require(browser.listY()+browser.rows()*browser.rowHeight()-6<=browser.footerY()-24,"Server rows overlap pagination or actions");
            require(browser.listWidth()-158>=60,"Server search field too narrow");
            require(!browser.split()||browser.listX()+browser.listWidth()+20<=browser.detailX(),"Server list overlaps details");
            require(browser.footerY()+24<=browser.y()+browser.height(),"Server controls outside frame");
        }
        require(FrenchUI.text("Pickaxe studio").equals("Atelier de pioches"),"Pioche terminology");
        require(FrenchUI.text("Back to Game").equals("Reprendre la partie"),"Pause translation");
        require(FrenchUI.text("MINING SESSION").equals("SESSION DE MINAGE"),"Uppercase HUD title");
        require(FrenchUI.text("Quantity: 64").equals("Quantité : 64"),"Dynamic quantity");
        require(FrenchUI.text("Shortcut: R").equals("Raccourci : R"),"Shortcut value changed");
        require(FrenchUI.text("10 saved sessions").equals("10 sessions enregistrées"),"Session count grammar");
        require(FrenchUI.text("1 saved sessions").equals("1 session enregistrée")&&FrenchUI.text("1 drops").equals("1 objet obtenu"),"Singular French grammar");
        require(FrenchUI.text("Custom server menus").equals("Menus du serveur personnalisés"),"Menu terminology");
        require(FrenchUI.text("KIRU  /  MINERITE").equals(kiru.swing.ui.ClientBrand.name()),"Old brand still visible");
        require(FrenchUI.text("Preset name").equals("Nom du préréglage"),"Accents lost");
        require(FrenchUI.text("Textures par Kiru").equals("Textures par Kiru"),"Creator credit modified");
        require(FrenchUI.text("My custom item 123").equals("My custom item 123"),"Unknown item name modified");
        require(FrenchUI.text("Gold Ingot").equals("Lingot d’or")&&FrenchUI.text("Netherite Scrap").equals("Fragment de Netherite"),"Screenshot vanilla item labels still English");
        require(FrenchUI.text("Pickaxe objectives").equals("Objectifs de la pioche")&&FrenchUI.text("Objectives complete").equals("Objectifs terminés"),"Objective HUD footer untranslated");
        require(FrenchUI.text("Inventory live / storage last seen").equals("Inventaire à jour · stockages mémorisés"),"Craft HUD storage footer untranslated");
        require(FrenchUI.text("Browsing history").equals("Historique du tchat")&&FrenchUI.text("Live chat").equals("Messages en direct"),"Chat state untranslated");
        for(int i=0;i<4000;i++)require(FrenchUI.text("Quantity: "+i).equals("Quantité : "+i),"Cached dynamic translation");
        System.out.println("MINERITE_COMPANION_CHECKS_PASSED saved favourites, IPv6/default ports, French UI copy, accents, dynamic values and bounded translation cache");
    }
}
