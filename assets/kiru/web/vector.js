/* Vector presentation layer. Actions, validation, module state and persistence remain in Java. */
var vectorLastDirectory=null;
function vectorBrand(model){return '<div class="vector-brand"><span class="vector-mark" aria-hidden="true"></span><strong>'+esc(model.brand)+'</strong></div>';}
function frontMenu(model){
    var icons={modules:'tab',settings:'overlay',wardrobe:'cosmetics',clicker:'crafting',wiki:'servermenus'};
    var tools=(model.footer||[]).filter(function(a){return !!icons[a.id]});
    var other=(model.footer||[]).filter(function(a){return !icons[a.id]});
    return '<div class="vector-entry enter"><header>'+vectorBrand(model)+'<span>'+esc(model.username)+'</span></header>'+
        '<main><h1>'+esc(model.kind==='pause'?'Reprendre la partie':model.brand)+'</h1>'+
        '<div class="vector-entry-play">'+(model.actions||[]).map(function(a){return button(a,a.primary?'primary':'');}).join('')+'</div>'+
        '<nav class="vector-entry-tools" aria-label="Outils du client">'+tools.map(function(a){return '<button data-action="'+esc(a.id)+'"'+(a.disabled?' disabled':'')+'>'+moduleIcon(icons[a.id])+'<span>'+esc(a.label)+'</span></button>';}).join('')+'</nav></main>'+
        '<footer>'+other.map(function(a){return button(a,'quiet');}).join('')+'</footer></div>';
}
function vectorHeader(model,mode){
    var module=mode==='module',settings=mode==='settings';
    return '<header class="vector-header">'+vectorBrand(model)+'<nav aria-label="Navigation du client">'+
        button({id:module?'module:catalog':settings?'client:modules':'category:0',label:module&&model.module?model.module.returnLabel||'Modules':'Modules'},!settings?'vector-current':'')+
        (!module?button({id:settings?'client:hud':'hud',label:'Éditeur HUD'}):'')+
        (!module&&!settings?button({id:'settings',label:'Réglages'}):settings?'<span class="vector-current">Réglages</span>':'')+
        '</nav>'+button({id:module?'module:catalog':'back',label:module?'Retour aux modules':'Fermer'},'vector-close')+'</header>';
}
function libraryWordmark(model){
    return '<div class="library-wordmark"><span class="vector-mark"></span><strong>'+esc(model.brand)+'<small>CLIENT</small></strong></div>';
}
function shortcutWorkspace(model){
    var entries=model.entries||[];
    var filters=model.navigation.map(function(tab){
        return '<button data-action="'+esc(tab.id)+'" aria-pressed="'+!!tab.selected+'">'+esc(tab.label)+'</button>';
    }).join('');
    var rows=entries.map(function(row){
        var id=esc(row.id),label=esc(row.label);
        var help=row.clashes?'<small class="shortcut-clash">Aussi utilisé par '+esc(row.clashes)+'</small>':'';
        var binding=row.listening?'Appuyez…':esc(row.binding);
        return '<article id="binding-'+id+'" class="shortcut-row" data-setting-row="'+id+'"><div class="shortcut-name"><strong>'+label+'</strong>'+help+'</div>'+
            '<button class="shortcut-key" data-action="bind:'+id+'" aria-label="Modifier la touche de '+label+'" aria-pressed="'+!!row.listening+'">'+binding+'</button>'+
            '<div class="shortcut-row-tools"><button data-action="reset:'+id+'" title="Par défaut · '+esc(row.defaultKey)+'" aria-label="Rétablir '+label+'">Rétablir</button>'+
            '<button data-action="clear:'+id+'" aria-label="Effacer la touche de '+label+'"'+(row.unbound?' disabled':'')+'>Effacer</button></div></article>';
    }).join('');
    var active=model.capture;
    return '<main class="vector-shell shortcut-window"><header class="shortcut-head"><h1>Raccourcis</h1>'+
        '<div class="library-find">'+moduleIcon('zoom')+'<input id="search" maxlength="80" placeholder="Action ou touche…" aria-label="Rechercher une action ou une touche" value="'+esc(model.query||'')+'">'+
        (model.query?'<button data-directory-clear aria-label="Effacer la recherche">×</button>':'')+'</div>'+
        button({id:'back',label:'Retour'},'quiet')+'</header>'+
        '<nav class="shortcut-filters" aria-label="Afficher les raccourcis">'+filters+'</nav>'+
        '<section class="scroll shortcut-list" aria-label="Affectations">'+(rows||'<p class="empty">Aucun raccourci dans cette vue.</p>')+'</section>'+
        '<footer class="shortcut-footer'+(active?' listening':'')+'"><div role="status">'+(active?'<strong>'+esc(active)+'</strong><span>Appuyez sur une touche ou un bouton de souris. Échap annule, Suppr efface.</span>':esc(model.status))+'</div>'+
        (!active?button({id:'reset-all',label:'Tout rétablir'},'quiet'):'')+'</footer></main>';
}
function libraryNav(icon,label,attributes,caption){
    return '<button '+attributes+' title="'+esc(label)+'" aria-label="'+esc(label)+'">'+moduleIcon(icon)+'<span>'+esc(caption||label)+'</span></button>';
}
function vectorSidebar(model){
    var icons={quickActions:'zoom',wiki:'servermenus',addons:'crafting',shortcuts:'overlay'};
    var tools=(model.footer||[]).filter(function(a){return icons[a.id]});
    var filters=[['all','tab','Modules'],['favourites','objectives','Favoris'],['active','fps','Modules actifs']];
    return '<aside class="library-rail">'+libraryWordmark(model)+'<nav aria-label="Bibliothèque">'+filters.map(function(f){
        return libraryNav(f[1],f[2],'data-module-filter="'+f[0]+'" aria-pressed="'+(moduleFilter===f[0])+'"');
    }).join('')+'</nav><nav aria-label="Outils du client">'+tools.map(function(a){
        return libraryNav(icons[a.id],a.label,'data-action="'+esc(a.id)+'"',a.id==='quickActions'?a.label.split(' · ')[0]:a.label);
    }).join('')+'</nav><div class="library-dock">'+libraryNav('overlay','Réglages','data-action="settings"')+
        libraryNav('coordinates','Modifier le HUD','data-action="hud"')+'</div></aside>';
}
function vectorDirectoryRow(c,searching){
    var identity=window.vectorIdentities&&window.vectorIdentities[c.id],color=c.customAccent||(identity&&identity.color);
    var id=esc(c.id),label=esc(c.label),off=c.disabled?' disabled':'',accent=color?' style="--module-accent:#'+esc(color)+'"':'';
    if(c.customAccent)accent=' style="--module-accent:#'+esc(c.customAccent)+';--library-icon:#'+esc(c.customAccent)+'"';
    var hint=esc(c.disabled?c.reason:c.showDescription===false?'':c.help);
    function tool(action,name,icon,attributes){
        return '<button data-action="'+action+':'+id+'" title="'+name+'" aria-label="'+name+' · '+label+'" '+(attributes||'')+off+'>'+icon+'</button>';
    }
    var pin='<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linejoin="round" aria-hidden="true"><path class="pin-head" d="M7 3h10v2h-2v5l3 3v2H6v-2l3-3V5H7z"/><path d="M12 15v7"/></svg>';
    var gear='<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" aria-hidden="true"><path d="m9 3 1-1h4l1 3 3 1 3 1v4l-2 2-1 3 1 3-3 2-3-1-3 1-3-2 1-3-2-2-2-1V8l3-1 2-2z"/><circle cx="12" cy="12" r="3"/></svg>';
    var state=c.disabled?'Indisponible':c.checked?'Activé':'Désactivé';
    return '<article class="module-card vector-tile compact-tile '+(c.checked?'is-on':'is-off')+' '+esc(c.style||'')+'"'+accent+'>'+
        '<button class="tile-identity" role="switch" aria-checked="'+!!c.checked+'" data-action="toggle:'+id+'" title="'+state+' · '+label+'" aria-label="'+label+'"'+off+'>'+
        (c.showIcon===false?'':'<span>'+moduleIcon(c.id)+'</span>')+'<i class="tile-switch" aria-hidden="true"></i></button>'+
        '<div class="tile-details">'+(searching?'<small class="result-category">'+esc(c.category)+'</small>':'')+
        '<button class="tile-name" data-action="open:'+id+'" title="'+hint+'"'+off+'>'+label+'</button>'+
        (searching?(hint?'<span class="result-help">'+hint+'</span>':'')+'</div>':'')+
        '<div class="tile-tools">'+tool('pin','Favori',pin,'aria-pressed="'+!!c.favourite+'"')+tool('open','Réglages',gear)+'</div>'+(searching?'':'</div>')+'</article>';
}
var directoryRightPress=null;
document.addEventListener('mousedown',function(event){
    directoryRightPress=event.button===2?event.target.closest('.library-grid .compact-tile'):null;
});
document.addEventListener('contextmenu',function(event){
    if(event.target.closest('.library-grid .compact-tile'))event.preventDefault();
});
document.addEventListener('mouseup',function(event){
    var tile=directoryRightPress;
    directoryRightPress=null;
    if(event.button!==2||!tile||tile!==event.target.closest('.library-grid .compact-tile'))return;
    var settings=tile.querySelector('.tile-name');
    if(settings&&!settings.disabled){
        settings.focus({preventScroll:true});
        settings.click();
    }
});
function moduleDirectory(model){
    vectorLastDirectory=model;renderedModuleFilter=moduleFilter;
    var list=filteredCards(model);
    var heading=moduleFilter==='favourites'?'Favoris':moduleFilter==='active'?'Modules actifs':'Modules';
    var searching=!!(model.query||'').trim(),count=list.length+' '+(searching?'résultat':'module')+(list.length===1?'':'s');
    var empty=searching?'Aucun module trouvé.':moduleFilter==='favourites'?'Aucun favori dans cette catégorie.':'Aucun module dans cette vue.';
    return '<div class="vector-shell library-window">'+vectorSidebar(model)+'<main class="vector-main library-main">'+
        '<header class="library-head"><div><h1>'+heading+'</h1><p role="status">'+count+'</p></div>'+
        '<div class="library-find'+(searching?' has-query':'')+'">'+moduleIcon('zoom')+'<input id="search" maxlength="80" aria-label="Rechercher un module" placeholder="Rechercher un module…" value="'+esc(model.query||'')+'">'+
        (searching?'<button type="button" data-directory-clear aria-label="Effacer la recherche" title="Effacer la recherche">×</button>':'<kbd aria-hidden="true">/</kbd>')+'</div>'+
        '<button class="library-dismiss" data-action="back" title="Retour au jeu" aria-label="Retour au jeu">×</button></header>'+
        '<nav class="library-tabs" aria-label="Catégories">'+(model.navigation||[]).map(function(a){return '<button data-action="'+esc(a.id)+'" aria-current="'+(a.selected?'page':'false')+'">'+esc(a.label)+'</button>';}).join('')+'</nav>'+
        '<div class="scroll directory-results">'+(list.length?'<div class="library-grid'+(searching?' search-results':'')+'">'+list.map(function(c){return vectorDirectoryRow(c,searching)}).join('')+'</div>':'<div class="empty library-empty">'+empty+(searching?'<button type="button" data-directory-clear>Effacer la recherche</button>':'')+'</div>')+'</div></main></div>';
}
document.addEventListener('click',function(event){
    if(!event.target.closest('[data-directory-clear]'))return;
    var field=document.getElementById('search');
    field.value='';field.focus({preventScroll:true});field.dispatchEvent(new Event('input',{bubbles:true}));
});
var directoryIntent=null;
document.addEventListener('input',function(event){if(event.target.id==='search')directoryIntent=null});
document.addEventListener('mousedown',function(){directoryIntent=null});
function jumpToDirectoryResult(open){
    var button=document.querySelector('.library-grid .tile-name:not(:disabled)');
    if(!button)return;
    button.focus({preventScroll:true});button.scrollIntoView({block:'nearest',inline:'nearest'});
    if(open)button.click();
}
document.addEventListener('keydown',function(event){
    if(event.altKey||event.metaKey||event.ctrlKey||!event.target.closest||!event.target.closest('.library-window'))return;
    if(event.target.id==='search'&&(event.key==='Enter'||event.key==='ArrowDown')){
        event.preventDefault();
        if(event.repeat)return;
        if(current.query===event.target.value)jumpToDirectoryResult(event.key==='Enter');
        else directoryIntent={id:current.directoryId,query:event.target.value,open:event.key==='Enter'};
        return;
    }
    if(event.target.matches('.tile-name'))vectorGridKey(event,Array.from(document.querySelectorAll('.library-grid .tile-name')),'.module-card');
});
function vectorGridKey(event,buttons,cell){
    if(!buttons.length||!['ArrowDown','ArrowUp','ArrowLeft','ArrowRight','Home','End'].includes(event.key))return;
    var first=buttons[0].closest(cell).getBoundingClientRect().top;
    var cols=buttons.filter(function(b){return Math.abs(b.closest(cell).getBoundingClientRect().top-first)<1}).length;
    var i=buttons.indexOf(event.target),delta={ArrowDown:cols,ArrowUp:-cols,ArrowLeft:-1,ArrowRight:1}[event.key];
    var step=event.key==='End'?-1:event.key==='Home'?1:Math.sign(delta);
    var next=event.key==='Home'?0:event.key==='End'?buttons.length-1:Math.max(0,Math.min(buttons.length-1,i+delta));
    while(buttons[next]&&buttons[next].disabled)next+=step;
    event.preventDefault();
    if(buttons[next]){buttons[next].focus({preventScroll:true});buttons[next].scrollIntoView({block:'nearest',inline:'nearest'});}
}
document.addEventListener('keydown',function(event){
    if(event.ctrlKey||event.metaKey||event.altKey||!event.target.closest)return;
    var preferences=event.target.closest('.vector-preferences');
    if(!preferences)return;
    var grid=preferences.querySelector('.settings-launchers[open]:not([hidden])');
    if(!grid)return;
    var buttons=Array.from(grid.querySelectorAll('.destination-row:not([hidden]) button'));
    if(event.target.id==='settings-search'&&event.key==='ArrowDown'&&buttons.length){
        event.preventDefault();buttons[0].focus({preventScroll:true});buttons[0].scrollIntoView({block:'nearest'});
    }else if(event.target.matches('.settings-destination'))vectorGridKey(event,buttons,'.destination-row');
});
function vectorSectionNavigation(model){
    var groups=(model.navigation||[]).map(function(item){
        return '<button data-action="'+esc(item.id)+'" aria-current="'+(item.selected?'page':'false')+'"><strong>'+esc(item.label)+'</strong>'+
            (item.advanced?'<small>Avancé</small>':'')+'</button>';
    }).join('');
    return '<aside class="vector-sections">'+libraryWordmark(model)+'<nav class="vector-section-list" aria-label="Rubriques des réglages">'+groups+'</nav>'+
        '<div class="rail-settings-links">'+button({id:'client:modules',label:'Modules'})+button({id:'client:hud',label:'Éditeur HUD'})+'</div></aside>';
}
function settingsBody(model){
    var sections=model.sections||[{id:'group:0',title:model.section||'Réglages',rows:model.rows||[],selected:true}];
    return '<div class="settings-with-preview"><div class="settings-sections">'+sections.map(function(section){
        var launchers=section.rows.length>0&&section.rows.every(function(row){return row.role&&row.role.indexOf('destination:')===0});
        return '<details class="settings-section'+(launchers?' settings-launchers':'')+'" data-section="'+esc(section.id)+'" data-active="'+!!section.selected+'" '+(section.selected?'open':'hidden')+'><summary><span>'+esc(section.title)+'</span><span class="section-count">'+section.rows.length+' réglages'+(section.advanced?' · avancés':'')+'</span></summary>'+
        (section.help?'<p class="vector-section-help">'+esc(section.help)+'</p>':'')+settingRows(section)+'</details>';
    }).join('')+'<div role="status" class="settings-empty" hidden>Aucun réglage ne correspond à votre recherche. Les rubriques avancées sont aussi recherchées.</div></div>'+
        (model.preview?'<aside id="settings-live-preview" class="settings-preview">'+previewMarkup(model.preview)+'</aside>':'')+'</div>';
}
function vectorSearchFeedback(){
    return '<div class="vector-search-feedback" hidden><span role="status" aria-live="polite"></span><button data-vector-clear>Effacer</button></div>';
}
function settingsWorkspace(model){
    var id=model.customizationModule;
    var heading='<div class="vector-settings-title"><h1>'+esc(model.title||'Réglages')+'</h1>'+(model.subtitle?'<p>'+esc(model.subtitle)+'</p>':'')+'</div>';
    if(id)heading='<div class="vector-customization-title"><span class="vector-customization-symbol" aria-hidden="true">'+moduleIcon(id)+'</span>'+heading+'</div>';
    var back=id&&model.footer&&model.footer[0]||{id:'back',label:'Retour'};
    return '<div class="shell settings-shell vector-shell vector-preferences enter">'+vectorHeader(model,'settings')+
        '<div class="vector-body">'+vectorSectionNavigation(model)+'<main class="vector-main">'+heading+'<div class="vector-preference-search">'+settingsSearch()+vectorSearchFeedback()+'</div>'+
        '<div class="scroll vector-settings-scroll">'+settingsBody(model)+'</div></main></div><footer class="vector-foot">'+button(back,'quiet')+'<span class="status" role="status">'+esc(model.status||'')+'</span></footer></div>';
}
var vectorSettingsView={key:'',mode:'essential',section:''},vectorDialogReturn=null;
var vectorOriginalModuleIcon=moduleIcon;
moduleIcon=function(id){var entry=window.vectorIdentities&&(window.vectorIdentities[id]||window.vectorIdentities.extensions);if(!entry)return vectorOriginalModuleIcon(id);return '<svg class="vector-identity-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.65" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" style="color:var(--module-accent,#'+entry.color+')">'+entry.path+'</svg>';};
function vectorRows(model){return (model.sections||[{rows:model.rows||[]}]).reduce(function(all,s){return all.concat(s.rows||[])},[]);}
function settingRows(model){return '<div class="settings-list">'+(model.rows||[]).map(function(r){
    var off=r.disabled?' disabled':'',control='',id=esc(r.id);
    if(r.type==='action'&&r.role&&r.role.indexOf('destination:')===0){
        return '<div class="setting-row destination-row" data-setting-row="'+id+'" data-type="action" data-target-label="'+esc(r.value)+'"><button class="settings-destination" data-action="'+id+'"'+off+'>'+
            '<span class="destination-symbol">'+moduleIcon(r.role.slice(12))+'</span><span class="destination-arrow" aria-hidden="true">›</span>'+
            '<strong>'+esc(r.label)+'</strong><span class="destination-help">'+esc(r.help)+'</span></button></div>';
    }
    if(r.type==='toggle')control='<button class="switch vector-setting-toggle '+(r.checked?'on':'')+'" role="switch" aria-checked="'+!!r.checked+'" aria-label="'+esc(r.label)+'" data-action="'+id+'"'+off+'><i aria-hidden="true"></i><span class="vector-toggle-word" aria-hidden="true"></span></button>';
    else if(r.type==='slider'){
        var fill=(r.value-r.min)/(r.max-r.min)*100;
        control='<div class="slider-box vector-number-control"><div class="slider-head"><button data-vector-step="'+id+'" data-direction="-1" aria-label="Diminuer '+esc(r.label)+'"'+off+'>−</button><label class="number-value"><input type="text" inputmode="decimal" maxlength="16" data-number="'+id+'" data-min="'+r.min+'" data-max="'+r.max+'" value="'+esc(r.value)+'" aria-label="Valeur exacte : '+esc(r.label)+'"'+off+'><span>'+esc(r.suffix)+'</span></label><button data-vector-step="'+id+'" data-direction="1" aria-label="Augmenter '+esc(r.label)+'"'+off+'>+</button></div>'+
            '<div class="slider-track"><input type="range" data-field="'+id+'" data-suffix="'+esc(r.suffix)+'" min="'+r.min+'" max="'+r.max+'" step="'+r.step+'" value="'+r.value+'" style="--fill:'+fill+'%" aria-label="'+esc(r.label)+'"'+off+'></div>'+
            '<div class="vector-range-limits"><span>'+r.min+esc(r.suffix)+'</span>'+(r.default!=null?'<button data-vector-reset="'+id+'"'+off+'>Défaut : '+r.default+esc(r.suffix)+'</button>':'')+'<span>'+r.max+esc(r.suffix)+'</span></div></div>';
    }else if(r.type==='choice'){
        if((r.choices||[]).length<=4)control='<div class="vector-choice-chips" role="group" aria-label="'+esc(r.label)+'">'+r.choices.map(function(label,index){return '<button data-vector-choice="'+id+'" data-option="'+index+'" aria-pressed="'+(r.selected===index)+'"'+off+'>'+esc(label)+'</button>'}).join('')+'</div>';
        else control='<button class="vector-choice-open" data-vector-choice-open="'+id+'"'+off+'><span>'+esc((r.choices||[])[r.selected]||r.value)+'</span><span aria-hidden="true">⌄</span></button>';
    }else if(r.type==='field')control='<input class="vector-text-control" type="text" data-field="'+id+'" maxlength="256" value="'+esc(r.value)+'" aria-label="'+esc(r.label)+'"'+off+'>';
    else if(r.type==='action')control='<button class="vector-setting-action" data-action="'+id+'"'+off+'>'+esc(r.value||'Ouvrir')+' <span aria-hidden="true">↗</span></button>';
    else control='<span class="value vector-information">'+esc(r.value)+'</span>';
    return '<div class="setting-row vector-setting-row" data-setting-row="'+id+'" data-type="'+esc(r.type)+'"><div class="copy"><h3>'+esc(r.label)+'</h3>'+(r.help?'<p>'+esc(r.help)+'</p>':'')+'</div><div class="vector-setting-control">'+control+'</div></div>';
}).join('')+'</div>';}
function vectorProjection(model,query){
    return model.module.view!=='appearance'&&model.module.view!=='hud'&&vectorSettingsView.mode==='essential'&&!searchable(query)?'essential':'sections';
}
function vectorBookmark(fields){
    var viewport=fields.getBoundingClientRect();
    var mark={top:fields.scrollTop,width:fields.clientWidth,height:fields.clientHeight,
        bottom:fields.scrollTop>0&&fields.scrollHeight-fields.clientHeight-fields.scrollTop<1,
        open:Array.from(fields.querySelectorAll('details[open]')).map(function(group){return group.dataset.section;})};
    var first=Array.from(fields.querySelectorAll('[data-setting-row]')).find(function(row){
        var box=row.getBoundingClientRect();
        return box.height>0&&box.bottom>viewport.top&&box.top<viewport.bottom;
    });
    if(first){
        var box=first.getBoundingClientRect();
        mark.row=first.dataset.settingRow;
        mark.fraction=(viewport.top-box.top)/box.height;
    }
    return mark;
}
function vectorRestore(fields,mark){
    if(!mark)return;
    fields.querySelectorAll('details').forEach(function(group){group.open=mark.open.indexOf(group.dataset.section)!==-1;});
    if(mark.bottom){fields.scrollTop=fields.scrollHeight;return;}
    fields.scrollTop=mark.top;
    if(mark.row&&(mark.width!==fields.clientWidth||mark.height!==fields.clientHeight)){
        var first=Array.from(fields.querySelectorAll('[data-setting-row]')).find(function(row){return row.dataset.settingRow===mark.row;});
        if(first){
            var box=first.getBoundingClientRect();
            if(box.height)fields.scrollTop+=box.top-fields.getBoundingClientRect().top+mark.fraction*box.height;
        }
    }
}
function miningConsole(model){
    var session=model.miningSession,rows={},manual;
    model.sections.forEach(function(section){
        section.rows.forEach(function(row){
            if(row.role)rows[row.role]=row;
            if(row.role==='forward')manual=section;
        });
    });
    function fact(row,icon){
        return '<div class="mining-fact" data-setting-row="'+esc(row.id)+'">'+moduleIcon(icon)+'<div><dt>'+esc(row.label)+'</dt><dd class="value">'+esc(row.value)+'</dd></div></div>';
    }
    function command(row,label,disabled){
        return '<button data-action="'+esc(row.id)+'"'+(row.disabled||disabled?' disabled':'')+'>'+label+'</button>';
    }
    var status=session.active?session.activity:session.issue||'Prêt à démarrer';
    var title=session.mine||!session.forward?'Session de minage':'Marche automatique';
    var hint='La session utilise vos commandes manuelles et votre direction de départ.';
    if(!session.mine)hint='Le déplacement utilise l’objet que vous tenez en main.';
    else if(!session.forward)hint='Vous minez depuis votre position actuelle.';
    else if(rows.adaptive.checked)hint='Regardez dans la direction à miner et démarrez. Le trajet adapte ses demi-tours à la largeur creusée par votre pioche pour laisser deux blocs entre les galeries.';
    if(session.active&&rows.adaptive.checked)hint='Fermez les menus pour reprendre en jeu.';
    return '<section class="vector-essentials mining-console"><div class="mining-launch">'+
        '<div class="mining-heading">'+moduleIcon('session')+'<h2>'+title+'</h2></div>'+
        '<p class="mining-status" data-state="'+(session.issue?'blocked':session.active?'active':'ready')+'" role="status">'+esc(status)+'</p>'+
        (session.issue?'':'<p class="mining-instruction">'+hint+'</p>')+
        '<div class="mining-controls">'+command(rows.start,'Démarrer',session.active||!!session.issue)+command(rows.stop,'Arrêter',!session.active)+'</div></div>'+
        (session.mine?'<dl class="mining-facts">'+fact(rows.tool,'auto')+fact(rows.area,'coordinates')+'</dl>':'')+
        settingRows({rows:[rows.adaptive,rows.shortcut]})+
        '<button class="mining-manual" data-mining-group="'+esc(manual.id)+'">'+esc(manual.title)+' <span aria-hidden="true">›</span></button></section>';
}
function vectorModuleFields(model,searching){
    var m=model.module,view=m.view||'options',sections=model.sections||[{id:'group:0',title:'Réglages',rows:model.rows||[],selected:true}];
    if(view==='options'&&vectorSettingsView.mode==='essential'&&!searching){
        if(model.miningSession)return miningConsole(model);
        var basic=model.essentials||((sections.find(function(s){return !s.advanced})||sections[0]).rows||[]).slice(0,6);
        return '<section class="vector-essentials"><div class="vector-essentials-heading"><h2>Les réglages essentiels</h2><span>'+basic.length+' réglages rapides</span></div>'+settingRows({rows:basic})+'</section>'+(model.preview?'<aside id="settings-live-preview" class="settings-preview">'+previewMarkup(model.preview)+'</aside>':'');
    }
    return '<div class="settings-with-preview"><div class="settings-sections">'+sections.map(function(s,index){return '<details class="settings-section vector-all-section" data-section="'+esc(s.id)+'" '+(!s.advanced&&(s.selected||index===0)?'open':'')+'><summary><span>'+esc(s.title)+'</span><span class="section-count">'+s.rows.length+' réglages'+(s.advanced?' · avancés':'')+'</span></summary>'+(s.help?'<p class="vector-section-help">'+esc(s.help)+'</p>':'')+settingRows(s)+'</details>';}).join('')+'<div class="settings-empty" role="status" hidden>Aucun réglage trouvé. Essayez un autre mot.</div></div>'+(model.preview?'<aside id="settings-live-preview" class="settings-preview">'+previewMarkup(model.preview)+'</aside>':'')+'</div>';
}
function moduleEditor(model){
    var m=model.module,view=m.view||'options',key=m.id+'|'+view;
    if(vectorSettingsView.key!==key){vectorSettingsView={key:key,mode:'essential',section:model.section,places:{},beforeSearch:null};}
    else if(model.section!==vectorSettingsView.section){vectorSettingsView.section=model.section;vectorSettingsView.mode='all';}
    var tabs=[{id:'options',label:'Réglages',enabled:m.options!==false},{id:'appearance',label:'Apparence',enabled:m.canCustomize},{id:'hud',label:'HUD',enabled:m.hasHud}].filter(function(a){return a.enabled});
    return '<div class="vector-shell vector-module-simple inspector-window"><aside class="inspector-rail">'+libraryWordmark(model)+
        button({id:'module:catalog',label:'‹ '+(m.returnLabel||'Modules')},'inspector-back')+
        '<div class="inspector-identity">'+moduleIcon(m.id)+'<small>'+esc(m.category)+'</small><h1>'+esc(m.label)+'</h1></div>'+
        '<nav aria-label="Vues du module">'+tabs.map(function(a){return libraryNav(({options:'overlay',appearance:'cosmetics',hud:'coordinates'})[a.id],a.label,'data-action="module:'+a.id+'" aria-current="'+(a.id===view?'page':'false')+'"');}).join('')+'</nav>'+
        ((m.siblings||[]).length?'<button class="inspector-switch" data-vector-switch>Changer de module ⌄</button>':'')+'</aside>'+
        '<header class="inspector-head"><h2>'+esc((tabs.find(function(a){return a.id===view})||tabs[0]||{}).label||'Réglages')+'</h2>'+
        '<button data-action="module:favourite" aria-label="Favori" aria-pressed="'+!!m.favourite+'">'+(m.favourite?'★':'☆')+'</button>'+
        '<button data-action="module:toggle" role="switch" aria-checked="'+!!m.enabled+'"'+(m.allowed===false?' disabled':'')+'>'+(m.enabled?'Activé':'Désactivé')+'</button></header>'+
        '<div class="vector-body"><main class="vector-main"><div class="vector-module-intro">'+(view==='options'?'<div class="vector-mode-tabs" role="group" aria-label="Niveau de réglage"><button data-vector-mode="essential" aria-pressed="'+(vectorSettingsView.mode==='essential')+'">Essentiel</button><button data-vector-mode="all" aria-pressed="'+(vectorSettingsView.mode==='all')+'">Tous les réglages</button></div>':'')+settingsSearch()+
        ((model.sections||[]).length>1?'<button class="vector-section-jump" data-vector-sections>Rubriques ⌄</button>':'')+'</div>'+
        vectorSearchFeedback()+'<div class="scroll vector-settings-scroll" id="vector-module-fields" data-vector-source="'+vectorProjection(model,settingsQuery)+'">'+vectorModuleFields(model,!!searchable(settingsQuery))+'</div></main></div>'+
        '<footer class="vector-foot">'+button({id:'module:catalog',label:'‹ '+(m.returnLabel||'Modules')},'quiet')+'<span class="status" role="status">'+esc(model.status||'')+'</span>'+button({id:'back',label:view==='options'?'Terminé':'Retour'},'primary')+'</footer></div>';
}
var vectorLegacyFilterSettings=filterSettings;
var preferencesBrowse={places:{},beforeSearch:null,query:''};
function vectorFilterRows(fields,normalized,preferences){
    var words=normalized.split(/\s+/),shown=0;
    fields.querySelectorAll('.settings-section').forEach(function(section){
        var heading=section.querySelector('summary span').textContent,count=0;
        var rows=section.querySelectorAll('.setting-row');
        rows.forEach(function(row){
            var field=row.querySelector('input[type=text]');
            var text=normalized?searchable(heading+' '+row.textContent+' '+(row.dataset.targetLabel||'')+' '+(field?field.value:'')):'';
            var match=!normalized||words.every(function(word){return text.indexOf(word)!==-1;});
            row.hidden=!match;
            if(match)count++;
        });
        section.hidden=!count||(preferences&&!normalized&&section.dataset.active!=='true');
        if(!section.hidden&&(normalized||preferences))section.open=true;
        var counter=section.querySelector('.section-count');
        if(counter){
            if(!counter.hasAttribute('data-total-label'))counter.dataset.totalLabel=counter.textContent;
            counter.textContent=normalized&&count!==rows.length?count+' / '+rows.length:counter.dataset.totalLabel;
        }
        if(!section.hidden)shown+=count;
    });
    var empty=fields.querySelector('.settings-empty');
    if(empty)empty.hidden=shown>0;
    var feedback=document.querySelector('.vector-search-feedback');
    feedback.hidden=!normalized;
    if(normalized)feedback.querySelector('span').textContent=shown+' réglage'+(shown===1?'':'s');
}
filterSettings=function(query){
    var preferences=document.querySelector('.vector-preferences');
    var fields=preferences?preferences.querySelector('.vector-settings-scroll'):document.getElementById('vector-module-fields');
    if(!fields)return vectorLegacyFilterSettings(query);
    var normalized=searchable(query),browse=preferences?preferencesBrowse:vectorSettingsView;
    if(normalized&&!browse.beforeSearch)browse.beforeSearch=vectorBookmark(fields);
    if(!preferences){
        var source=vectorProjection(current,query);
        if(fields.dataset.vectorSource!==source){
            fields.innerHTML=vectorModuleFields(current,!!normalized);
            fields.dataset.vectorSource=source;
        }
    }
    vectorFilterRows(fields,normalized,!!preferences);
    if(!normalized&&browse.beforeSearch){
        vectorRestore(fields,browse.beforeSearch);
        browse.beforeSearch=null;
    }else if(normalized&&normalized!==browse.query)fields.scrollTop=0;
    browse.query=normalized;
};
function vectorRerenderSettings(){document.getElementById('root').innerHTML=render(current);filterSettings(settingsQuery);}
function vectorChangeMode(mode){
    var fields=document.getElementById('vector-module-fields');
    vectorSettingsView.places[vectorSettingsView.mode]=vectorSettingsView.beforeSearch||vectorBookmark(fields);
    vectorSettingsView.beforeSearch=null;
    vectorSettingsView.mode=mode;
    settingsQuery='';
    vectorRerenderSettings();
    vectorRestore(document.getElementById('vector-module-fields'),vectorSettingsView.places[mode]);
}
function vectorJumpSection(id){
    if(vectorProjection(current,'')==='essential')vectorChangeMode('all');
    else if(settingsQuery)vectorClearSearch();
    var fields=document.getElementById('vector-module-fields');
    var group=Array.from(fields.querySelectorAll('details')).find(function(node){return node.dataset.section===id;});
    if(!group)return;
    group.open=true;
    fields.scrollTop+=group.getBoundingClientRect().top-fields.getBoundingClientRect().top;
    group.querySelector('summary').focus({preventScroll:true});
    send(id,'');
}
function vectorClearSearch(){
    var input=document.getElementById('settings-search');
    settingsQuery=input.value='';
    filterSettings('');
    input.focus({preventScroll:true});
}
function vectorCloseDialog(){var dialog=document.getElementById('vector-picker-dialog');if(dialog)dialog.remove();if(vectorDialogReturn&&document.contains(vectorDialogReturn))vectorDialogReturn.focus({preventScroll:true});vectorDialogReturn=null;}
function vectorOpenDialog(kind,row){
    vectorCloseDialog();vectorDialogReturn=document.activeElement;
    var sections=kind==='section',modules=kind==='module',entries,title;
    if(sections){
        title='Rubriques';
        entries=current.sections.map(function(group){return {id:group.id,label:group.title,count:group.rows.length};});
    }else if(modules){
        title='Changer de module';
        entries=current.module.siblings||[];
    }else{
        title=row.label;
        entries=row.choices.map(function(label,index){return {id:String(index),label:label};});
    }
    var options=entries.map(function(item){
        var selected=modules?item.id===current.module.id:!sections&&Number(item.id)===row.selected;
        var attributes='data-vector-pick="'+esc(item.id)+'" data-vector-pick-kind="'+kind+'"';
        if(row)attributes+=' data-vector-row="'+esc(row.id)+'"';
        if(!sections)attributes+=' aria-pressed="'+selected+'"';
        var suffix=selected?'<span class="vector-picked-mark" aria-hidden="true">✓</span>':'';
        if(sections)suffix='<small>'+item.count+' réglage'+(item.count===1?'':'s')+'</small>';
        return '<button '+attributes+'>'+(modules?moduleIcon(item.id):'')+'<span>'+esc(item.label)+'</span>'+suffix+'</button>';
    }).join('');
    var layer=document.createElement('div');
    layer.id='vector-picker-dialog';
    layer.className='vector-picker-overlay';
    var caption=sections?'':'<small>'+(modules?'VOTRE BIBLIOTHÈQUE':'CHOIX DIRECT')+'</small>';
    layer.innerHTML='<section class="vector-picker'+(sections?' vector-section-picker':'')+'" role="dialog" aria-modal="true" aria-labelledby="vector-picker-title">'+
        '<header><div>'+caption+'<h2 id="vector-picker-title">'+esc(title)+'</h2></div><button data-vector-close aria-label="Fermer">×</button></header>'+
        '<label class="vector-picker-search">'+moduleIcon('zoom')+'<input id="vector-picker-search" placeholder="Rechercher…" aria-label="Rechercher dans les choix"></label>'+
        '<div class="vector-picker-grid">'+options+'</div><p class="vector-picker-empty" hidden>Aucun résultat.</p></section>';
    document.body.appendChild(layer);document.getElementById('vector-picker-search').focus();
}
document.addEventListener('click',function(event){
    var target=event.target.closest('button');
    var summary=event.target.closest('.vector-all-section>summary');if(summary&&current&&current.module&&!settingsQuery&&!summary.parentElement.open)send(summary.parentElement.dataset.section,'');
    if(!target){var toggleRow=event.target.closest('.vector-setting-row[data-type=toggle]');if(toggleRow){var toggle=toggleRow.querySelector('button[role=switch]');if(toggle&&!toggle.disabled)toggle.click();}}
    if(event.target.id==='vector-picker-dialog'){vectorCloseDialog();return;}if(!target||target.disabled)return;
    if(target.hasAttribute('data-vector-close')){vectorCloseDialog();return;}
    if(target.hasAttribute('data-studio-clear')){
        var field=document.getElementById('search');
        field.value='';
        field.dispatchEvent(new Event('input',{bubbles:true}));
        field.focus({preventScroll:true});
        return;
    }
    if(target.hasAttribute('data-vector-clear')){vectorClearSearch();return;}
    if(target.hasAttribute('data-vector-sections')){vectorOpenDialog('section');return;}
    if(target.hasAttribute('data-mining-group')){vectorJumpSection(target.dataset.miningGroup);return;}
    if(target.hasAttribute('data-vector-switch')){vectorOpenDialog('module');return;}
    if(target.hasAttribute('data-vector-pick')){var kind=target.dataset.vectorPickKind,id=target.dataset.vectorPick;var rowId=target.dataset.vectorRow;vectorCloseDialog();if(kind==='section'){vectorJumpSection(id);return;}send(kind==='module'?'module:sibling:'+id:rowId,kind==='module'?'':id);return;}
    if(target.hasAttribute('data-vector-mode')){vectorChangeMode(target.dataset.vectorMode);document.querySelector('[data-vector-mode="'+target.dataset.vectorMode+'"]').focus({preventScroll:true});revealSection(current);return;}
    var rows=current&&current.kind==='settings'?vectorRows(current):[],row;
    if(target.hasAttribute('data-vector-choice-open')){row=rows.find(function(r){return r.id===target.dataset.vectorChoiceOpen});if(row&&!row.disabled)vectorOpenDialog('choice',row);return;}
    if(target.hasAttribute('data-vector-choice')){row=rows.find(function(r){return r.id===target.dataset.vectorChoice});if(row&&!row.disabled)send(row.id,target.dataset.option);return;}
    if(target.hasAttribute('data-vector-step')||target.hasAttribute('data-vector-reset')){
        var id=target.dataset.vectorStep||target.dataset.vectorReset;row=rows.find(function(r){return r.id===id});if(!row||row.disabled)return;
        var container=target.closest('.setting-row'),range=container.querySelector('input[type=range]');
        var value=target.hasAttribute('data-vector-reset')?Number(row.default):Number(range.value)+Number(target.dataset.direction)*Number(row.increment||1);
        value=Math.round(Math.max(row.min,Math.min(row.max,value))*1000000)/1000000;
        range.value=value;range.dispatchEvent(new Event('input',{bubbles:true}));return;
    }
});
document.addEventListener('input',function(event){
    if(event.target.id!=='vector-picker-search')return;var query=searchable(event.target.value),count=0;
    document.querySelectorAll('#vector-picker-dialog [data-vector-pick]').forEach(function(item){item.hidden=query&&searchable(item.textContent).indexOf(query)===-1;if(!item.hidden)count++;});document.querySelector('#vector-picker-dialog .vector-picker-empty').hidden=count>0;
});
document.addEventListener('keydown',function(event){
    var dialog=document.getElementById('vector-picker-dialog');if(!dialog)return;
    if(event.key==='Escape'){event.preventDefault();vectorCloseDialog();return;}
    if(event.key==='ArrowDown'||event.key==='ArrowUp'){
        var options=Array.from(dialog.querySelectorAll('[data-vector-pick]')).filter(function(n){return !n.hidden&&!n.disabled;});
        if(options.length){
            event.preventDefault();
            var index=options.indexOf(document.activeElement);
            var next=index<0?(event.key==='ArrowDown'?0:options.length-1):(index+(event.key==='ArrowDown'?1:-1)+options.length)%options.length;
            options[next].focus();
        }
        return;
    }
    if(event.key==='Enter'&&event.target.id==='vector-picker-search'){var choice=Array.from(dialog.querySelectorAll('[data-vector-pick]')).find(function(n){return !n.hidden});if(choice){event.preventDefault();choice.click();}return;}
    if(event.key==='Tab'){var controls=Array.from(dialog.querySelectorAll('button,input')).filter(function(n){return !n.hidden&&!n.disabled&&n.getClientRects().length});var first=controls[0],last=controls[controls.length-1];if(event.shiftKey&&document.activeElement===first){event.preventDefault();last.focus();}else if(!event.shiftKey&&document.activeElement===last){event.preventDefault();first.focus();}}
});
var vectorLegacyEscape=window.escapePage;
window.escapePage=function(){if(document.getElementById('vector-picker-dialog')){vectorCloseDialog();return true;}return vectorLegacyEscape();};
var vectorLegacyPatchSettings=patchSettings;
patchSettings=function(old,model){
    // The launcher derives its commands and guidance from several rows. Morph them together.
    if(model.miningSession&&document.querySelector('.mining-console'))return false;
    var patched=vectorLegacyPatchSettings(old,model);
    if(patched)vectorRows(model).forEach(function(r){if(r.type!=='choice')return;document.querySelectorAll('[data-vector-choice]').forEach(function(n){if(n.dataset.vectorChoice===r.id)n.setAttribute('aria-pressed',String(Number(n.dataset.option)===r.selected));});document.querySelectorAll('[data-vector-choice-open]').forEach(function(n){if(n.dataset.vectorChoiceOpen===r.id)n.querySelector('span').textContent=(r.choices||[])[r.selected]||r.value;});});
    return patched;
};
var vectorOriginalHudEditor=hudEditor;
function positionHudInspector(model){
    var inspector=document.querySelector('.hud-inspector');
    if(!inspector)return;
    var left=model.leftRoom==null?1:model.leftRoom,right=model.rightRoom||0;
    var room=Math.max(left,right)*innerWidth-18;
    var height=innerHeight-16;
    // Let a wide HUD sit above or below the tools when a side column cannot fit.
    if(room<232&&model.dockRoom!=null)height=Math.min(height,Math.max(150,model.dockRoom*innerHeight-18));
    inspector.style.width=Math.max(1,Math.min(innerWidth-16,316,Math.max(232,room)))+'px';
    inspector.style.maxHeight=Math.max(1,height)+'px';
    inspector.classList.toggle('at-right',right>left);
    inspector.classList.toggle('at-top',!!model.dockTop);
}
window.addEventListener('resize',function(){
    if(current&&current.kind==='hudeditor')positionHudInspector(current);
});
function openHudInspector(m,tray,panel){
    var selected=(m.choices||[]).find(function(c){return c.selected});
    var tabs=[['widgets','WIDGETS','Panneaux'],['adjust','ADJUST','Options'],['alignment','ALIGN','Aligner']];
    return '<aside class="hud-inspector scroll" data-web-control aria-label="Éditeur du HUD"><header>'+
        '<span class="vector-mark" aria-hidden="true"></span><strong>Éditeur HUD</strong>'+button({id:'back',label:'Terminé'},'primary')+'</header>'+
        '<div class="hud-selection">'+moduleIcon(selected?selected.icon:'coordinates')+'<strong>'+esc(m.selectedLabel)+'</strong>'+
        '<button data-action="undo" aria-label="Annuler" title="Annuler · Ctrl+Z" '+(m.canUndo?'':'disabled')+'>↶</button>'+
        '<button data-action="redo" aria-label="Rétablir" title="Rétablir · Ctrl+Y" '+(m.canRedo?'':'disabled')+'>↷</button></div>'+
        '<nav class="hud-inspector-tabs" aria-label="Outils du panneau">'+tabs.map(function(t){return '<button data-action="'+t[0]+'" aria-pressed="'+(tray===t[1])+'">'+t[2]+'</button>';}).join('')+'</nav>'+
        '<section class="hud-inspector-pane">'+panel+'</section><div class="hud-inspector-ranges">'+editorRange('scale','Taille',m.scale,40,250)+editorRange('opacity','Opacité',m.opacity,0,100)+'</div>'+
        '<footer>'+button({id:'modules',label:'Modules'})+button({id:'preferences',label:'Réglages'})+(m.wardrobe?button({id:'wardrobe',label:'Cosmétiques'}):'')+button({id:'hide',label:'Masquer · H'})+'</footer></aside>';
}
hudEditor=function(m){
    if(m.hidden)return '<button class="hud-reopen" data-web-control data-action="hide">Outils du HUD · H</button>';
    var tray=m.tray||'NONE',panel='';
    if(tray==='WIDGETS')panel='<div class="hud-picker hud-widget-choices">'+(m.choices||[]).map(function(c){
            return '<button class="hud-widget-option" data-action="'+esc(c.id)+'" aria-pressed="'+!!c.selected+'">'+moduleIcon(c.icon)+'<span>'+esc(c.label)+'</span><small>'+(c.visible?'Visible':'Masqué')+'</small></button>';
        }).join('')+'</div><div class="hud-tray-tools">'+
        button({id:'examples',label:m.examples?'Afficher les données en jeu':'Afficher tous les exemples'},'quiet')+button({id:'arrange',label:'Placement automatique'},'quiet')+button({id:'undo-placement',label:'Annuler le placement automatique',disabled:!m.canUndoPlacement},'quiet')+'</div>';
    if(tray==='ALIGN'){
        var axes=[['Horizontal','Gauche','Centre','Droite'],['Vertical','Haut','Centre','Bas']];
        panel=(m.position?'<p class="hud-position">Position <strong>'+esc(m.position)+'</strong></p>':'')+
            axes.map(function(axis,n){return '<fieldset class="hud-axis"><legend>'+axis[0]+'</legend>'+
                axis.slice(1).map(function(label,i){return button({id:'align:'+(3*n+i),label:label});}).join('')+'</fieldset>';}).join('')+
            '<div class="hud-tray-tools">'+button({id:'snap',label:'Aimantation'},m.snapping?'selected':'')+button({id:'guides',label:'Repères'},m.guides?'selected':'')+
            button({id:'dock',label:m.dockTop?'Outils en bas':'Outils en haut'},'quiet')+'</div>';
    }
    if(tray==='ADJUST')panel='<div class="hud-tray-tools">'+button({id:'visible',label:m.visible?'Visible en jeu':'Masqué en jeu'},m.visible?'selected':'')+button({id:'style',label:m.style},'quiet')+button({id:'reset',label:'Rétablir ce panneau'},'quiet')+'</div>'+
        (m.selected===0?'<div class="hud-tray-tools"><span>'+esc(m.rows)+' lignes de trouvailles</span>'+button({id:'rows-down',label:'−',disabled:m.rows<=3})+button({id:'rows-up',label:'+',disabled:m.rows>=16})+'</div>':'');
    if(panel)return openHudInspector(m,tray,panel);
    return '<div class="vector-hud-editor '+(m.dockTop?'vector-hud-top-dock':'')+'"><header class="vector-hud-top" data-web-control>'+vectorBrand(m)+'<nav>'+button({id:'modules',label:'Modules'},'quiet')+button({id:'preferences',label:'Réglages'},'quiet')+(m.wardrobe?button({id:'wardrobe',label:'Cosmétiques'},'quiet'):'')+'</nav><span>Éditeur HUD</span>'+button({id:'hide',label:'Masquer · H'},'quiet')+button({id:'back',label:'Terminé'},'primary')+'</header>'+
        '<nav class="vector-hud-bottom" data-web-control aria-label="Outils du HUD"><div class="vector-hud-selected"><small>PANNEAU SÉLECTIONNÉ</small><strong>'+esc(m.selectedLabel)+'</strong><div>'+button({id:'widgets',label:'Panneaux'},tray==='WIDGETS'?'selected':'')+button({id:'adjust',label:'Options'},tray==='ADJUST'?'selected':'')+button({id:'alignment',label:'Aligner'},tray==='ALIGN'?'selected':'')+button({id:'undo',label:'↶',disabled:!m.canUndo},'quiet')+button({id:'redo',label:'↷',disabled:!m.canRedo},'quiet')+'</div></div>'+
        editorRange('scale','Taille',m.scale,40,250)+editorRange('opacity','Opacité',m.opacity,0,100)+'</nav><div class="vector-hud-hint">Glisser pour déplacer · coins ou molette pour redimensionner · flèches 1 px · Maj + flèches 5 px</div></div>';
};

