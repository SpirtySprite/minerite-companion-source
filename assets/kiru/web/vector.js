/* Vector presentation layer. Actions, validation, module state and persistence remain in Java. */
var vectorLastDirectory=null;
function vectorBrand(m){
    var mark='<svg aria-hidden="true" viewBox="0 0 84 78" fill="currentColor"><path fill-rule="evenodd" d="M42 1 77 21v36L42 77 7 57V21zM42 6 11 24v30l31 18 31-18V24z"/><path d="M1 22l20 8 21 32 21-32 20-8-41 47zM22 23l12 5 8 15 8-15 12-5-20 34zM42 11l2 5 5 2-5 2-2 5-2-5-5-2 5-2z"/></svg>';
    return '<div class="crest">'+mark+'<span>'+esc(m.brand)+' <em>Client</em></span></div>';
}
function libraryWordmark(m){return vectorBrand(m)}
function iconAction(a,icon){
    return '<button class="icon-key" data-action="'+esc(a.id)+'" title="'+esc(a.label)+'" aria-label="'+esc(a.label)+'">'+moduleIcon(icon)+'</button>';
}
function frontMenu(m){
    var icons={modules:'tab',settings:'overlay',wardrobe:'cosmetics',wiki:'servermenus',more:'wheel'};
    var tools='',exit='',extra='';
    (m.footer||[]).forEach(function(a){
        if(a.id==='modules')extra=button(a,'highlight');
        if(icons[a.id])tools+=iconAction(a,icons[a.id]);
        else if(a.label==='Options')tools+=iconAction(a,'inventoryStyle');
        else exit+='<button class="icon-key" data-action="'+esc(a.id)+'" title="'+esc(a.label)+'" aria-label="'+esc(a.label)+'">×</button>';
    });
    return '<main class="landing"><header><span>'+esc(m.username)+'</span>'+exit+'</header>'+
        '<section>'+vectorBrand(m)+'<div class="launch">'+
        (m.actions||[]).map(function(a){return button(a)}).join('')+extra+'</div></section>'+
        '<nav>'+tools+'</nav></main>';
}

