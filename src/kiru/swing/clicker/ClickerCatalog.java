package kiru.swing.clicker;

import java.util.List;

public final class ClickerCatalog {
    public record Zone(String id,String name,String description,String icon,String color,double health,double reward,double unlockCost,double requiredBlocks){}
    public record Machine(String id,String name,String description,String icon,double baseCost,double growth,double damage,String zone){}
    public record Upgrade(String id,String name,String description,String icon,String currency,double baseCost,double growth,int maxLevel,String kind,double power){}
    public record Research(String id,String name,String description,String icon,String currency,double cost,String requires,String kind,double power){}
    public record Objective(String id,String name,String description,String metric,double target,double coins,double gems,double essence,double stars){}
    public record Relic(String id,String name,String description,String icon,double blocks,double bonus){}
    public static final List<Zone> ZONES=List.of(
        new Zone("quarry","Carrière oubliée","Les premières veines sous les collines.","stone","#91ada2",20,5,0,0),
        new Zone("copper","Galeries de cuivre","Un réseau d’ateliers oublié sous la roche.","copper","#dc9e73",160,48,1250,40),
        new Zone("crystal","Cavernes de cristal","Les parois chantent à chaque coup de pioche.","crystal","#8ecfc8",1500,540,125000,500),
        new Zone("nether","Forge du Nether","Des veines anciennes, baignées dans la chaleur.","nether","#e9976b",18000,7600,25000000,2000),
        new Zone("end","Vestiges de l’End","Une pierre légère, chargée d’énergie astrale.","end","#bc9ce3",280000,134400,3000000000d,10000),
        new Zone("astral","Abîme astral","Le cœur de la mine brille au-delà du vide.","astral","#99b9f0",5500000,2970000,500000000000d,30000));
    public static final List<Machine> MACHINES=List.of(
        new Machine("apprentice","Apprenti mineur","Un premier compagnon pour travailler en continu.","miner",15.0,1.16,1,"quarry"),
        new Machine("cart","Wagonnet de chantier","Des rails et de bonnes roues pour une mine plus rapide.","cart",240.0,1.17,9,"quarry"),
        new Machine("drill","Foreuse à cuivre","Une mécanique fiable, taillée pour la roche dense.","drill",8800.0,1.18,80,"copper"),
        new Machine("crew","Équipe des galeries","Les équipes se relaient pendant que vous explorez.","miner",228000.0,1.18,650,"copper"),
        new Machine("resonator","Résonateur cristallin","Les vibrations traversent les veines les plus épaisses.","crystal",8160000.0,1.19,5200,"crystal"),
        new Machine("golem","Golem des profondeurs","Une force tranquille qui ne quitte jamais son poste.","golem",276480000.0,1.19,42000,"crystal"),
        new Machine("furnace","Fourneau infernal","La chaleur fissure les blocs avant l’extraction.","furnace",9523200000.0,1.20,340000,"nether"),
        new Machine("laser","Laser de lave","Un faisceau stable pour les matériaux les plus anciens.","laser",331776000000.0,1.20,2800000,"nether"),
        new Machine("portal","Portail d’extraction","Un réseau de portails transporte toute votre production.","portal",11550720000000.0,1.21,23000000,"end"),
        new Machine("sentinel","Sentinelle du vide","Une machine dont personne ne se souvient du créateur.","sentinel",403046400000000.0,1.21,190000000,"end"),
        new Machine("observatory","Observatoire astral","Cartographie les veines avant même de les atteindre.","observatory",1.4155776e+16,1.22,1600000000,"astral"),
        new Machine("core","Cœur de singularité","La dernière machine. Une mine entière dans une étincelle.","core",5.0331648e+17,1.23,13500000000d,"astral"));
    public static final List<Upgrade> UPGRADES=List.of(
        new Upgrade("edge","Tranchant renforcé","Chaque niveau ajoute 75 % de dégâts de base au clic.","pickaxe","coins",25,2.25,40,"click",.75),
        new Upgrade("grip","Manche équilibré","Chaque niveau ajoute 10 % à vos dégâts au clic.","pickaxe","coins",90,1.85,30,"click",.10),
        new Upgrade("gears","Engrenages précis","Chaque niveau augmente la production des machines de 20 %.","gear","coins",250,2.10,35,"passive",.20),
        new Upgrade("crates","Caisses renforcées","Chaque niveau augmente les crédits par bloc de 15 %.","chest","coins",400,2.20,30,"reward",.15),
        new Upgrade("luck","Loupe de prospecteur","Chaque niveau améliore vos gains de gemmes de 10 %.","gem","gems",10,1.65,20,"gems",.10),
        new Upgrade("focus","Frappe précise","Chaque niveau ajoute 1 % de chance de coup critique.","target","gems",16,1.75,20,"crit",.01),
        new Upgrade("combo","Rythme du mineur","Chaque niveau renforce le bonus du rythme au clic.","spark","coins",900,2.25,15,"combo",.10),
        new Upgrade("alloy","Alliage des profondeurs","Chaque niveau renforce tous vos dégâts de 15 %.","ingot","essence",12,1.8,20,"all",.15),
        new Upgrade("training","École des mineurs","Chaque niveau améliore les machines de 35 %.","book","gems",30,1.9,20,"passive",.35),
        new Upgrade("condenser","Condenseur d’essence","Chaque niveau augmente les gains d’essence de 15 %.","essence","essence",25,1.85,15,"essence",.15),
        new Upgrade("prism","Prisme du vide","Chaque niveau améliore les crédits de 30 %.","prism","essence",60,2.1,15,"reward",.30),
        new Upgrade("constellation","Constellation gravée","Chaque niveau renforce tous vos dégâts de 12 %.","star","stars",5,2.2,15,"all",.12),
        new Upgrade("survey_tools","Marques de taille","Des repères dans la roche ajoutent 12 % de dégâts au clic par niveau.","map","coins",1800,1.9,25,"click",.12),
        new Upgrade("efficient_carts","Essieux graissés","Chaque niveau améliore la production des machines de 12 %.","cart","coins",6000,1.9,25,"passive",.12),
        new Upgrade("reinforced_drills","Pointes interchangeables","Les foreuses progressent mieux : +15 % de production par niveau.","drill","gems",80,1.65,25,"passive",.15),
        new Upgrade("resonant_tips","Pointes résonantes","Chaque niveau ajoute 18 % de dégâts au clic.","crystal","gems",150,1.65,25,"click",.18),
        new Upgrade("gem_sorters","Trieuses optiques","Chaque niveau augmente les gains de gemmes de 12 %.","prism","coins",180000,1.9,25,"gems",.12),
        new Upgrade("heat_shields","Tabliers de basalte","Chaque niveau améliore la production des machines de 18 %.","furnace","essence",120,1.7,25,"passive",.18),
        new Upgrade("magma_pistons","Pistons de magma","Chaque niveau ajoute 10 % à tous vos dégâts.","nether","coins",18000000,1.95,25,"all",.10),
        new Upgrade("void_edges","Tranchants du vide","Chaque niveau ajoute 25 % de dégâts au clic.","end","essence",400,1.75,25,"click",.25),
        new Upgrade("ender_logistics","Rails de l’End","Chaque niveau augmente les crédits par bloc de 12 %.","portal","gems",1200,1.75,25,"reward",.12),
        new Upgrade("astral_cores","Noyaux stabilisés","Chaque niveau améliore la production des machines de 25 %.","core","essence",2200,1.8,30,"passive",.25),
        new Upgrade("stellar_pulse","Impulsion stellaire","Chaque niveau augmente les gains d’essence de 18 %.","star","gems",6000,1.8,30,"essence",.18),
        new Upgrade("heirloom","Sceau de transmission","Un souvenir d’ascension ajoute 8 % à tous vos dégâts par niveau.","book","stars",12,2.4,20,"all",.08));
    public static final List<Research> RESEARCH=List.of(
        new Research("survey","Cartographie","Crédits par bloc : +25 %.","map","gems",20,"","reward",.25),
        new Research("hydraulics","Hydraulique","Production des machines : +50 %.","gear","gems",45,"survey","passive",.50),
        new Research("fracture","Géologie des fractures","Dégâts au clic : +75 %.","pickaxe","gems",90,"survey","click",.75),
        new Research("polish","Taille des gemmes","Gains de gemmes : +50 %.","gem","gems",140,"hydraulics","gems",.50),
        new Research("thermal","Fracturation thermique","Tous les dégâts : +50 %.","furnace","essence",80,"fracture","all",.50),
        new Research("echo","Échos souterrains","Gains d’essence : +75 %.","essence","essence",150,"polish","essence",.75),
        new Research("autonomy","Ateliers autonomes","Production des machines : +100 %.","golem","essence",300,"thermal","passive",1),
        new Research("precision","Optique astrale","Chance critique : +10 %.","prism","essence",500,"echo","crit",.10),
        new Research("memory","Mémoire des profondeurs","Tous les dégâts : +100 %.","book","stars",12,"autonomy","all",1),
        new Research("horizon","Horizon des mondes","Crédits par bloc : +60 %.","star","stars",30,"memory","reward",.6),
        new Research("drilling_math","Calcul des galeries","Production des machines : +30 %.","drill","gems",120,"hydraulics","passive",.30),
        new Research("salvage_lines","Récupération des éclats","Crédits par bloc : +20 %.","cart","gems",150,"fracture","reward",.20),
        new Research("crystal_memory","Mémoire cristalline","Dégâts au clic : +40 %.","crystal","gems",350,"polish","click",.40),
        new Research("deep_samples","Échantillons profonds","Gains d’essence : +25 %.","essence","gems",450,"polish","essence",.25),
        new Research("heat_exchange","Échange thermique","Production des machines : +40 %.","furnace","essence",450,"thermal","passive",.40),
        new Research("void_motors","Moteurs du vide","Tous les dégâts : +35 %.","portal","essence",1000,"autonomy","all",.35),
        new Research("astral_survey","Relevés astraux","Gains de gemmes : +40 %.","prism","essence",2000,"precision","gems",.40),
        new Research("eternal_archive","Archives de la mine","Tous les dégâts : +50 %.","book","stars",60,"horizon","all",.50));
    public static final List<Objective> MISSIONS=List.of(
        new Objective("mission_first","Premiers coups","Miner 10 blocs.","blocks",10,30,2,0,0),
        new Objective("mission_hands","Prendre le rythme","Donner 100 coups de pioche.","clicks",100,150,5,0,0),
        new Objective("mission_team","En bonne compagnie","Posséder 10 machines au total.","machines",10,500,10,0,0),
        new Objective("mission_copper","Changement de décor","Ouvrir deux zones.","zones",2,1500,15,2,0),
        new Objective("mission_veins","Sous la surface","Miner 250 blocs.","blocks",250,5000,25,5,0),
        new Objective("mission_science","Un peu de méthode","Terminer trois recherches.","research",3,12000,40,10,0),
        new Objective("mission_industry","Industrie souterraine","Posséder 50 machines.","machines",50,45000,60,20,0),
        new Objective("mission_crystal","Éclat des galeries","Ouvrir quatre zones.","zones",4,150000,100,40,0),
        new Objective("mission_depth","La mine ne dort jamais","Miner 2 500 blocs.","blocks",2500,500000,150,80,0),
        new Objective("mission_empire","Une mine à votre nom","Gagner 10 millions de crédits au total.","coins",10000000,1000000,200,120,1),
        new Objective("mission_restart","Un nouveau départ","Accomplir un prestige.","prestige",1,0,50,20,2),
        new Objective("mission_horizon","Tout au bout du monde","Ouvrir les six zones dans une même expédition.","zones",6,100000000,500,300,5),
        new Objective("mission_workshops","Les ateliers au complet","Posséder 200 machines dans cette expédition.","machines",200,2500000,150,80,1),
        new Objective("mission_specialist","Une spécialité à soi","Acheter 100 niveaux d’amélioration dans cette expédition.","upgrades",100,5000000,250,120,1),
        new Objective("mission_scholar","La roche n’a plus de secret","Terminer 15 recherches.","research",15,10000000,500,250,2),
        new Objective("mission_expert","Au bout des branches","Terminer les 18 recherches ordinaires.","research",18,50000000,1500,600,5),
        new Objective("mission_million","Un million de traces","Extraire un million de blocs au total.","blocks",1000000,10000000,500,150,2),
        new Objective("mission_collector","Un mur de souvenirs","Ouvrir 100 paquets au total.","packs",100,25000000,800,300,2),
        new Objective("mission_veteran","Toujours plus profond","Accomplir 10 ascensions.","prestige",10,50000000,1000,500,5),
        new Objective("mission_city","Une cité souterraine","Posséder 500 machines dans cette expédition.","machines",500,100000000,2000,1000,5));
    public static final List<Objective> ACHIEVEMENTS=List.of(
        achievement("achievement_click_1","La première fissure","clicks",1,1,0,0),
        achievement("achievement_click_1000","Main de mineur","clicks",1000,15,0,0),
        achievement("achievement_click_10000","Pioche infatigable","clicks",10000,100,20,0),
        achievement("achievement_blocks_100","Un beau tas de roche","blocks",100,5,0,0),
        achievement("achievement_blocks_1000","Les profondeurs répondent","blocks",1000,25,5,0),
        achievement("achievement_blocks_10000","Un paysage nouveau","blocks",10000,150,40,1),
        achievement("achievement_blocks_100000","Architecte du sous-sol","blocks",100000,500,150,3),
        achievement("achievement_coins_1000","Première caisse","coins",1000,5,0,0),
        achievement("achievement_coins_1000000","Le premier million","coins",1000000,50,10,0),
        achievement("achievement_coins_1000000000","Magnat des galeries","coins",1000000000,250,100,3),
        achievement("achievement_machines_25","Une équipe solide","machines",25,15,5,0),
        achievement("achievement_machines_100","Cité des ateliers","machines",100,80,25,1),
        achievement("achievement_research_5","Connaître la roche","research",5,50,20,1),
        achievement("achievement_research_10","Bibliothèque astrale","research",10,150,100,3),
        achievement("achievement_zones_3","Explorateur","zones",3,20,5,0),
        achievement("achievement_zones_6","Au-delà des cartes","zones",6,150,50,2),
        achievement("achievement_prestige_1","Sous un nouveau ciel","prestige",1,25,10,1),
        achievement("achievement_prestige_5","Éternel retour","prestige",5,100,50,5),
        achievement("achievement_click_100000","Le rythme des profondeurs","clicks",100000,500,100,3),
        achievement("achievement_blocks_10000000","Toute une montagne","blocks",10000000,1000,300,5),
        achievement("achievement_blocks_100000000","La mémoire des galeries","blocks",100000000,2500,1000,10),
        achievement("achievement_coins_trillion","Économie des mondes","coins",1000000000000d,1000,500,5),
        achievement("achievement_prestige_25","Vingt-cinq nouveaux départs","prestige",25,2500,1000,10),
        achievement("achievement_packs_500","Cabinet des merveilles","packs",500,1500,600,5));
    public static final List<Relic> RELICS=List.of(
        new Relic("relic_lamp","Lampe du premier mineur","Une lueur qui ne s’éteint jamais.","lantern",25,.01),
        new Relic("relic_coin","Pièce de cuivre","Une petite fortune polie par les années.","coin",100,.01),
        new Relic("relic_map","Carte effacée","Les chemins changent, pas votre curiosité.","map",500,.02),
        new Relic("relic_prism","Prisme fendu","Chaque fracture révèle une nouvelle couleur.","prism",2000,.02),
        new Relic("relic_gear","Engrenage ancien","Il attendait simplement de tourner à nouveau.","gear",10000,.03),
        new Relic("relic_heart","Cœur de basalte","Une chaleur venue des premières forges.","nether",50000,.03),
        new Relic("relic_eye","Œil de l’End","Le vide vous regarde avec bienveillance.","end",250000,.04),
        new Relic("relic_star","Étoile captive","Un fragment du ciel, trouvé sous terre.","star",1000000,.04),
        new Relic("relic_crown","Couronne de roche","Les profondeurs reconnaissent leur gardien.","crown",5000000,.05),
        new Relic("relic_comet","Éclat de comète","Il a traversé le ciel pour finir dans votre mine.","astral",25000000,.05),
        new Relic("relic_hourglass","Sablier de quartz","Les grains tombent, les galeries restent.","hourglass",100000000,.07),
        new Relic("relic_seed","Graine de monde","Tout recommence dans une étincelle.","core",500000000,.10));
    private static Objective achievement(String id,String name,String metric,double target,double gems,double essence,double stars){return new Objective(id,name,"Atteindre "+formatTarget(target)+" "+switch(metric){case "clicks"->"clics";case "blocks"->"blocs minés";case "coins"->"crédits gagnés";case "machines"->"machines";case "research"->"recherches";case "zones"->"zones";case "packs"->"paquets ouverts";default->"prestiges";}+".",metric,target,0,gems,essence,stars);}
    private static String formatTarget(double value){return String.format(java.util.Locale.FRANCE,"%,.0f",value);}
    public static Zone zone(String id){return ZONES.stream().filter(value->value.id.equals(id)).findFirst().orElse(ZONES.getFirst());}
    public static Machine machine(String id){return MACHINES.stream().filter(value->value.id.equals(id)).findFirst().orElse(null);}
    public static Upgrade upgrade(String id){return UPGRADES.stream().filter(value->value.id.equals(id)).findFirst().orElse(null);}
    public static Research research(String id){return RESEARCH.stream().filter(value->value.id.equals(id)).findFirst().orElse(null);}
    public static Objective objective(String id){return java.util.stream.Stream.concat(MISSIONS.stream(),ACHIEVEMENTS.stream()).filter(value->value.id.equals(id)).findFirst().orElse(null);}
    private ClickerCatalog(){}
}
