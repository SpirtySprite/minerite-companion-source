package fr.minerite.uilab;

import java.nio.file.*;
import java.util.Base64;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;

public final class SettingsPolishSmoke {
    private static void check(UltralightView view,String expression,String message){
        if(!view.evaluate(expression).equals("true"))throw new AssertionError(message+": "+view.evaluate(expression));
    }
    private static void frames(UltralightView view)throws Exception{for(int i=0;i<12;i++){view.render();Thread.sleep(16);}}
    private static void capture(UltralightView view,Path path)throws Exception{
        frames(view);var image=new BufferedImage(view.width(),view.height(),BufferedImage.TYPE_INT_ARGB);
        image.setRGB(0,0,view.width(),view.height(),view.pixels(),0,view.width());ImageIO.write(image,"png",path.toFile());
    }
    public static void main(String[] args)throws Exception{
        var root=Path.of(args[0]).toAbsolutePath();
        var html=Files.readString(root.resolve("assets/kiru/web/interface.html"))
            .replace("{{CSS}}",Files.readString(root.resolve("assets/kiru/web/interface.css")))
            .replace("{{SCRIPT}}",Files.readString(root.resolve("assets/kiru/web/interface.js")))
            .replace("{{FONT}}",Base64.getEncoder().encodeToString(Files.readAllBytes(root.resolve("assets/kiru/font/ui.ttf"))))
            .replace("{{LOGO}}",Base64.getEncoder().encodeToString(Files.readAllBytes(root.resolve("assets/kiru/textures/ui/minerite.png"))));
        try(var view=new UltralightView(root.resolve("build/ultralight-prototype/sdk"),1280,800,1,html)){
            frames(view);
            view.evaluate("""
                window.makePage=function(title){return {kind:'settings',title:title,subtitle:'Personnalisez votre interface',accent:'#df9867',ink:'#eceef3',muted:'#9097a5',line:'#556070',panel:'#10141c',background:'#0c1019',opacity:1,radius:12,layout:'COMPACT',surface:'SOLID',motion:false,light:false,section:'Style',navigation:[],footer:[{id:'back',label:'Retour'}],sections:[{id:'group:0',title:'Apparence',selected:true,rows:[{id:'row:0',type:'slider',label:'Taille du panneau',help:'Ajustez la taille sans changer les autres panneaux.',value:75,min:25,max:150,step:1,suffix:'%',default:100,precise:true},{id:'row:1',type:'toggle',label:'Afficher les détails',help:'Les informations supplémentaires restent visibles.',checked:true},{id:'row:2',type:'field',label:'Nom du panneau',value:'Session',help:'Le titre affiché sur votre HUD.'}]},{id:'group:1',title:'Options avancées',selected:false,rows:[{id:'row:3',type:'toggle',label:'Option indisponible',checked:false,disabled:true},{id:'row:4',type:'slider',label:'Valeur verrouillée',value:50,min:0,max:100,step:1,suffix:'%',default:50,precise:true,disabled:true},{id:'row:5',type:'field',label:'Texte verrouillé',value:'Indisponible',disabled:true},{id:'row:6',type:'action',label:'Action indisponible',value:'Ouvrir',disabled:true}]}]}};
                window.testModel=makePage('Session de minage');updatePage(testModel);
                """);
            frames(view);
            check(view,"document.querySelectorAll('.settings-section:not([hidden])').length===1","Settings did not isolate the selected group");
            check(view,"document.querySelectorAll('.slider-default-marker').length===2","Missing default markers");
            check(view,"document.querySelectorAll('[disabled]').length===5","Disabled controls are interactive");
            view.evaluate("document.querySelector('[data-section=\"group:1\"]').open=true;settingsQuery='verrou';filterSettings(settingsQuery)");
            frames(view);
            check(view,"Array.from(document.querySelectorAll('.setting-row')).filter(function(n){return getComputedStyle(n).display!=='none'}).length===2","Hidden settings are still laid out");
            view.evaluate("settingsQuery='';filterSettings('')");
            check(view,"document.querySelector('[data-section=\"group:0\"]').open&&document.querySelector('[data-section=\"group:1\"]').open","Search discarded expanded groups");
            view.evaluate("document.querySelector('[data-section=\"group:1\"]').open=false;filterSettings('verrou');testModel.sections[1].rows[0].help='État actualisé';updatePage(testModel);filterSettings('')");
            check(view,"!document.querySelector('[data-section=\"group:1\"]').open","Search permanently expanded collapsed groups");
            view.evaluate("var range=document.querySelector('[data-field=\"row:0\"]');range.value=90;range.dispatchEvent(new Event('input',{bubbles:true}))");
            check(view,"document.querySelector('[data-number=\"row:0\"]').value==='90'","Exact slider value stopped tracking");
            view.evaluate("window.stableRange=range;draggingControl=range;testModel.sections[0].rows[0].value=90;testModel.status='Enregistré';updatePage(testModel)");
            check(view,"document.querySelector('[data-field=\"row:0\"]')===stableRange&&pendingModel!==null","Slider replaced during drag");
            view.evaluate("window.dispatchEvent(new Event('blur'))");
            check(view,"draggingControl===null&&pendingModel===null&&!colourDragging","Focus loss left controls captured");
            view.evaluate("var nameField=document.querySelector('[data-field=\"row:2\"]');nameField.focus();nameField.value='Ancien texte';settingsQuery='verrou';filterSettings(settingsQuery);updatePage(makePage('Alertes de minerais'))");
            check(view,"settingsQuery===''&&document.querySelector('.scroll').scrollTop===0&&document.querySelector('[data-field=\"row:2\"]').value==='Session'","Another module inherited search or edited text");
            view.evaluate("document.querySelector('[data-field=\"row:2\"]').focus();testModel=makePage('Alertes de minerais');testModel.status='À jour';updatePage(testModel)");
            check(view,"document.activeElement.getAttribute('data-field')==='row:2'","Same-page update lost keyboard focus");
            for(var dimensions:new int[][]{{1280,800},{854,480},{640,480}}){
                view.resize(dimensions[0],dimensions[1],1);frames(view);
                check(view,"document.querySelector('.scroll').scrollWidth<=document.querySelector('.scroll').clientWidth+1","Settings overflow horizontally");
                capture(view,root.resolve("build/ultralight-prototype/settings-polish-"+dimensions[0]+".png"));
            }
            view.resize(1280,800,1);
            view.evaluate("""
                var hub=makePage('Modules');hub.kind='modules';hub.query='';hub.layout='STANDARD';hub.total=12;hub.active=8;hub.navigation=['Tous','Minage','Affichage','Apparence','Interfaces','Commandes'].map(function(n,i){return {id:'category:'+i,label:n,selected:i===0}});hub.footer=[{id:'shortcuts',label:'Raccourcis'},{id:'settings',label:'Réglages'},{id:'wiki',label:'Wiki'},{id:'addons',label:'Extensions'}];hub.cards=[['session','Session de minage','Objets obtenus, gains et historique des sessions','Minage'],['objectives','Objectifs d’évolution','Les conditions de votre prochaine pioche','Minage'],['crafting','Calculateur de fabrication','Recettes, stockages et ingrédients manquants','Minage'],['counters','Compteurs du serveur','Solde, gemmes et prestige','Affichage'],['fps','FPS','Votre fréquence d’images en jeu','Affichage'],['coordinates','Coordonnées','Position, direction et angles de vue','Affichage'],['studio','Atelier de pioches','Modèles, prise en main et animations','Apparence'],['textures','Textures des minerais','L’apparence de chaque minerai','Apparence'],['rarity','Contours de rareté','Retrouvez la rareté de vos objets au premier coup d’œil','Apparence'],['hotbar','Barre rapide','Taille, espacement et sélection des cases','Interfaces'],['chat','Chat','Canaux, transparence et historique','Interfaces'],['zoom','Zoom','Maintenez C et ajustez avec la molette','Commandes']].map(function(c,i){return {id:c[0],icon:c[0],label:c[1],help:c[2],category:c[3],checked:i<8,disabled:false,style:'SOLID'}});updatePage(hub);
                """);
            check(view,"document.querySelectorAll('.module-group').length===5","Module overview did not group tools by purpose");
            capture(view,root.resolve("build/ultralight-prototype/module-layout-refined.png"));
            view.evaluate("window.firstCard=document.querySelector('.module-card');window.beforeUpdates=window.uiUpdates;hub.cards[0].checked=false;hub.active=7;updatePage(JSON.parse(JSON.stringify(hub)))");
            check(view,"firstCard===document.querySelector('.module-card')&&window.uiUpdates===beforeUpdates&&!firstCard.querySelector('.switch').classList.contains('on')","Module toggle rebuilt the page");
            view.evaluate("takeEvents();document.querySelector('.module-card .switch').click()");
            check(view,"JSON.parse(takeEvents()).length===1","Toggle also opened its parent module");
            view.evaluate("resetPage()");
            check(view,"current===null&&settingsQuery===''&&!colourDragging","New-screen reset retained interaction state");
            System.out.println("SETTINGS_POLISH_PASSED disabled controls, search visibility and expansion, slider markers and values, stable drag, focus-loss recovery, isolated module state, focus retention and responsive layouts");
        }
    }
    private SettingsPolishSmoke(){}
}