function commandBar(m){
    var home=m.kind==='modules',bindings=m.presentation==='keybindings';
    return '<header class="command">'+vectorBrand(m)+'<nav>'+
        button({id:home?'category:0':m.module?'module:catalog':'client:modules',label:'Mods'},home||m.module?'current':'')+
        (home||m.module||bindings?button({id:home?'settings':'client:settings',label:'Réglages'}):'<button class="current" aria-current="page">Réglages</button>')+
        (bindings?'<button class="current" aria-current="page">Raccourcis</button>':button({id:home?'shortcuts':'client:shortcuts',label:'Raccourcis'}))+'</nav>'+
        '<button class="leave" data-action="back" aria-label="Fermer">×</button></header>';
}
function railGuide(m){
    if(m.kind==='modules'){
        return '<div class="rail-guide" id="mod-guide"><strong>Modules</strong><p>Survolez un module pour voir sa description.</p></div>';
    }
    var sections=moduleGroups(m);
    return sections.length<2?'':'<div class="rail-guide"><strong>Rubriques</strong>'+sections.map(function(section){
        return '<button data-jump-group="'+esc(section.id)+'">'+esc(section.title)+'</button>';
    }).join('')+'</div>';
}
document.addEventListener('click',function(e){
    var link=e.target.closest('[data-jump-group]');
    if(link)vectorJumpSection(link.dataset.jumpGroup);
});
function describeTile(e){
    var tile=e.target.closest('.library-grid .module-card'),guide=document.getElementById('mod-guide');
    if(!guide||!tile)return;
    var name=tile.querySelector('.tile-name');
    if(guide.dataset.target===name.dataset.action)return;
    guide.dataset.target=name.dataset.action;
    guide.querySelector('strong').textContent=name.textContent;
    guide.querySelector('p').textContent=name.title;
}
document.addEventListener('mouseover',describeTile);
document.addEventListener('focusin',describeTile);
function profileRail(m){
    var profiles=m.hudProfiles||[];
    return '<aside class="profiles"><nav aria-label="Profils du HUD">'+profiles.map(function(p,i){
        return '<div class="profile-line" data-active="'+!!p.active+'"><button data-action="profile:select:'+i+'" title="'+esc(p.name)+'">'+esc(p.name)+'</button>'+
        '<button data-rename="'+i+'" aria-label="Renommer '+esc(p.name)+'"><svg viewBox="0 0 24 24"><path d="m3 17 13-13 5 5L8 22H3zM18 2l2-2 5 5-2 2z"/></svg></button></div>';
    }).join('')+'</nav>'+(m.prestigePlanner?'<button class="prestige-link" data-action="prestigePlan">Prochain prestige</button>':'')+railGuide(m)+'<button data-rename="new" '+(profiles.length>=32?'disabled':'')+' title="Dupliquer la disposition, les styles et la visibilité du HUD">Nouveau profil HUD</button>'+
        '<button class="edit-hud" data-action="'+(m.kind==='modules'?'hud':'client:hud')+'">Modifier le HUD</button></aside>';
}
document.addEventListener('click',function(e){
    var target=e.target.closest('[data-rename]');
    if(!target||target.disabled||document.querySelector('.profile-dialog'))return;
    var index=target.dataset.rename,create=index==='new',form=document.createElement('form');
    form.className='profile-dialog';
    form.innerHTML='<label>'+(create?'Nouveau profil HUD':'Renommer le profil')+'<input maxlength="32" required></label><p>Disposition, visibilité et style des panneaux du HUD</p><button type="button">Annuler</button><button type="submit">Enregistrer</button>';
    var shade=document.createElement('div');
    shade.className='profile-shade';
    shade.appendChild(form);
    document.getElementById('root').appendChild(shade);
    shade.onclick=function(e){if(e.target===shade)shade.remove();};
    form.onkeydown=function(e){if(e.key==='Escape'){e.preventDefault();e.stopPropagation();shade.remove();}};
    var field=form.querySelector('input');
    field.value=create?'Profil '+(current.hudProfiles.length+1):current.hudProfiles[index].name;
    field.focus();field.select();
    form.querySelector('button').onclick=function(){shade.remove()};
    form.onsubmit=function(event){
        event.preventDefault();
        if(!field.value.trim())return;
        send(create?'profile:new':'profile:rename:'+index,field.value);
        shade.remove();
    };
});
var directoryRightPress=null;
document.addEventListener('mousedown',function(event){
    directoryRightPress=event.button===2?event.target.closest('.library-grid .module-card'):null;
});
document.addEventListener('contextmenu',function(event){
    if(event.target.closest('.library-grid .module-card'))event.preventDefault();
});
document.addEventListener('mouseup',function(event){
    var tile=directoryRightPress;
    directoryRightPress=null;
    if(event.button!==2||!tile||tile!==event.target.closest('.library-grid .module-card'))return;
    var settings=tile.querySelector('.tile-name');
    if(settings&&!settings.disabled){
        settings.focus({preventScroll:true});
        settings.click();
    }
});
function moduleDirectory(model){
    vectorLastDirectory=model;renderedModuleFilter=moduleFilter;
    var list=filteredCards(model);
    var searching=!!(model.query||'').trim(),count=list.length+' '+(searching?'résultat':'module')+(list.length===1?'':'s');
    var empty=searching?'Aucun module trouvé.':moduleFilter==='favourites'?'Aucun favori dans cette catégorie.':'Aucun module dans cette vue.';
    var categories=(model.navigation||[]).map(function(a,i){
        return '<button data-action="'+esc(a.id)+'" aria-current="'+(a.selected?'page':'false')+'">'+esc(({Affichage:'HUD',Apparence:'Style',Interfaces:'Menus',Commandes:'Touches',Extensions:'Add-ons'})[a.label]||a.label)+'</button>';
    }).join('');
    return '<div class="client-window library-window">'+commandBar(model)+'<div class="catalog-body">'+profileRail(model)+'<main>'+
        '<div class="filter-row"><nav>'+categories+'</nav><div class="filters-local">'+
        '<button data-module-filter="'+(moduleFilter==='active'?'all':'active')+'" aria-pressed="'+(moduleFilter==='active')+'" title="Actifs" aria-label="Actifs">✓</button>'+
        '<button data-module-filter="'+(moduleFilter==='favourites'?'all':'favourites')+'" aria-pressed="'+(moduleFilter==='favourites')+'" title="Favoris" aria-label="Favoris">★</button></div>'+
        '<label>'+moduleIcon('zoom')+'<input id="search" maxlength="80" aria-label="Rechercher un module" placeholder="Recherche…" value="'+esc(model.query||'')+'">'+
        (searching?'<button data-directory-clear aria-label="Effacer la recherche">×</button>':'')+'</label></div>'+
        '<div class="directory-results" aria-label="'+count+'">'+(list.length?'<div class="library-grid'+(searching?' search-results':'')+'">'+list.map(function(c){return vectorDirectoryRow(c,searching,model.layout==='INSPECTOR')}).join('')+'</div>':'<div class="library-empty">'+empty+(searching?'<button data-directory-clear>Effacer la recherche</button>':'')+'</div>')+'</div></main></div></div>'+
        '<nav class="toolbelt">'+(model.footer||[]).filter(function(a){return ['quickActions','addons','wiki','settings','hud'].indexOf(a.id)>=0}).map(function(a){
            return iconAction(a,({quickActions:'wheel',addons:'crafting',wiki:'servermenus',settings:'overlay',hud:'coordinates'})[a.id]);
        }).join('')+'</nav>';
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
    return '<aside class="vector-sections"><nav class="vector-section-list" aria-label="Rubriques des réglages">'+groups+'</nav>'+
        '</aside>';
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
function glyphResults(model,query,page){
    var tokens=searchable(query).split(/\s+/);
    var rows=model.rows.filter(function(r){
        if(!r.glyphSearch)r.glyphSearch=searchable(r.label+' '+r.help);
        return tokens.every(function(token){return r.glyphSearch.indexOf(token)>=0});
    });
    var pages=Math.max(1,Math.ceil(rows.length/40));
    page=Math.max(0,Math.min(pages-1,page));
    var nav='<div class="glyph-pages"><button data-action="back">‹ Retour</button><strong>'+rows.length+' / '+model.rows.length+' glyphes</strong>'+
        '<button data-glyph-page="'+(page-1)+'" aria-label="Précédent" '+(page===0?'disabled':'')+'>‹</button>'+
        '<span>'+(page+1)+' / '+pages+'</span><button data-glyph-page="'+(page+1)+'" aria-label="Suivant" '+(page+1===pages?'disabled':'')+'>›</button></div>';
    return nav+'<div class="scroll vector-settings-scroll">'+(rows.length?settingRows({rows:rows.slice(page*40,page*40+40)}):
        '<p role="status">Aucun glyphe trouvé. Essayez NOEL ou A614.</p>')+'</div>';
}
document.addEventListener('click',function(e){
    var button=e.target.closest('[data-glyph-page]');
    if(button&&!button.disabled)document.getElementById('glyph-results').innerHTML=glyphResults(current,settingsQuery,Number(button.dataset.glyphPage));
});
function settingsWorkspace(model){
    var id=model.customizationModule;
    var heading='<div class="vector-settings-title"><h1>'+esc(model.title||'Réglages')+'</h1>'+(model.subtitle?'<p>'+esc(model.subtitle)+'</p>':'')+'</div>';
    if(model.glyphPicker)return '<div class="flight vector-preferences">'+commandBar(model)+
        '<div class="vector-body" style="display:flex"><main class="vector-main" style="width:100%">'+heading+
        '<div class="vector-preference-search">'+settingsSearch().replace('Trouver un réglage…','Rechercher un glyphe…').replace('Rechercher dans tous les réglages','Rechercher un glyphe')+'</div>'+
        '<div id="glyph-results">'+glyphResults(model,settingsQuery,0)+'</div></main></div></div>';
    if(id)heading='<div class="vector-customization-title"><span class="vector-customization-symbol" aria-hidden="true">'+moduleIcon(id)+'</span>'+heading+'</div>';
    var back=id&&model.footer&&model.footer[0]||{id:'back',label:'Retour'};
    return '<div class="flight vector-preferences">'+commandBar(model)+
        '<div class="vector-body">'+vectorSectionNavigation(model)+'<main class="vector-main">'+heading+'<div class="vector-preference-search">'+settingsSearch()+vectorSearchFeedback()+'</div>'+
        '<div class="scroll vector-settings-scroll">'+settingsBody(model)+'</div></main></div><footer class="notice"><span class="status" role="status">'+esc(model.status||'')+'</span></footer></div>';
}
var vectorSettingsView={key:'',beforeSearch:null},vectorDialogReturn=null;
var vectorOriginalModuleIcon=moduleIcon;
moduleIcon=function(id){var entry=window.vectorIdentities&&(window.vectorIdentities[id]||window.vectorIdentities.extensions);if(!entry)return vectorOriginalModuleIcon(id);return '<svg class="vector-identity-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.65" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" style="color:var(--module-accent,#'+entry.color+')">'+entry.path+'</svg>';};
function vectorRows(model){return (model.sections||[{rows:model.rows||[]}]).reduce(function(all,s){return all.concat(s.rows||[])},[]);}
document.addEventListener('keydown',function(event){
    if((event.key!=='Enter'&&event.keyCode!==13)||event.isComposing||event.repeat)return;
    var input=event.target;
    if(!input.matches||!input.matches('[data-staff-name]'))return;
    var button=input.parentElement.querySelector('[data-action]');
    if(!button||button.disabled)return;
    event.preventDefault();
    input.blur();
    button.click();
});
function settingRows(model){return '<div class="settings-list">'+(model.rows||[]).map(function(r,index,rows){
    var off=r.disabled?' disabled':'',control='',id=esc(r.id);
    if(r.role==='staffName'&&rows[index+1]&&rows[index+1].role==='staffAdd'){
        var add=rows[index+1];
        return '<div class="setting-row vector-setting-row staff-entry" data-setting-row="'+id+'" data-type="field">'+
            '<div class="copy"><h3>'+esc(r.label)+'</h3><p>'+esc(r.help)+'</p></div><div class="vector-setting-control">'+
            '<input class="vector-text-control" type="text" data-staff-name data-field="'+id+'" maxlength="256" autocomplete="off" spellcheck="false" placeholder="Pseudo du joueur" value="'+esc(r.value)+'" title="'+esc(r.help)+'" aria-label="'+esc(r.label)+'"'+off+'>'+
            '<button data-action="'+esc(add.id)+'" title="'+esc(add.help)+'"'+(add.disabled?' disabled':'')+'>'+esc(add.value)+'</button></div></div>';
    }
    if(r.role==='staffAdd'&&index>0&&rows[index-1].role==='staffName')return '';
    if(r.role==='staffRemove'||r.role==='staffDefault'){
        var custom=r.role==='staffRemove';
        return '<div class="setting-row vector-setting-row staff-member" title="'+esc(r.help)+'" data-setting-row="'+id+'" data-type="'+esc(r.type)+'">'+
            '<div class="copy"><h3>'+esc(r.label)+'</h3>'+(custom?'<p>'+esc(r.help)+'</p>':'')+'</div><div class="vector-setting-control">'+
            (custom?'<button data-action="'+id+'" aria-label="'+esc(r.value+' '+r.label)+'"'+off+'>'+esc(r.value)+'</button>':'<span class="value">'+esc(r.value)+'</span>')+'</div></div>';
    }
    if(r.type==='action'&&r.role&&r.role.indexOf('destination:')===0){
        return '<div class="setting-row destination-row" data-setting-row="'+id+'" data-type="action" data-target-label="'+esc(r.value)+'"><button class="settings-destination" data-action="'+id+'"'+off+'>'+
            '<span class="destination-symbol">'+moduleIcon(r.role.slice(12))+'</span><span class="destination-arrow" aria-hidden="true">›</span>'+
            '<strong>'+esc(r.label)+'</strong><span class="destination-help">'+esc(r.help)+'</span></button></div>';
    }
    if(r.type==='toggle')control='<button class="switch vector-setting-toggle '+(r.checked?'on':'')+'" role="switch" aria-checked="'+!!r.checked+'" aria-label="'+esc(r.label)+'" data-action="'+id+'"'+off+'><i aria-hidden="true"></i><span class="vector-toggle-word" aria-hidden="true"></span></button>';
    else if(r.type==='slider'){
        var fill=(r.value-r.min)/(r.max-r.min)*100;
        control='<div class="slider-box vector-number-control"><div class="slider-head"><button data-vector-step="'+id+'" data-direction="-1" aria-label="Diminuer '+esc(r.label)+'"'+off+'>−</button><label class="number-value"><input type="text" inputmode="decimal" maxlength="16" data-number="'+id+'" data-min="'+r.min+'" data-max="'+r.max+'" value="'+esc(Math.round(r.value*100)/100)+'" aria-label="Valeur exacte : '+esc(r.label)+'"'+off+'><span>'+esc(r.suffix)+'</span></label><button data-vector-step="'+id+'" data-direction="1" aria-label="Augmenter '+esc(r.label)+'"'+off+'>+</button></div>'+
            '<div class="slider-track"><input type="range" data-field="'+id+'" data-suffix="'+esc(r.suffix)+'" min="'+r.min+'" max="'+r.max+'" step="'+r.step+'" value="'+r.value+'" style="--fill:'+fill+'%" aria-label="'+esc(r.label)+'"'+off+'></div>'+
            '<div class="vector-range-limits"><span>'+r.min+esc(r.suffix)+'</span>'+(r.default!=null?'<button data-vector-reset="'+id+'" title="Défaut · '+r.default+esc(r.suffix)+'" aria-label="Valeur par défaut"'+off+'>↺</button>':'')+'<span>'+r.max+esc(r.suffix)+'</span></div></div>';
    }else if(r.type==='choice'){
        if((r.choices||[]).length<=4)control='<div class="vector-choice-chips" role="group" aria-label="'+esc(r.label)+'">'+r.choices.map(function(label,index){return '<button data-vector-choice="'+id+'" data-option="'+index+'" aria-pressed="'+(r.selected===index)+'"'+off+'>'+esc(label)+'</button>'}).join('')+'</div>';
        else control='<button class="vector-choice-open" data-vector-choice-open="'+id+'"'+off+'><span>'+esc((r.choices||[])[r.selected]||r.value)+'</span><span aria-hidden="true">⌄</span></button>';
    }else if(r.type==='field')control='<input class="vector-text-control" type="text" data-field="'+id+'" maxlength="256" value="'+esc(r.value)+'" aria-label="'+esc(r.label)+'"'+off+'>';
    else if(r.type==='action')control='<button class="vector-setting-action" data-action="'+id+'"'+off+'>'+esc(r.value||'Ouvrir')+' <span aria-hidden="true">↗</span></button>';
    else control='<span class="value vector-information">'+esc(r.value)+'</span>';
    return '<div title="'+esc(r.help||'')+'" class="setting-row vector-setting-row" data-setting-row="'+id+'" data-type="'+esc(r.type)+'"><div class="copy"><h3>'+esc(r.label)+'</h3>'+(r.help?'<p>'+esc(r.help)+'</p>':'')+'</div><div class="vector-setting-control">'+control+'</div></div>';
}).join('')+'</div>';}
function vectorProjection(model,query){
    return searchable(query)?'search':'all';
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
    var session=model.miningSession,rows={};
    model.sections.forEach(function(section){
        section.rows.forEach(function(row){
            if(row.role)rows[row.role]=row;
        });
    });
    function fact(row,icon){
        return '<div class="mining-fact" data-setting-row="'+esc(row.id)+'">'+moduleIcon(icon)+'<div><dt>'+esc(row.label)+'</dt><dd class="value">'+esc(row.value)+'</dd></div></div>';
    }
    function command(row,label,disabled){
        return '<button data-action="'+esc(row.id)+'"'+(row.disabled||disabled?' disabled':'')+'>'+label+'</button>';
    }
    var status=session.active?session.activity:session.issue||'Prêt à démarrer';
    var title='Minage automatique';
    var hint=session.active?'Le minage continue pendant l’utilisation des menus et du chat.':'Visez un bloc avec la pioche en main. Vous vous centrez sur sa rangée puis minez jusqu’au bord. Deux blocs séparent les galeries.';
    return '<section class="vector-essentials mining-console"><div class="mining-launch">'+
        '<div class="mining-heading">'+moduleIcon('session')+'<h2>'+title+'</h2></div>'+
        '<p class="mining-status" data-state="'+(session.issue?'blocked':session.active?'active':'ready')+'" role="status">'+esc(status)+'</p>'+
        (session.issue?'':'<p class="mining-instruction">'+hint+'</p>')+
        '<div class="mining-controls">'+command(rows.start,'Démarrer',session.active||!!session.issue)+command(rows.stop,'Arrêter',!session.active)+'</div></div>'+
        '<dl class="mining-facts">'+fact(rows.tool,'auto')+fact(rows.area,'coordinates')+'</dl>'+
        settingRows({rows:[rows.shortcut]})+'</section>';
}
function moduleGroups(m){
    return m.sections&&m.sections.length?m.sections:[{id:'group:0',title:'Général',rows:m.rows||[]}];
}
function vectorModuleFields(model,searching){
    var body=moduleGroups(model).map(function(s){
        return '<details open class="settings-section" data-section="'+esc(s.id)+'"><summary><span>'+esc(s.title)+'</span></summary>'+
            settingRows({rows:s.rows.filter(function(row){
                return searching||!model.miningSession||['start','stop','tool','area','adaptive','shortcut'].indexOf(row.role)<0;
            })})+'</details>';
    }).join('');
    return (model.miningSession&&!searching?miningConsole(model):'')+
        '<div class="settings-with-preview"><div class="settings-sections">'+body+
        '<div class="settings-empty" role="status" hidden>Aucun réglage trouvé.</div></div>'+
        (model.preview?'<aside id="settings-live-preview" class="settings-preview">'+previewMarkup(model.preview)+'</aside>':'')+'</div>';
}
function moduleEditor(model){
    var m=model.module,view=m.view||'options',key=m.id+'|'+view;
    if(vectorSettingsView.key!==key)vectorSettingsView={key:key,beforeSearch:null};
    var tabs=[['options','Options',m.options!==false],['appearance','Apparence',m.canCustomize],['hud','HUD',m.hasHud]];
    return '<div class="client-window vector-module-simple">'+commandBar(model)+'<div class="catalog-body">'+profileRail(model)+
        '<main class="module-sheet"><header class="module-profile"><button data-action="module:catalog" aria-label="Retour aux modules">←</button>'+
        moduleIcon(m.id)+'<strong>'+esc(m.label)+'</strong>'+settingsSearch()+'<button data-action="module:favourite" aria-label="Favori" aria-pressed="'+!!m.favourite+'">'+(m.favourite?'★':'☆')+'</button>'+
        '<button class="power" data-action="module:toggle" role="switch" title="Activer ou désactiver" aria-checked="'+!!m.enabled+'"'+(m.allowed===false?' disabled':'')+'>'+(m.enabled?'Activé':'Désactivé')+'</button></header>'+
        (m.description?'<p class="mod-description">'+esc(m.description)+'</p>':'')+
        '<nav class="views">'+tabs.filter(function(t){return t[2]}).map(function(t){
            return '<button data-action="module:'+t[0]+'" aria-current="'+(t[0]===view?'page':'false')+'">'+t[1]+'</button>';
        }).join('')+((m.siblings||[]).length?'<button data-vector-switch>Changer de module ⌄</button>':'')+'</nav>'+
        vectorSearchFeedback()+'<div class="scroll vector-settings-scroll" id="vector-module-fields" data-vector-source="'+vectorProjection(model,settingsQuery)+'">'+vectorModuleFields(model,!!searchable(settingsQuery))+'</div>'+
        '<span class="status" role="status">'+esc(model.status||'')+'</span></main></div></div>';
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
    var results=document.getElementById('glyph-results');
    if(results){results.innerHTML=glyphResults(current,query,0);return;}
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
function vectorJumpSection(id){
    if(settingsQuery)vectorClearSearch();
    var group=Array.from(document.querySelectorAll('#vector-module-fields details')).find(function(n){return n.dataset.section===id});
    if(group){group.open=true;group.scrollIntoView({block:'start'});}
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
    if(target.hasAttribute('data-vector-switch')){vectorOpenDialog('module');return;}
    if(target.hasAttribute('data-vector-pick')){var kind=target.dataset.vectorPickKind,id=target.dataset.vectorPick;var rowId=target.dataset.vectorRow;vectorCloseDialog();if(kind==='section'){vectorJumpSection(id);return;}send(kind==='module'?'module:sibling:'+id:rowId,kind==='module'?'':id);return;}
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
window.escapePage=function(){var form=document.querySelector('.profile-dialog');if(form){shade.remove();return true;}if(document.getElementById('vector-picker-dialog')){vectorCloseDialog();return true;}return vectorLegacyEscape();};
var vectorLegacyPatchSettings=patchSettings;
patchSettings=function(old,model){
    // The launcher derives its commands and guidance from several rows. Morph them together.
    if(model.miningSession&&document.querySelector('.mining-console'))return false;
    var patched=vectorLegacyPatchSettings(old,model);
    if(patched)vectorRows(model).forEach(function(r){if(r.type!=='choice')return;document.querySelectorAll('[data-vector-choice]').forEach(function(n){if(n.dataset.vectorChoice===r.id)n.setAttribute('aria-pressed',String(Number(n.dataset.option)===r.selected));});document.querySelectorAll('[data-vector-choice-open]').forEach(function(n){if(n.dataset.vectorChoiceOpen===r.id)n.querySelector('span').textContent=(r.choices||[])[r.selected]||r.value;});});
    return patched;
};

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
        ''+vectorBrand(m)+'<strong>HUD</strong>'+button({id:'back',label:'Terminé'},'primary')+'</header>'+
        '<div class="hud-selection">'+moduleIcon(selected?selected.icon:'coordinates')+'<strong>'+esc(m.selectedLabel)+'</strong>'+
        '<button data-action="undo" aria-label="Annuler" title="Annuler · Ctrl+Z" '+(m.canUndo?'':'disabled')+'>↶</button>'+
        '<button data-action="redo" aria-label="Rétablir" title="Rétablir · Ctrl+Y" '+(m.canRedo?'':'disabled')+'>↷</button></div>'+
        '<nav class="hud-inspector-tabs" aria-label="Outils du panneau">'+tabs.map(function(t){return '<button data-action="'+t[0]+'" aria-pressed="'+(tray===t[1])+'">'+t[2]+'</button>';}).join('')+'</nav>'+
        '<section class="hud-inspector-pane">'+panel+'</section><div class="hud-inspector-ranges">'+editorRange('scale','Taille',m.scale,40,250)+editorRange('opacity','Opacité',m.opacity,0,100)+'</div>'+
        '<footer>'+button({id:'modules',label:'Modules'})+button({id:'preferences',label:'Réglages'})+(m.wardrobe?button({id:'wardrobe',label:'Cosmétiques'}):'')+button({id:'hide',label:'Masquer · H'})+'</footer></aside>';
}
function hudEditor(m){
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
    if(m.playMenu)return '<div class="play-hub" data-web-control>'+vectorBrand(m)+
        '<button class="open-catalog" data-action="modules">'+moduleIcon('tab')+'Modules</button>'+
        '<nav>'+button({id:'preferences',label:'Réglages'})+(m.wardrobe?button({id:'wardrobe',label:'Cosmétiques'}):'')+
        button({id:'widgets',label:'HUD'})+'</nav></div>'+
        '<div class="play-close" data-web-control>'+button({id:'hide',label:'Masquer · H'})+button({id:'back',label:'Reprendre'})+'</div>';
    return '<div class="hud-canvas '+(m.dockTop?'dock-above':'')+'">'+
        '<header data-web-control>'+vectorBrand(m)+button({id:'modules',label:'Modules'})+button({id:'preferences',label:'Réglages'})+
        (m.wardrobe?button({id:'wardrobe',label:'Cosmétiques'}):'')+button({id:'hide',label:'Masquer · H'})+button({id:'back',label:'Terminé'},'primary')+'</header>'+
        '<div class="hud-console vector-hud-bottom" data-web-control><div class="hud-console-title"><strong>'+esc(m.selectedLabel)+'</strong>'+
        '<button data-action="undo" aria-label="Annuler" '+(m.canUndo?'':'disabled')+'>↶</button>'+
        '<button data-action="redo" aria-label="Rétablir" '+(m.canRedo?'':'disabled')+'>↷</button></div>'+
        '<nav>'+button({id:'widgets',label:'Panneaux'})+button({id:'adjust',label:'Options'})+button({id:'alignment',label:'Aligner'})+'</nav>'+
        editorRange('scale','Taille',m.scale,40,250)+editorRange('opacity','Opacité',m.opacity,0,100)+'</div></div>';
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
    var shortcutPlace=shortcuts&&!shortcutScope?vectorBookmark(shortcuts):null;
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
    var studio=same&&model.locker&&document.querySelector('.studio-model-scroll');
    var nextStudioPlace=null;
    if(!same)studioBeforeSearch=null;
    if(studio){
        var category=function(m){return (m.navigation||[]).find(function(item){return item.selected;}).id;};
        if(category(current)!==category(model)||current.scope!==model.scope){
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
    document.body.classList.toggle('binding-view',model.presentation==='keybindings');
    if(model.presentation==='keybindings')prepareBindingFocus(model);
    if(model.kind==='hudeditor'&&!draggingControl){
        positionHudInspector(model);
        var tools=document.querySelector('.hud-inspector');
        if(tools&&hudTools)restoreStudioScroll(tools,hudPlace||{top:0});
    }
    if(shortcutScope){
        var list=document.querySelector('.shortcut-list');
        list.scrollTop=0;
        if(!model.query)vectorRestore(list,shortcutPlaces[model.filter]);
    }else if(shortcutPlace){
        vectorRestore(document.querySelector('.shortcut-list'),shortcutPlace);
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

// Keep help visible in the embedded renderer, which has no browser tooltip layer.
function showControlHint(e){
    var target=e.target.closest('.vector-setting-row[title],.icon-key[title],.filters-local [title],.tile-options [aria-label],[data-vector-reset]');
    var hint=document.getElementById('control-hint');
    if(!target||!(target.title||target.getAttribute('aria-label'))){if(hint)hint.remove();return;}
    if(!hint){hint=document.createElement('div');hint.id='control-hint';document.getElementById('root').appendChild(hint);}
    hint.textContent=target.title||target.getAttribute('aria-label');
    var r=target.getBoundingClientRect();
    hint.style.left=Math.max(8,Math.min(innerWidth-hint.offsetWidth-8,r.left+(r.width-hint.offsetWidth)/2))+'px';
    hint.style.top=(r.top>hint.offsetHeight+12?r.top-hint.offsetHeight-7:r.bottom+7)+'px';
}
document.addEventListener('mouseover',showControlHint);
document.addEventListener('focusin',showControlHint);
['scroll','mousedown','keydown','mouseleave'].forEach(function(type){
    document.addEventListener(type,function(){var hint=document.getElementById('control-hint');if(hint)hint.remove();},true);
});

function prestigePage(m){
    function control(id,text,disabled){return button({id:id,label:text,disabled:!!disabled});}
    function picker(id,name,value,automatic,n,max){
        return '<section><small>'+name+' · '+(automatic?'Auto':'Manuel')+'</small><div>'+
            control(id+'-','−',n===0)+'<strong>'+esc(value)+'</strong>'+control(id+'+','+',n===max)+'</div></section>';
    }
    function step(r){
        return '<article><strong>'+esc(r.name)+'</strong><b>'+esc(r.cost)+'</b>'+
            (r.items?'<p>'+esc(r.items)+'</p>':'')+(r.tasks?'<p>'+esc(r.tasks)+'</p>':'')+
            (r.progress?'<p class="live">'+esc(r.progress)+'</p>':'')+'</article>';
    }
    function row(r){
        var numbers=m.tab===3?[r.bag,r.stored,r.extra]:[r.required,r.used,r.missing];
        return '<div class="plan-row '+(r.done?'complete':'')+'"><span>'+esc(r.name)+'</span>'+
            numbers.map(function(n){return '<b>'+esc(n)+'</b>';}).join('')+'</div>';
    }
    var tabs=['Ressources','Fabrication','Étapes','Sources'];
    var help=['Les lingots déjà disponibles réduisent les besoins bruts. Les objectifs de minage sont séparés.',
        'Les quantités à fabriquer incluent les composants des lingots manquants.',
        'Coûts cumulés en supposant les objets consommés à chaque évolution. Les objectifs de minage sont par palier.',
        'Stocks inclus dans le calcul. Rouvrez les coffres après un transfert pour actualiser les quantités.'];
    var columns=m.tab===3?['Objet','Sac','Stockages','Ajouts']:['Objet','Besoin','Utilisé',m.tab===1?'À fabriquer':'À obtenir'];
    return '<div class="client-window plan-window"><header class="command">'+vectorBrand(m)+'<nav>'+
        tabs.map(function(t,i){return button({id:'tab'+i,label:t},i===m.tab?'current':'');}).join('')+
        '</nav><button class="leave" data-action="back" aria-label="Retour">×</button></header>'+
        '<div class="plan-body"><aside>'+picker('rank','Prestige',m.rank<0?'Inconnu':m.rank,m.rankAuto,m.rank,10)+
        picker('tier','Pioche',m.tier<0?'Inconnue':m.subtitle,m.tierAuto,m.tier,19)+control('auto','Détection auto')+
        '<section><small>Compter</small>'+control('stock',m.inventoryOnly?'Sac uniquement':'Sac et stockages')+'</section>'+
        control('storage','Gérer les stockages')+control('extra','Ajout manuel')+'</aside>'+
        '<div class="plan-detail"><div class="plan-head"><strong>'+esc(m.title)+'</strong>'+
        (m.target?'<span>Pioche '+esc(m.target)+'</span>':'')+'</div>'+
        (m.hint?'<p>'+esc(m.hint)+'</p>':'<div class="plan-budget">'+esc(m.coins)+' $ au total'+(m.moneyLeft?' · Manque '+esc(m.moneyLeft)+' $':'')+' · '+m.xp+' niveaux d’XP'+
        (m.level>=0?' (reste '+Math.max(0,m.xp-m.level)+')':'')+'</div><p>'+help[m.tab]+'</p>'+
        (m.tab===2?'':'<div class="plan-row plan-columns">'+columns.map(function(t){return '<span>'+t+'</span>';}).join('')+'</div>')+
        '<div class="plan-scroll" tabindex="0">'+(m.rows.length?m.rows.map(m.tab===2?step:row).join(''):'<p>Aucun besoin supplémentaire.</p>')+'</div>')+
        '<div class="plan-note">'+esc(m.note)+'</div></div></div></div>';
}
