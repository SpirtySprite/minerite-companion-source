package kiru.swing.wiki;

import java.nio.file.*;
import java.util.*;

public final class WikiChecks {
    public static void main(String[] args)throws Exception{
        require(WikiWebsite.allowed(WikiWebsite.HOME)&&WikiWebsite.allowed(WikiWebsite.HOME+"#progression"),"Live wiki entrypoint rejected");
        require(WikiWebsite.allowed("https://www.mineritecommunity.fr/guides/"),"Website navigation rejected");
        for(String url:List.of("http://mineritecommunity.fr/wiki/","https://mineritecommunity.fr.evil.example/","https://mineritecommunity.fr@evil.example/","file:///C:/Windows/","javascript:alert(1)","https://mineritecommunity.fr:8443/","https://mineritecommunity.fr/\n"))require(!WikiWebsite.allowed(url),"Unsafe in-game URL accepted");
        require(WikiWebsite.external("https://discord.com/")&&!WikiWebsite.external("file:///C:/Windows/")&&!WikiWebsite.external("https://user:pass@example.com/"),"External-link confirmation policy failed");
        WikiCatalog catalog;
        try(var reader=Files.newBufferedReader(Path.of("assets/kiru/wiki.json"))){catalog=WikiCatalog.read(reader);}
        require(catalog.entries.size()==66,"Wiki import is incomplete");
        require(catalog.search("","pioches","",Set.of()).size()==19,"Pickaxe evolutions missing");
        require(catalog.search("","prestiges","",Set.of()).size()==10,"Prestiges missing");
        require(catalog.search("","recettes","",Set.of()).size()==15,"Recipes missing");
        require(catalog.search("","minerais","nether",Set.of()).size()==6,"World filter mixes ore locations");
        var legendary=catalog.search("legendaire netherite","recettes","",Set.of());
        require(legendary.size()==2&&legendary.stream().anyMatch(e->e.id().equals("recette_lingot_de_netherite_legendaire")),"Accent-insensitive search should include the result and recipes using it");
        require(catalog.search("renaissance","prestiges","",Set.of()).getFirst().id().equals("prestige_10"),"Rewards not searchable");
        require(catalog.search("","favoris","",Set.of("prestige_3")).size()==1,"Favourites filter failed");
        require(catalog.search("zzzznoentry","tous","",Set.of()).isEmpty(),"Unknown query should be empty");
        require(catalog.entry("prestige_1").sections().getFirst().lines().equals(List.of("10M","100 niveaux d'XP")),"Prestige costs changed during import");
        require(catalog.entry("pioche_debutante").target().equals("Basique")&&catalog.entry("pioche_pulsar").target().equals("Void"),"Evolution direction inverted");
        require(catalog.reference("Posséder 3 lingot(s) Mythique").calculator().equals("mythique_ingot"),"Requirement did not link to recipe");
        require(catalog.reference("Atteindre la Pioche Primordial").id().equals("pioche_primordial"),"Prestige did not link to pickaxe");
        require(catalog.reference("Posséder 32 lingots d'astrallyth").title().equals("Lingot d'Astrallyth"),"Later ingot recipe link missing");
        require(catalog.reference("Atteindre le niveau 500")==null,"Level requirement linked to unrelated content");
        require(catalog.entry("recette_lingot_void").calculator().isEmpty(),"Unknown calculator identity invented");
        for(var e:catalog.entries)require(e.source().startsWith(catalog.source+"#"),"Wiki source link lost");
        int layouts=0;
        for(int w:new int[]{320,400,540,640,960,1920})for(int h:new int[]{240,300,480,1080}){
            var b=WikiGeometry.fit(w,h);
            require(b.x()>=0&&b.y()>=0&&b.x()+b.width()<=w&&b.y()+b.height()<=h,"Wiki exceeds screen");
            require(b.listHeight()>0&&b.listWidth()>0&&b.listY()+b.listHeight()<b.y()+b.height()-29,"Wiki scroll overlaps footer");
            if(b.split())require(b.detailWidth()>200&&b.detailX()>b.listX()+b.listWidth(),"Wiki columns overlap");
            layouts++;
        }
        System.out.println("WIKI_CHECKS_PASSED 66 sourced entries, progression direction, costs, recipes, world/search/bookmark filters, cross-links and "+layouts+" responsive layouts");
    }
    private static void require(boolean condition,String message){if(!condition)throw new AssertionError(message);}
}
