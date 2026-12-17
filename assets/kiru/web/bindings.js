/* Vector shortcut workspace. Only Java changes a live Minecraft binding. */
function shortcutWorkspace(m){
    var all=m.entries||[], selected=all.find(function(e){return e.id===m.selected;})||all[0];
    var filters=(m.navigation||[]).map(function(f){
        var parts=f.label.split(' · ');
        return '<button data-action="'+esc(f.id)+'" aria-pressed="'+!!f.selected+'">'+esc(parts[0])+
            '<b>'+esc(parts[1]||'0')+'</b></button>';
    }).join('');
    var group='',rows='';
    all.forEach(function(e){
        var id=esc(e.id),name=esc(e.label),value=esc(shortcutName(e));
        if(e.group!==group){
            group=e.group;
            rows+='<h3>'+esc(group)+'</h3>';
        }
        rows+='<div id="binding-'+id+'" class="bind-line" data-setting-row="'+id+'" data-active="'+(e===selected)+'">'+
            '<button class="bind-select" data-action="select:'+id+'" aria-pressed="'+(e===selected)+'" title="'+name+'">'+
            moduleIcon(e.icon)+'<span>'+name+'</span></button>'+
            (e.clashes?'<i class="bind-dot" title="Également utilisé par '+esc(e.clashes)+'"></i>':'')+
            '<button class="bind-small-key'+(e.unbound?' free':'')+'" data-action="bind:'+id+'" aria-label="Modifier '+name+'" title="'+esc(e.binding)+'">'+
            (e.listening?'…':value)+'</button></div>';
    });
    var find='<label class="bind-find">'+moduleIcon('zoom')+'<input id="search" maxlength="80" autocomplete="off" '+
        'placeholder="Action ou touche…" aria-label="Rechercher une action ou une touche" value="'+esc(m.query||'')+'">'+
        (m.query?'<button data-directory-clear aria-label="Effacer la recherche">×</button>':'<kbd>Ctrl F</kbd>')+'</label>';
    var list='<aside class="bind-browser">'+find+'<nav class="bind-filters" aria-label="Filtrer">'+filters+'</nav>'+
        '<div class="scroll shortcut-list" aria-label="Raccourcis">'+(rows||'<p class="bind-empty">Aucune action trouvée</p>')+'</div>'+
        '<footer><button data-action="reset-all"'+(!m.changed?' disabled':'')+'>'+shortcutSymbol('reset')+'Tout rétablir</button>'+
        '<span>'+esc(m.changed||0)+' modifié'+(m.changed===1?'':'s')+'</span></footer></aside>';
    var detail=selected?bindingDetail(m,selected):
        '<section class="bind-blank">'+moduleIcon('zoom')+'<h2>Aucun résultat</h2><p>Modifiez la recherche ou le filtre.</p>'+
        (m.query?'<button data-directory-clear>Effacer la recherche</button>':'<button data-action="filter:ALL">Voir tous les raccourcis</button>')+'</section>';
    return '<div class="client-window binding-board">'+commandBar(m)+'<main class="bind-layout">'+list+detail+'</main>'+
        (m.capture||m.confirmReset?bindingDialog(m):'')+'</div>';
}

function shortcutName(e){
    if(e.unbound)return '—';
    if(e.id==='key.vector.shulker_preview'&&e.original)return 'Ctrl';
    var labels={'left.control':'Ctrl G','right.control':'Ctrl D','left.shift':'Maj G','right.shift':'Maj D',
        'left.alt':'Alt G','right.alt':'Alt D','grave.accent':'\u0060','space':'Espace','enter':'Entrée'};
    if(e.code&&e.code.indexOf('key.mouse.')===0)
        return 'Souris '+({'left':'1','right':'2','middle':'3'}[e.code.slice(10)]||e.code.slice(10));
    return labels[(e.code||'').replace('key.keyboard.','')]||e.binding;
}

function shortcutSymbol(icon){
    var paths={reset:'<path d="M4 10a8 8 0 1 1 2 8M4 4v6h6"/>',
        clear:'<path d="M9 5h12v14H9l-7-7zM12 9l6 6m0-6-6 6"/>',
        keyboard:'<rect x="2" y="5" width="20" height="14" rx="3"/><path d="M6 9h.4m3.3 0h.4m3.3 0h.4m3.3 0h.4M6 12h.4m3.3 0h.4m3.3 0h.4m3.3 0h.4M8 15h8"/>',
        warn:'<path d="M12 3 2 20h20L12 3zM12 9v4m0 3v.2"/>',
        check:'<path d="M4 12l5 5L20 6"/>'};
    return '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">'+paths[icon]+'</svg>';
}