// Minecraft reuses a parent Screen when a child closes. The host gives its saved place back on the first render.
var studioBeforeSearch=null;
var directoryHomes={};
function studioPlace(scroller){
    return {top:scroller.scrollTop,bottom:scroller.scrollTop>0&&scroller.scrollHeight-scroller.clientHeight-scroller.scrollTop<1};
}
function restoreStudioScroll(scroller,place){
    scroller.scrollTop=place.bottom?scroller.scrollHeight:place.top;
}
window.captureBrowsePlace=function(){
    if(current&&current.kind==='modules'){
        rememberDirectory();
        return JSON.stringify({directory:directoryReturn,homes:directoryHomes});
    }
    var studio=document.querySelector('.studio-model-scroll');
    if(studio)return JSON.stringify({studio:studioPlace(studio),beforeSearch:studioBeforeSearch,page:current.page,query:current.query});
    var fields=document.querySelector('.vector-preferences .vector-settings-scroll,#vector-module-fields');
    if(!current||current.kind!=='settings'||!fields)return '';
    var browse=current.module?vectorSettingsView:preferencesBrowse;
    var rail=document.querySelector('.vector-section-list');
    return JSON.stringify({section:current.section,query:settingsQuery,places:browse.places,beforeSearch:browse.beforeSearch,
        mode:browse.mode,fields:vectorBookmark(fields),rail:rail?rail.scrollTop:0,action:document.activeElement.dataset.action});
};
window.restoreBrowsePlace=function(place){
    if(place.directory&&current&&current.kind==='modules'&&place.directory.id===current.directoryId){
        if(moduleFilter!==place.directory.filter||inspectedId!==place.directory.inspected){
            moduleFilter=place.directory.filter;inspectedId=place.directory.inspected;
            signature='';window.updatePage(current);
        }
        directoryHomes=place.homes||{};directoryReturn=place.directory;restoreDirectory(current);
        return;
    }
    if(place.studio){
        var studio=document.querySelector('.studio-model-scroll');
        if(studio&&current.page===place.page&&current.query===place.query){
            studioBeforeSearch=place.beforeSearch;
            restoreStudioScroll(studio,place.studio);
        }
        return;
    }
    var fields=document.querySelector('.vector-preferences .vector-settings-scroll,#vector-module-fields');
    if(!current||current.kind!=='settings'||!fields||current.section!==place.section)return;
    var browse=current.module?vectorSettingsView:preferencesBrowse;
    browse.places=place.places;
    browse.beforeSearch=place.beforeSearch;
    settingsQuery=place.query;
    if(current.module){
        browse.mode=place.mode;
        vectorRerenderSettings();
        fields=document.getElementById('vector-module-fields');
    }else{
        document.getElementById('settings-search').value=settingsQuery;
        filterSettings(settingsQuery);
    }
    vectorRestore(fields,place.fields);
    var rail=document.querySelector('.vector-section-list');
    if(rail)rail.scrollTop=place.rail;
    if(place.action){
        var control=Array.from(document.querySelectorAll('[data-action]')).find(function(node){
            return node.dataset.action===place.action&&!node.disabled&&node.getBoundingClientRect().height>0;
        });
        if(control)control.focus({preventScroll:true});
    }
};

