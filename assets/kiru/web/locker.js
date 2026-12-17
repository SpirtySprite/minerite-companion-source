; // Ultralight locker. The game paints the clipped thumbnails and live player after the web pass.
function lockerPage(m) {
    var studio=m.kind==='studio';
    var paths={
        shirt:'M8 3l-6 3 2 6 3-1v10h10V11l3 1 2-6-6-3a4 4 0 0 1-8 0Z',
        wing:'M11 18C7 17 2 13 2 4l8 5 1 9ZM13 18c4-1 9-5 9-14l-8 5-1 9ZM3 10l5 3m13-3-5 3',
        hat:'M3 16h18v3H3zM6 16l1-9 5-2 5 2 1 9M6 12h12',
        mask:'M2 5l10 3 10-3-1 9-9 6-9-6-1-9Zm3 5 5 2m4 0 5-2',
        waist:'M2 8h20v8H2zM9 7h6v10H9zm-4 5h1m12 0h1',
        pet:'M6 11a1.6 2 0 1 0-3 0 1.6 2 0 1 0 3 0Zm15 0a1.6 2 0 1 0-3 0 1.6 2 0 1 0 3 0ZM11 6a1.6 2.5 0 1 0-3 0 1.6 2.5 0 1 0 3 0Zm5 0a1.6 2.5 0 1 0-3 0 1.6 2.5 0 1 0 3 0ZM6 18q6-13 12 0c1 5-4 2-6 2s-7 3-6-2Z',
        wrist:'M6 4l13 3-3 13-13-3zM5 8l13 3M4 13l13 3',
        ankle:'M4 4h8v9l8 3v4H4zM4 9h8m-8 8h13',
        star:'M12 2l2.8 7L22 12l-7.2 2.8L12 22l-2.8-7.2L2 12l7.2-3Z',
        eye:'M2 12q10-15 20 0-10 15-20 0Zm13 0a3 3 0 1 0-6 0 3 3 0 1 0 6 0Z',
        off:'M3 3l18 18M9 6Q16 3 22 12l-3 4m-4 2Q7 21 2 12l3-4',
        search:'M17 10a7 7 0 1 1-14 0 7 7 0 1 1 14 0ZM15 15l6 6',
        filter:'M2 4h20l-8 9v8l-4-2v-6Z',
        check:'M4 12l5 5L20 6', close:'M6 6l12 12M6 18 18 6',
        info:'M22 12A10 10 0 1 1 2 12a10 10 0 0 1 20 0ZM9 9a3 3 0 1 1 4 2.8c-1 .6-1 1.2-1 2.2m0 3v.2',
        gear:'M4 6h7m4 0h5M4 18h3m4 0h9M4 12h11m4 0h1M11 4h4v4h-4zM7 16h4v4H7zm8-6h4v4h-4z',
        flip:'M3 9c2-7 14-9 18 0v-5m0 5h-5M21 15c-2 7-14 9-18 0v5m0-5h5',
        sort:'M4 5h12M4 10h8m-8 5h5M18 10v10m-3-3 3 3 3-3',
        play:'M7 4v16l13-8Z',pick:'M3 4C11 2 20 10 21 18l-6-7-10 10-2-2L13 9Z',
        gem:'M2 9l5-6h10l5 6-10 12ZM2 9h20M12 3 8 9l4 12 4-12Z',
        expand:'M3 9V3h6m6 0h6v6M3 15v6h6m6 0h6v-6',
        folder:'M2 6V4h7l3 3h10v13H2ZM2 11h20',
        cube:'M12 2 3 7v10l9 5 9-5V7ZM3 7l9 5 9-5m-9 5v10',
        user:'M16 7a4 4 0 1 0-8 0 4 4 0 1 0 8 0ZM4 21q0-7 8-7t8 7Z'
    };
    function icon(k){
        return '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="'+paths[k]+'"/></svg>';
    }
    function btn(action,img,title,cls,label,disabled){
        return '<button class="lk-btn '+(cls||'')+'" data-action="'+action+'" title="'+title+'" aria-label="'+title+'" '+(disabled?'disabled':'')+'>'+icon(img)+(label||'')+'</button>';
    }
    var symbols=studio?['pick','gem','star','wing','cube','folder']:['shirt','wing','hat','mask','waist','pet','wrist','ankle'];
    var categories=m.navigation.map(function(g,i){
        return btn(g.id,symbols[i],esc(g.label),'lk-nav'+(g.selected?' active':''),'<span>'+esc(g.label)+'</span><small>('+g.count+')</small>'+(g.worn?'<i></i>':''));
    }).join('');
    var rail=studio?
        btn('hand','user','Position en main','lk-nav','En main')+btn('swing','flip','Mouvement','lk-nav','Mouvement')+btn('presets','gear','Préréglages','lk-nav','Préréglages'):
        btn('visibility',m.enabled?'eye':'off','Afficher ou masquer la tenue','lk-nav',m.enabled?'Tenue visible':'Tenue masquée');
    var footer=studio?'<div class="lk-row">'+btn('folder','folder','Dossier des imports','lk-purple','Imports')+btn('reload','flip','Recharger les imports','lk-square')+'</div>':
        (m.showStudio?btn('studio','pick','Ouvrir les pioches','lk-purple','Pioches'):'');
    function hasPortrait(id){return /^kiru_library:skins\/(glacier|elytrae|hanami|polar|umbra)_pickaxe$/.test(id);}
    var cards=m.items.map(function(item){
        var offline=studio&&!m.hasPlayer&&!hasPortrait(item.id);
        var body=offline?icon('pick'):'<span data-surface="card:'+esc(item.id)+'"></span>';
        return '<button data-action="try:'+esc(item.id)+'" class="lk-card'+(item.selected?' selected':'')+'" title="'+esc(item.label)+'"><div>'+body+
            (item.worn?'<i>'+icon('check')+'</i>':'')+'</div><strong>'+esc(item.label)+'</strong></button>';
    }).join('');
    var tools=m.hasPlayer&&m.choice?btn('isolate',m.isolated?'user':'cube',m.isolated?'Sur le joueur':'Objet seul','lk-square')+
        (m.isolated?'':studio?btn('enlarge','expand','Agrandir','lk-square')+btn('reset-view','flip','Recentrer','lk-square'):
            btn('flip','flip','Face ou dos','lk-square')+(m.signature?btn('signature','play','Jouer la signature','lk-square') :'')):'';
    var sort=['Récents','A – Z','Z – A'][m.order];
    var guidance=m.helpOpen?'<div class="lk-help"><b>Essayage</b>Sélectionnez une pièce puis cliquez sur Équiper. Faites glisser le modèle pour le tourner et utilisez la molette pour zoomer. Un clic droit recentre la vue.</div>':'';
    var cannotPreview=studio&&!m.hasPlayer&&m.choice&&!hasPortrait(m.choice);
    var stage= !m.choice?'':cannotPreview?'<div class="lk-join">L’aperçu de ce modèle est disponible en jeu.</div>':'<div class="lk-actor" data-surface="player"></div>';
    var action=m.worn?'Retirer':'Équiper';
    return '<div class="lk-host"><div class="lk-box"><aside class="lk-left"><header><b class="lk-logo"></b><h1>'+esc(m.title)+'</h1>'+
        btn('settings','gear','Réglages','lk-headgear')+'</header><div class="lk-menu">'+categories+'<hr>'+rail+'</div>'+
        (m.status?'<small>'+esc(m.status)+'</small>':'')+footer+'</aside>'+
        '<section class="lk-center"><header><div class="lk-search">'+icon('search')+
        '<input type="text" maxlength="80" id="search" placeholder="'+(studio?'Rechercher une pioche':'Rechercher un cosmétique')+'" value="'+esc(m.query)+'">'+
        (m.query?'<button data-studio-clear title="Effacer">'+icon('close')+'</button>':'')+'</div>'+
        btn('order','sort','Trier','lk-order',sort)+btn('equipped','filter','Afficher les pièces équipées','lk-square'+(m.wornOnly?' lk-on':''))+
        '</header><div class="scroll lk-scroll studio-model-scroll">'+(cards?'<div class="lk-grid">'+cards+'</div>':'<div class="lk-none">'+icon('search')+'<b>Aucun résultat</b><span>'+(m.wornOnly?'Désactivez le filtre des pièces équipées.':'Essayez un autre nom ou une autre catégorie.')+'</span></div>')+'</div></section>'+
        '<section class="lk-right"><header>'+btn('help','info','Aide','lk-wide'+(m.helpOpen?' lk-on':''),'Aide')+btn('back','close','Fermer','lk-square')+'</header>'+
        '<div class="lk-scene">'+guidance+'<div class="lk-tools">'+tools+'</div>'+stage+
        '<div class="lk-caption"><small>'+(m.choice?(m.worn?'Équipé':'Aperçu')+' · '+esc(m.kindLabel):'')+'</small><strong>'+esc(m.chosen||'')+'</strong></div></div>'+
        '<div class="lk-row">'+(studio?btn('native','pick','Restaurer la pioche d’origine','lk-square'):btn('settings','gear','Réglages de la tenue','lk-square'))+
        btn('equip',m.worn?'close':'check',action,'lk-wide lk-equip'+(m.worn?' lk-remove':''),action,!m.choice)+'</div></section></div></div>';
}
var standardSurfaceBoxes=window.surfaceBoxes;
window.surfaceBoxes=function(){
    if(!current||!current.locker)return standardSurfaceBoxes();
    var viewport=document.querySelector('.lk-scroll');
    if(!viewport)return '[]';
    var clip=viewport.getBoundingClientRect(),boxes=[];
    document.querySelectorAll('.lk-box [data-surface]').forEach(function(n){
        var r=n.getBoundingClientRect(),id=n.dataset.surface;
        var b={id:id,x:r.left,y:r.top,w:r.width,h:r.height};
        if(id!=='player'){
            if(r.bottom<=clip.top||r.top>=clip.bottom)return;
            b.clipTop=clip.top;b.clipBottom=clip.bottom;
        }
        boxes.push(b);
    });
    return JSON.stringify(boxes);
};
