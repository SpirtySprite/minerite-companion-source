package kiru.swing.ui;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;

public final class DossierChecks {
    private static void verify(List<DossierLayout.Source> source){
        var plan=DossierLayout.arrange(source,280);var seen=new HashSet<Integer>();
        require(plan.rows().size()==source.size(),"Lore rows were lost or duplicated");
        for(var row:plan.rows()){
            require(seen.add(row.index()),"A source row appeared twice");
            require(row.x()>=0&&row.y()>=0&&row.x()+row.width()<=plan.width()&&row.y()+row.height()<=plan.height(),"Lore escaped its sheet");
        }
        for(int i=0;i<plan.rows().size();i++)for(int j=i+1;j<plan.rows().size();j++){
            var a=plan.rows().get(i);var b=plan.rows().get(j);
            require(a.x()+a.width()<=b.x()||b.x()+b.width()<=a.x()||a.y()+a.height()<=b.y()||b.y()+b.height()<=a.y(),"Lore rows overlap");
        }
    }
    private static List<DossierLayout.Source> source(List<String> text){
        var result=new ArrayList<DossierLayout.Source>();
        for(int i=0;i<text.size();i++)result.add(new DossierLayout.Source(i,text.get(i),text.get(i).length()*6,10));
        return result;
    }
    public static void main(String[] args){
        var fixture=source(List.of("Pioche · ULTIME","Fortune V","Efficiency IX","Autoloot III","Minage II","Autosell II","Grappin minier I","Marques d’excellence : ☆☆☆☆☆ (0)","","Level 115/115","\ue100 MAX","","Objectifs d’évolution :","✓ Atteindre le niveau max","✗ Posséder 1 lingot MYTHIQUE 0/1","✗ Posséder 3 lingots ANTIQUES 0/3","✓ Miner 10 fragments ANTIQUES","✓ Miner 500 débris","","/autosell pour gérer la vente auto."));
        verify(fixture);var sheet=DossierLayout.arrange(fixture,280);
        require(sheet.enchantLabels().size()==1&&sheet.rows().stream().filter(r->r.kind()==LoreSections.Kind.ENCHANTMENT).count()==6,"Enchantments were not grouped");
        require(sheet.objectives()==5&&sheet.completed()==3,"Objective summary guessed server progress");
        require(DossierLayout.enchantment("Grappin minier I")&&!DossierLayout.enchantment("Level 115/115")&&!DossierLayout.enchantment("Posséder 3 lingots"),"Ordinary lore treated as enchantments");
        var random=new Random(43);
        for(int n=0;n<500;n++){
            var lines=new ArrayList<String>();lines.add("Pioche "+n);
            for(int k=0;k<random.nextInt(70);k++)lines.add(fixture.get(random.nextInt(fixture.size())).text());
            verify(source(lines));
        }
        System.out.println("DOSSIER_CHECKS_PASSED real lore structure, enchantments, glyphs, complete row conservation, objective counts and 500 varied sheets");
    }
    private static void require(boolean value,String message){if(!value)throw new AssertionError(message);}
}