var vectorOriginalUpdatePage=window.updatePage;
var shortcutPlaces={};
function activeSection(model){
    if(model.kind==='settings')return model.section;
    if(model.kind==='modules'){
        var selected=(model.navigation||[]).find(function(item){return item.selected;});
        return selected&&selected.id;
    }
}
function revealSection(model){
    var body=document.querySelector('.directory-results,.vector-settings-scroll');
    if(!body||!model.motion||typeof body.animate!=='function')return;
    if(body.vectorReveal)body.vectorReveal.cancel();
    var start={opacity:.68},end={opacity:1};
    if(model.motionStyle==='GLIDE'){start.transform='translateY(3px)';end.transform='translateY(0)';}
    if(model.motionStyle==='ZOOM'){start.transform='scale(.993)';end.transform='scale(1)';}
    body.vectorReveal=body.animate([start,end],{duration:model.switchMillis||150,easing:'cubic-bezier(.2,.65,.25,1)'});
}
window.updatePage=function(model){
    var same=current&&pageKey(current)===pageKey(model);
    var hudTools=same&&model.kind==='hudeditor'&&document.querySelector('.hud-inspector');
    var hudPlace=hudTools&&current.tray===model.tray?studioPlace(hudTools):null;
    var shortcuts=same&&model.presentation==='keybindings'&&document.querySelector('.shortcut-list');
    var shortcutScope=shortcuts&&(model.filter!==current.filter||model.query!==current.query);
    var shortcutAtEnd=shortcuts&&shortcuts.scrollTop>0&&shortcuts.scrollHeight-shortcuts.clientHeight-shortcuts.scrollTop<1;
    if(!same)shortcutPlaces={};
    if(shortcutScope&&!current.query)shortcutPlaces[current.filter]=vectorBookmark(shortcuts);
    var directory=same&&model.kind==='modules'&&directoryScroller(),directoryChanged=false,restoreHome=null;
    if(!same)directoryHomes={};
    if(directory){
        var previousScope=directoryScope(current,renderedModuleFilter),nextScope=directoryScope(model,moduleFilter);
        directoryChanged=previousScope!==nextScope||current.query!==model.query;
        if(directoryChanged){
            if(!(current.query||'').trim())directoryHomes[previousScope]=directoryPlace(directory);
            if(!(model.query||'').trim())restoreHome=directoryHomes[nextScope];
        }
    }
    var studio=same&&model.kind==='studio'&&!model.fullscreen&&document.querySelector('.studio-model-scroll');
    var nextStudioPlace=null;
    if(!same)studioBeforeSearch=null;
    if(studio){
        var category=function(m){return (m.navigation||[]).find(function(item){return item.selected;}).id;};
        if(category(current)!==category(model)){
            studioBeforeSearch=null;
            nextStudioPlace={top:0};
        }else if(current.query!==model.query){
            if(!current.query.trim())studioBeforeSearch=studioPlace(studio);
            nextStudioPlace=model.query.trim()?{top:0}:(studioBeforeSearch||{top:0});
            if(!model.query.trim())studioBeforeSearch=null;
        }else if(current.page!==model.page)nextStudioPlace={top:0};
    }
    var sectionChanged=same&&activeSection(current)!==activeSection(model);
    var preferences=sectionChanged&&document.querySelector('.vector-preferences');
    if(preferences){
        var fields=preferences.querySelector('.vector-settings-scroll');
        preferencesBrowse.places[current.section]=preferencesBrowse.beforeSearch||vectorBookmark(fields);
        preferencesBrowse.beforeSearch=null;
        preferencesBrowse.query='';
        settingsQuery='';
    }
    if(!same)preferencesBrowse={places:{},beforeSearch:null,query:''};
    if(current&&!same){
        vectorCloseDialog();
        vectorSettingsView.key='';
    }
    var result=vectorOriginalUpdatePage(model);
    if(model.kind==='hudeditor'&&!draggingControl){
        positionHudInspector(model);
        var tools=document.querySelector('.hud-inspector');
        if(tools&&hudTools)restoreStudioScroll(tools,hudPlace||{top:0});
    }
    if(shortcutScope){
        var list=document.querySelector('.shortcut-list');
        list.scrollTop=0;
        if(!model.query)vectorRestore(list,shortcutPlaces[model.filter]);
    }else if(shortcutAtEnd){
        shortcuts.scrollTop=shortcuts.scrollHeight;
    }
    if(directoryChanged)restoreDirectoryPlace(directoryScroller(),restoreHome);
    if(directoryIntent){
        var intent=directoryIntent,field=document.getElementById('search');
        if(model.directoryId!==intent.id||!field||field.value!==intent.query)directoryIntent=null;
        else if(model.query===intent.query){directoryIntent=null;jumpToDirectoryResult(intent.open);}
    }
    if(nextStudioPlace)restoreStudioScroll(document.querySelector('.studio-model-scroll'),nextStudioPlace);
    if(preferences){
        var pane=document.querySelector('.vector-preferences .vector-settings-scroll');
        if(pane)vectorRestore(pane,preferencesBrowse.places[model.section]);
        var rail=document.querySelector('.vector-section-list'),active=rail&&rail.querySelector('[aria-current=page]');
        if(active){
            var area=rail.getBoundingClientRect(),tab=active.getBoundingClientRect();
            if(tab.top<area.top)rail.scrollTop+=tab.top-area.top;
            else if(tab.bottom>area.bottom)rail.scrollTop+=tab.bottom-area.bottom;
        }
    }
    if(sectionChanged)revealSection(model);
    return result;
};