function bindingDetail(m,e){
    var id=esc(e.id), proposal=m.proposal, name=esc(e.label);
    var clash=proposal?proposal.clashes:e.clashes;
    var right='<section class="bind-detail"><div class="scroll bind-body">';
    right+='<header class="bind-title"><span class="bind-glyph">'+moduleIcon(e.icon)+'</span><div><h2>'+name+'</h2><p>'+esc(e.hint)+'</p></div>'+
        '<button class="bind-keycap'+(e.unbound?' free':'')+'" data-action="bind:'+id+'" aria-label="Modifier '+name+'" title="'+esc(e.binding)+'">'+
        (e.unbound?'Sans touche':esc(shortcutName(e)))+'</button></header>';
    right+=bindingKeyboard(m,e);
    var info=clash?'Également utilisé par '+clash:proposal?'Cette touche est libre.':e.unbound?'Aucune touche attribuée.':
        (e.id==='key.vector.shulker_preview'&&e.original?'Ctrl gauche et droit ouvrent l’aperçu.':'Aucune autre action sur cette touche.');
    right+='<div class="bind-status'+(clash?' shared':'')+'" role="status">'+shortcutSymbol(clash?'warn':'check')+
        '<div><strong>'+esc(proposal?'Utiliser '+proposal.label+' ?':clash?'Touche partagée':e.unbound?'Sans touche':e.binding)+'</strong><p>'+
        esc(info)+'</p></div></div></div>';
    if(proposal){
        right+='<footer class="bind-tools"><span>'+esc(e.binding)+' → '+esc(proposal.label)+'</span>'+
            '<button data-action="cancel">Annuler</button><button class="bind-primary" data-action="apply">'+shortcutSymbol('check')+'Appliquer</button></footer>';
    }else{
        right+='<footer class="bind-tools"><button data-action="reset:'+id+'" '+(e.original?'disabled ':'')+'title="Par défaut · '+esc(e.defaultKey)+'">'+
            shortcutSymbol('reset')+'Rétablir</button>'+
            '<button data-action="clear:'+id+'" '+(e.unbound?'disabled ':'')+'>'+shortcutSymbol('clear')+'Effacer</button>'+
            '<button class="bind-primary" data-action="bind:'+id+'">'+shortcutSymbol('keyboard')+'Changer la touche</button></footer>';
    }
    return right+'</section>';
}

function bindingKeyboard(m,e){
    var rows=m.keyboard||[],proposal=m.proposal;
    function cap(k,n){
        if(!k)return '<i class="map-space" aria-hidden="true"></i>';
        var key=k.code.replace('key.keyboard.',''),state=k.shared?'shared':k.client?'client':k.owners?'taken':'free';
        if(k.code===e.code||(e.id==='key.vector.shulker_preview'&&e.original&&key==='right.control'))state='current';
        if(proposal&&k.code===proposal.code)state='preview';
        var w={'escape':1.32,'backspace':1.86,'tab':1.44,'backslash':1.4,'caps.lock':1.82,'enter':2.08,
            'left.shift':2.22,'right.shift':2.77,'left.control':1.48,'right.control':1.48,'space':6.2,
            'left.alt':1.3,'right.alt':1.3,'left.win':1.12,'right.win':1.12,'keypad.0':2.08}[key]||1;
        var hint=k.name+(k.owners?' · '+k.owners:' · Libre');
        var digit=/^[0-9]$/.test(key)&&key!==k.label?'<small>'+esc(key)+'</small>':'';
        return '<button class="map-key'+(n!=null?' mouse-zone zone-'+n:'')+'" data-state="'+state+'" data-cap="'+esc(k.code)+
            '" data-hint="'+esc(hint)+'" aria-label="'+esc(hint)+'" '+(k.disabled?'disabled ':'data-action="propose:'+esc(k.code)+'" ')+
            (n==null?'style="flex:'+w+' 0 0%"':'')+' tabindex="-1">'+digit+'<span>'+esc(n==null?k.label:['G','D','','4','5'][n])+'</span></button>';
    }
    var board='<div class="key-deck"><div class="key-map" role="group" aria-label="'+(m.showPad?'Pavé numérique et navigation':'Clavier')+'">';
    rows.slice(0,6).forEach(function(row,i){
        board+='<div class="map-row row-'+i+'">'+row.map(function(k){return cap(k);}).join('')+'</div>';
    });
    board+='</div><div class="mouse-dock" role="group" aria-label="Souris"><div class="mouse-shell">'+
        (rows[6]||[]).map(function(k,i){return cap(k,i);}).join('')+'<i></i></div></div></div>';
    return '<div class="bind-map"><div class="map-legend"><span class="is-current">Sélection</span>'+
        '<span class="is-client">'+esc(m.brand||'Vector')+'</span><span class="is-shared">Partagée</span>'+
        '<span class="is-other">Autre action</span><button class="map-toggle" data-action="keyboard" title="'+
        (m.showPad?'Retour au clavier principal':'Flèches, pavé numérique et F13 à F24')+'">'+
        (m.showPad?'Clavier':'Pavé num.')+'</button></div>'+board+
        '<div class="bind-hover" aria-live="polite"><span>'+esc(bindingHint(m))+'</span></div></div>';
}

function bindingHint(m){
    return m.status&&!m.confirmReset?m.status:'Choisissez une touche sur le clavier ou la souris.';
}

function bindingDialog(m){
    var reset=m.confirmReset;
    return '<div class="bind-cover"><section role="dialog" aria-modal="true" aria-labelledby="bind-dialog-title">'+
        '<div class="bind-listen">'+shortcutSymbol(reset?'reset':'keyboard')+'</div><h2 id="bind-dialog-title">'+
        esc(reset?'Rétablir les raccourcis ?':m.capture)+'</h2>'+
        (reset?'<p>Les raccourcis de '+esc(m.brand)+' retrouveront leurs touches par défaut. Les autres commandes restent inchangées.</p>'+
            '<div><button data-action="cancel">Annuler</button><button class="bind-primary" data-action="reset-all">Tout rétablir</button></div>':
            '<p>Appuyez sur une touche ou un bouton de souris.</p><div><kbd>Échap</kbd> Annuler <kbd>Suppr</kbd> Effacer</div>')+
        '</section></div>';
}

function showBindingHint(event){
    var key=event.target.closest('.binding-board [data-cap]');
    if(!key)return;
    var line=document.querySelector('.bind-hover span');
    if(!line)return;
    line.textContent=key.dataset.hint;
    line.title=key.dataset.hint;
}
function resetBindingHint(event){
    if(!event.target.closest('.binding-board [data-cap]'))return;
    if(event.relatedTarget&&event.relatedTarget.closest&&event.relatedTarget.closest('[data-cap]'))return;
    var line=document.querySelector('.bind-hover span');
    if(line){line.textContent=bindingHint(current);line.removeAttribute('title');}
}
document.addEventListener('mouseover',showBindingHint);
document.addEventListener('focusin',showBindingHint);
document.addEventListener('mouseout',resetBindingHint);
document.addEventListener('focusout',resetBindingHint);

function prepareBindingFocus(m){
    var first=document.querySelector('.map-key[data-state=preview]')||document.querySelector('.map-key[data-state=current]')||
        document.querySelector('.map-key:not(:disabled)');
    if(first)first.tabIndex=0;
    if(m.confirmReset){
        var cancel=document.querySelector('.bind-cover [data-action=cancel]');
        if(cancel)cancel.focus({preventScroll:true});
    }
}
document.addEventListener('keydown',function(event){
    if(!current||current.presentation!=='keybindings'||current.capture)return;
    if(current.confirmReset){
        if(event.key==='Tab'||event.keyCode===9){
            var choices=document.querySelectorAll('.bind-cover button');
            choices[document.activeElement===choices[0]?1:0].focus();
            event.preventDefault();
        }
        return;
    }
    if((event.ctrlKey||event.metaKey)&&event.keyCode===70){
        var field=document.getElementById('search');
        if(field){field.focus();field.select();event.preventDefault();}
        return;
    }
    var key=event.target.closest&&event.target.closest('.map-key');
    if(!key||event.keyCode<37||event.keyCode>40)return;
    var rows=Array.from(document.querySelectorAll('.map-row,.mouse-shell')),row=rows.indexOf(key.parentNode);
    var keys=Array.from(rows[row].querySelectorAll('button:not(:disabled)')),column=keys.indexOf(key);
    if(event.keyCode===37)column--;
    if(event.keyCode===39)column++;
    if(event.keyCode===38)row--;
    if(event.keyCode===40)row++;
    if(row<0||row>=rows.length)return;
    keys=Array.from(rows[row].querySelectorAll('button:not(:disabled)'));
    var next=keys[Math.max(0,Math.min(column,keys.length-1))];
    if(next){key.tabIndex=-1;next.tabIndex=0;next.focus();event.preventDefault();}
},true);
