
var current=null,signature='',events=[],localQuery='',favorites=false,moduleFilter='all',settingsQuery='',inspectedId='';
var directoryReturn=null;
function directoryScroller(){return document.querySelector('.directory-results,.module-scroll')}
function directoryScope(model,filter){
    var category=(model.navigation||[]).find(function(item){return item.selected});
    return (category?category.id:'')+'|'+filter;
}
function directoryPlace(scroller){
    var edge=scroller.getBoundingClientRect().top;
    var row=Array.from(scroller.querySelectorAll('.module-card')).find(function(card){return card.getBoundingClientRect().bottom>edge+1});
    var action=row&&row.querySelector('[data-action^="open:"]');
    return {top:scroller.scrollTop,end:scroller.scrollTop>0&&scroller.scrollTop+scroller.clientHeight>=scroller.scrollHeight-1,
        anchor:action?action.dataset.action:'',offset:row?row.getBoundingClientRect().top-edge:0};
}
function restoreDirectoryPlace(scroller,place){
    if(!scroller)return;
    if(!place||place.end){scroller.scrollTop=place?scroller.scrollHeight:0;return;}
    var action=place.anchor&&Array.from(scroller.querySelectorAll('[data-action^="open:"]')).find(function(a){return a.dataset.action===place.anchor});
    var row=action&&action.closest('.module-card');
    scroller.scrollTop=row?scroller.scrollTop+row.getBoundingClientRect().top-scroller.getBoundingClientRect().top-place.offset:place.top;
}
function rememberDirectory(){
    if(!current||current.kind!=='modules'||!current.directoryId)return;
    var scroller=directoryScroller(),focused=document.activeElement;
    var action=focused&&focused.dataset?focused.dataset.action:'';
    var controls=Array.from(document.querySelectorAll('[data-action]')).filter(function(a){return a.dataset.action===action});
    directoryReturn={id:current.directoryId,filter:moduleFilter,place:scroller?directoryPlace(scroller):null,
        action:action,control:controls.indexOf(focused),inspected:inspectedId};
}
function restoreDirectory(model){
    if(model.kind!=='modules'||!directoryReturn||model.directoryId!==directoryReturn.id)return;
    var scroller=directoryScroller();
    if(directoryReturn.action){
        var matches=Array.from(document.querySelectorAll('[data-action]')).filter(function(n){return n.dataset.action===directoryReturn.action});
        var target=matches[directoryReturn.control]||matches[0];
        if(target&&!target.disabled)target.focus({preventScroll:true});
    }
    restoreDirectoryPlace(scroller,directoryReturn.place);
}
function esc(v){return String(v==null?'':v).replace(/[&<>"']/g,function(c){return {'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]})}
function send(id,value){value=String(value==null?'':value);if(id==='search'||id.indexOf('row:')===0){for(var i=events.length-1;i>=0;i--)if(events[i].id===id){events[i].value=value;return}}if(events.length<128)events.push({id:id,value:value})}
window.takeEvents=function(){if(!events.length)return '[]';var value=JSON.stringify(events);events=[];return value};window.resetPage=function(){rememberDirectory();if(window.resetClicker)window.resetClicker();signature='';current=null;events=[];localQuery='';favorites=false;moduleFilter='all';settingsQuery='';inspectedId='';if(document.activeElement)document.activeElement.blur();draggingControl=null;pendingModel=null;colourDragging=false};
function brandMarkup(model){
    return '<div class="brand"><img alt="" src="data:image/png;base64,{{LOGO}}"><strong>'+esc(model.brand||'')+'</strong></div>';
}
function button(item,extra){
    var names={previous:'Page précédente',next:'Page suivante',smaller:'Réduire le zoom',larger:'Agrandir le zoom',hide:'Masquer les outils'};
    var name=names[item.id];
    return '<button type="button" '+(item.disabled?'disabled ':'')+'data-action="'+esc(item.id)+'" class="'+(extra||'')+'"'+(name?' aria-label="'+esc(name)+'" title="'+esc(name)+'"':'')+'>'+esc(item.label)+'</button>';
}
function pageHeader(model){
    var names={servers:'Serveurs',collection:'Collection',library:'Bibliothèque',calculator:'Fabrication',gallery:'Apparence',setup:'Premiers pas',colour:'Couleur',settings:'Réglages'};
    return '<header class="top">'+brandMarkup(model)+'<span class="breadcrumb">'+esc(names[model.kind]||model.title)+'</span></header>';
}
function footer(model){return '<footer class="footer">'+(model.footer||[]).map(function(item){return button(item)}).join('')+'<span class="status" role="status">'+esc(model.status||'')+'</span></footer>'}
function navIcon(item){var icons={'Thème et couleurs':'rarity','Disposition':'servermenus','Confort visuel':'overlay','Animations':'wheel','Aide et raccourcis':'tab','Modules':'extensions','Réinitialiser':'angles','Tous':'tab','Minage':'studio','Affichage':'fps','Apparence':'cosmetics','Interfaces':'servermenus','Commandes':'wheel','Extensions':'extensions','Thèmes':'rarity','Dispositions':'servermenus','Cartes':'overlay','HUD':'crosshair','Pioches':'studio','Prestiges':'rarity','Minerais':'textures','Recettes':'crafting','Favoris':'objectives'};return '<span class="nav-symbol">'+moduleIcon(icons[item.label]||(/contour|raret|couleur/i.test(item.label)?'rarity':/bloc|minerai|texture|remplissage/i.test(item.label)?'textures':/animation|mouvement/i.test(item.label)?'wheel':/pioche|prise|main/i.test(item.label)?'studio':/viseur|normal|entit/i.test(item.label)?'crosshair':/préréglage|objectif/i.test(item.label)?'objectives':'overlay'))+'</span>'}
function rail(model){
    if(!model.navigation||!model.navigation.length)return '';
    var label=model.kind==='modules'?'Catégories':'Sections';
    return '<nav class="rail" aria-label="'+label+'"><div class="caption">'+label+'</div>'+model.navigation.map(function(item){
        return '<button type="button" class="'+(item.selected?'selected':'')+'" data-action="'+esc(item.id)+'" aria-current="'+(item.selected?'page':'false')+'" aria-label="'+esc(item.label)+'" title="'+esc(item.label)+'">'+navIcon(item)+'<span>'+esc(item.label)+'</span></button>';
    }).join('')+'</nav>';
}
function filteredCards(model){return (model.cards||[]).filter(function(c){return (model.kind!=='modules'||moduleFilter==='all'||moduleFilter==='active'&&c.checked||moduleFilter==='favourites'&&c.favourite)&&(!favorites||c.checked)&&(model.kind!=='servers'||(c.label+' '+c.help).toLowerCase().indexOf(localQuery.toLowerCase())!==-1)})}
function cards(model){var items=filteredCards(model);if(!items.length)return '<div class="empty">Aucun résultat<br><small>Essayez une autre recherche.</small></div>';if(model.kind==='servers')return '<div class="servers">'+items.map(function(c){return '<article class="server '+(c.selected?'selected':'')+'" data-select="'+esc(c.id)+'">'+(c.image?'<img alt="" src="'+esc(c.image)+'">':'<div class="fallback">'+esc(c.label.slice(0,1))+'</div>')+'<div class="copy"><h3>'+esc(c.label)+'</h3><div class="address">'+esc(c.help)+'</div><p>'+esc(c.motd)+'</p></div><div class="latency '+(c.online?'online':'')+'">'+esc(c.status)+'<br>'+esc(c.players)+'</div><button class="star '+(c.checked?'on':'')+'" data-action="favorite:'+esc(c.id)+'" title="Favori">☆</button>'+button({id:'join:'+c.id,label:'Rejoindre'},'primary')+'</article>'}).join('')+'</div>';
var allCategories=(model.navigation||[]).some(function(n){return n.selected&&n.label==='Tous'});if(allCategories&&!model.query&&model.layout!=='INSPECTOR'&&model.layout!=='FOCUS'){var groups=[];items.forEach(function(c){var title=c.category||'Autres',group=groups.find(function(g){return g.title===title});if(!group){group={title:title,items:[]};groups.push(group)}group.items.push(c)});return '<div class="module-groups">'+groups.map(function(g){return '<section class="module-group"><header class="module-group-heading"><h2>'+esc(g.title)+'</h2><span>'+g.items.length+' outils</span></header><div class="cards">'+g.items.map(function(c){return moduleCard(c,model,true)}).join('')+'</div></section>'}).join('')+'</div>'}return '<div class="cards">'+items.map(function(c){return moduleCard(c,model,false)}).join('')+'</div>'}
function moduleCard(c,model,grouped){
    var inspect=model.layout==='INSPECTOR'&&innerWidth>=1000, disabled=c.disabled?' disabled':'';
    var open='open:'+c.id, colour=c.customAccent?'#'+c.customAccent:'var(--accent)';
    return '<article class="card module-card '+(c.checked?'is-on ':'is-off ')+(c.disabled?'blocked ':'')+esc(c.style||'')+'" style="--icon:'+esc(colour)+'">'+
        '<div class="card-top">'+(c.showIcon!==false?'<span class="item-icon module-symbol" aria-hidden="true" data-icon="'+esc(c.icon)+'">'+(model.nativeIcons?'':moduleIcon(c.id))+'</span>':'')+
        '<div class="card-name"><h3><button class="module-open" data-action="'+esc(open)+'"'+disabled+'>'+esc(c.label)+'</button></h3>'+
        (!grouped?'<small>'+esc(c.category||'')+'</small>':'')+'</div></div>'+
        '<button class="switch '+(c.checked?'on':'')+'" aria-label="'+esc(c.label)+'" role="switch" aria-checked="'+!!c.checked+'" data-action="toggle:'+esc(c.id)+'"'+disabled+'></button>'+
        '<p>'+esc(c.disabled?c.reason:c.showDescription===false?'':c.help)+'</p><div class="card-bottom"><span class="module-state '+(c.checked?'enabled':'')+'"><i></i>'+
        esc(c.disabled?'Indisponible':c.checked?'Activé':'Désactivé')+'</span><div class="card-tools">'+
        (inspect?button({id:'inspect:'+c.id,label:'Détails',disabled:c.disabled},'link'):'')+button({id:'customize:'+c.id,label:'Style',disabled:c.disabled},'link module-style')+'</div></div></article>';
}
function moduleInspector(model){var list=filteredCards(model),c=list.find(function(c){return c.id===inspectedId})||list.find(function(c){return c.selected})||list[0];if(!c)return '';return '<aside class="module-inspector"><div class="inspector-symbol" style="color:'+moduleColour(c.id)+'">'+moduleIcon(c.id)+'</div><small>DÉTAILS DU MODULE</small><h2>'+esc(c.label)+'</h2><p>'+esc(c.disabled?c.reason:c.help)+'</p><div class="inspector-state">'+esc(c.disabled?'Indisponible':c.checked?'Module activé':'Module désactivé')+'</div>'+button({id:'open:'+c.id,label:'Configurer le module',disabled:c.disabled},'primary')+button({id:'customize:'+c.id,label:'Personnaliser l’apparence',disabled:c.disabled},'link')+'</aside>'}
function workspaceHead(model,title,links){
    return '<header class="workspace-head"><div class="workspace-identity">'+brandMarkup(model)+'<i aria-hidden="true"></i><h1>'+esc(title)+'</h1></div>'+
        (links&&links.length?'<nav class="workspace-tools" aria-label="Outils du client">'+links.map(function(a){
            return button(a,a.id==='back'?'workspace-exit':'workspace-tool');
        }).join('')+'</nav>':'')+'</header>';
}
function moduleDirectory(model){
    renderedModuleFilter=moduleFilter;
    var list=filteredCards(model),tools=model.footer||[];
    var links=['quickActions','wiki','addons'].map(function(id){return tools.find(function(a){return a.id===id})}).filter(Boolean);
    return '<div class="shell module-shell mod-library enter"><header class="client-bar">'+brandMarkup(model)+
        '<nav aria-label="Client"><button aria-current="page">Mods</button>'+button({id:'settings',label:'Réglages'})+button({id:'shortcuts',label:'Commandes'})+'</nav>'+
        button({id:'back',label:'Fermer'},'client-close')+'</header><div class="library-body"><aside class="mod-categories"><h2>Catégories</h2>'+
        (model.navigation||[]).map(function(a){return '<button data-action="'+esc(a.id)+'" aria-current="'+(a.selected?'page':'false')+'">'+esc(a.label)+'</button>'}).join('')+
        '<div class="library-shortcuts">'+links.map(function(a){return button(a,'quiet')}).join('')+'</div></aside><main class="mod-list"><div class="library-search">'+
        '<label class="module-search">'+moduleIcon('zoom')+'<input id="search" maxlength="80" aria-label="Rechercher un mod" placeholder="Rechercher un mod…" value="'+esc(model.query||'')+'"></label>'+
        '<div class="module-filters">'+[['all','Tous'],['active','Actifs'],['favourites','Favoris']].map(function(a){return '<button data-module-filter="'+a[0]+'" aria-pressed="'+(moduleFilter===a[0])+'">'+a[1]+'</button>'}).join('')+'</div></div>'+
        '<div class="scroll library-scroll">'+(list.length?'<div class="mod-matrix">'+list.map(directoryRow).join('')+'</div>':'<div role="status" class="empty">Aucun mod trouvé.</div>')+
        '</div><footer class="library-foot"><div class="module-heading"><p>'+activeCount(model)+'</p></div>'+button({id:'hud',label:'Modifier le HUD'})+'</footer></main></div></div>';
}
function directoryRow(c){
    var off=c.disabled?' disabled':'',id=esc(c.id),label=esc(c.label),gear='<svg aria-hidden="true" viewBox="0 0 24 24"><path d="m9 3-.8 2.5-2 .9-2.4-.5-2 3.4 1.8 1.8v2l-1.8 1.8 2 3.4 2.4-.5 2 .9L9 21h5l.8-2.3 2-.9 2.4.5 2-3.4-1.8-1.8v-2l1.8-1.8-2-3.4-2.4.5-2-.9L14 3z"/><circle cx="11.5" cy="12" r="3"/></svg>';
    return '<article class="module-card mod-tile '+(c.checked?'is-on':'is-off')+'" title="'+esc(c.disabled?c.reason:c.showDescription===false?'':c.help)+'">'+
        '<button class="mod-face" data-action="open:'+id+'"'+off+'>'+ (c.showIcon===false?'':'<span class="mod-symbol"'+(c.customAccent?' style="color:#'+esc(c.customAccent)+'"':'')+'>'+moduleIcon(c.id)+'</span>')+'<strong>'+label+'</strong></button>'+
        '<button class="mod-gear" title="Configurer '+label+'" aria-label="Configurer '+label+'" data-action="open:'+id+'"'+off+'>'+gear+'</button>'+
        '<div class="mod-mini"><button data-action="pin:'+id+'" title="Favori" aria-label="Épingler '+label+'" aria-pressed="'+!!c.favourite+'"'+off+'>'+(c.favourite?'★':'☆')+'</button>'+
        (c.hasHud?button({id:'panel:'+c.id,label:'HUD',disabled:c.disabled}):'')+'</div>'+
        '<button class="switch mod-enable '+(c.checked?'on':'')+'" role="switch" aria-label="Activer '+label+'" aria-checked="'+!!c.checked+'" data-action="toggle:'+id+'"'+off+'><span class="module-state">'+(c.disabled?'Indisponible':c.checked?'Activé':'Désactivé')+'</span></button></article>';
}
function settingsWorkspace(model){
    var nav=model.navigation||[],links=(model.footer||[]).filter(function(a){return a.id!=='back'});
    return '<div class="shell settings-shell index-settings client-preferences enter"><header class="client-bar">'+brandMarkup(model)+
        '<strong>'+esc(model.title||'Réglages')+'</strong>'+button({id:'back',label:'Retour'},'client-close')+'</header>'+
        '<div class="library-body">'+(nav.length?'<aside class="mod-categories"><h2>Sections</h2>'+nav.map(function(a){
            return '<button data-action="'+esc(a.id)+'" aria-current="'+(a.selected?'page':'false')+'">'+esc(a.label)+'</button>';
        }).join('')+'</aside>':'')+'<main class="mod-list"><div class="inspector-search">'+settingsSearch()+'</div>'+
        '<div class="scroll indexed-settings-scroll">'+settingsBody(model)+'</div></main></div>'+
        (links.length||model.status?'<footer class="library-foot">'+links.map(function(a){return button(a,'quiet')}).join('')+'<span>'+esc(model.status||'')+'</span></footer>':'')+'</div>';
}

function moduleEditor(model){
    var m=model.module,view=m.view||'options',sections=model.navigation||[];
    var pages=[{id:'options',label:'Options',icon:'overlay',enabled:m.options!==false},
        {id:'appearance',label:'Apparence',icon:'rarity',enabled:m.canCustomize},
        {id:'hud',label:'Panneau HUD',icon:'fps',enabled:m.hasHud}].filter(function(p){return p.enabled});
    var tools=(model.footer||[]).filter(function(a){return a.id!=='back'}),siblings=m.siblings||[];
    return '<div class="shell module-editor mod-inspector enter"><header class="client-bar">'+brandMarkup(model)+
        '<nav>'+button({id:'module:catalog',label:'‹ '+(m.returnLabel||'Mods')})+'</nav><strong>'+esc(m.label)+'</strong>'+button({id:'back',label:'Retour'},'client-close')+'</header>'+
        '<div class="library-body">'+(siblings.length?'<aside class="mod-categories sibling-list" aria-label="Changer de mod">'+siblings.map(function(c){
            return '<button data-action="module:sibling:'+esc(c.id)+'" aria-current="'+(c.id===m.id?'page':'false')+'">'+esc(c.label)+'</button>';
        }).join('')+'</aside>':'')+'<main class="editor-fields"><div class="inspector-banner"><span class="mod-symbol">'+moduleIcon(m.id)+'</span><div><small>'+esc(m.category)+'</small><h1>'+esc(m.label)+'</h1></div>'+
        '<button class="inspector-pin" aria-label="Favori" data-action="module:favourite" aria-pressed="'+!!m.favourite+'">'+(m.favourite?'★':'☆')+'</button>'+
        '<button class="inspector-enable" data-action="module:toggle" role="switch" aria-checked="'+!!m.enabled+'"'+(m.allowed===false?' disabled':'')+'>'+(m.enabled?'Activé':'Désactivé')+'</button></div>'+
        '<nav class="inspector-tabs">'+pages.map(function(p){return '<button data-action="module:'+p.id+'" aria-current="'+(view===p.id?'page':'false')+'">'+p.label+'</button>'}).join('')+'</nav>'+
        '<div class="inspector-search">'+settingsSearch()+'</div>'+
        (sections.length>1?'<nav class="editor-groups">'+sections.map(function(g){return button(g,g.selected?'selected':'')}).join('')+'</nav>':'')+
        '<div class="scroll editor-scroll">'+settingsBody(model)+'</div></main></div>'+
        (tools.length?'<footer class="library-foot">'+tools.map(function(a){return button(a,'quiet')}).join('')+'</footer>':'')+'</div>';
}

function moduleWorkspace(model){
    renderedModuleFilter=moduleFilter;
    var links=model.footer||[],hud=links.find(function(a){return a.id==='hud'}),close=links.find(function(a){return a.id==='back'});
    var shortcuts=links.filter(function(a){return a.id!=='hud'&&a.id!=='back'});
    return '<div class="shell module-shell enter"><header class="top">'+brandMarkup(model)+'<div class="workspace-actions">'+
        (hud?button(hud,'hud-action'):'')+(close?button(close,'close-action'):'')+'</div></header><div class="workspace">'+rail(model)+
        '<main class="content" aria-label="Modules"><div class="heading module-heading"><div><h1 class="title">Modules</h1><p role="status">'+activeCount(model)+'</p></div></div>'+
        '<div class="module-toolbar"><label class="module-search"><svg aria-hidden="true" viewBox="0 0 24 24"><circle cx="10" cy="10" r="6.5"/><path d="M15 15l5.5 5.5"/></svg>'+
        '<input type="text" id="search" maxlength="80" placeholder="Rechercher un module…" value="'+esc(model.query||'')+'" aria-label="Rechercher un module"><kbd aria-hidden="true">/</kbd></label>'+
        '<div class="module-filters" role="group" aria-label="Afficher les modules">'+[['all','Tous'],['active','Actifs'],['favourites','Favoris']].map(function(f){
            return '<button data-module-filter="'+f[0]+'" aria-pressed="'+(moduleFilter===f[0])+'" class="'+(moduleFilter===f[0]?'selected':'')+'">'+f[1]+'</button>';
        }).join('')+'</div></div><div class="scroll module-scroll">'+cards(model)+'</div></main>'+(model.layout==='INSPECTOR'?moduleInspector(model):'')+
        '</div><footer class="footer module-footer"><nav aria-label="Outils">'+shortcuts.map(function(item){return button(item,item.id==='quickActions'?'quiet':'link')}).join('')+'</nav></footer></div>';
}
function activeCount(m){
    var total=m.total==null?(m.cards||[]).length:m.total,n=m.active||0;
    return total+' module'+(total===1?'':'s')+' · '+n+' actif'+(n===1?'':'s');
}

function setSliderValue(range,value,suffix){var box=range.closest('.slider-box')||range.parentElement,head=box.querySelector('.slider-head'),output=head&&head.querySelector('output'),number=head&&head.querySelector('[data-number]');if(output)output.textContent=value+suffix;if(number&&number!==document.activeElement){number.value=value;number.removeAttribute('aria-invalid')}}
function settingRows(model){return '<div class="settings-list">'+(model.rows||[]).map(function(r){var control='';if(r.type==='toggle')control='<button class="switch '+(r.checked?'on':'')+'" data-action="'+esc(r.id)+'" role="switch" aria-checked="'+r.checked+'" aria-label="'+esc(r.label)+'" '+(r.disabled?'disabled':'')+'></button>';else if(r.type==='field')control='<input type="text" maxlength="256" data-field="'+esc(r.id)+'" value="'+esc(r.value)+'" aria-label="'+esc(r.label)+'" '+(r.disabled?'disabled':'')+'>';else if(r.type==='slider'){var fill=(r.value-r.min)/(r.max-r.min)*100;control='<div class="slider-box"><div class="slider-head">'+(r.precise?'<label class="number-value"><input type="text" inputmode="decimal" maxlength="16" data-number="'+esc(r.id)+'" data-min="'+r.min+'" data-max="'+r.max+'" '+(r.disabled?'disabled ':'')+'value="'+esc(r.value)+'" aria-label="Valeur exacte : '+esc(r.label)+'"><span>'+esc(r.suffix)+'</span></label>':'<output>'+esc(r.value)+esc(r.suffix)+'</output>')+'</div><div class="slider-track"><input type="range" min="'+r.min+'" max="'+r.max+'" step="'+r.step+'" value="'+r.value+'" style="--fill:'+fill+'%" data-field="'+esc(r.id)+'" data-suffix="'+esc(r.suffix)+'" aria-label="'+esc(r.label)+'" '+(r.disabled?'disabled':'')+'>'+(r.default!=null&&r.max>r.min?'<i class="slider-default-marker" style="left:'+Math.max(0,Math.min(100,(r.default-r.min)/(r.max-r.min)*100))+'%" aria-hidden="true"></i>':'')+'</div>'+(r.default!=null?'<div class="default">Par défaut : '+esc(r.default)+esc(r.suffix)+'</div>':'')+'</div>'}else if(r.type==='action')control=button({id:r.id,label:r.value||'Ouvrir',disabled:r.disabled});else control='<span class="value">'+esc(r.value)+'</span>';return '<div class="setting-row" data-setting-row="'+esc(r.id)+'"'+(r.disabled?' aria-disabled="true"':'')+'><div class="copy"><h3>'+esc(r.label)+'</h3><p>'+esc(r.help)+'</p></div>'+control+'</div>'}).join('')+'</div>'}
function previewMarkup(p){if(!p)return '';var art='';if(p.type==='block'){var fill=p.mode==='BORDER'?'none':'#'+esc(p.fill),stroke=p.mode==='FILLED'?'none':'#'+esc(p.border);art='<svg class="block-preview '+(p.animation==='STATIC'?'':'cycling')+'" style="--cycle:'+Number(p.cycle||6)+'s" viewBox="0 0 180 140"><g fill="'+fill+'" fill-opacity="'+Number(p.fillOpacity)+'" stroke="'+stroke+'" stroke-opacity="'+Number(p.borderOpacity)+'" stroke-width="'+Math.max(1,Number(p.width))+'" stroke-linejoin="round"><path d="M90 15l58 30-58 30-58-30z"/><path d="M32 45l58 30v57l-58-30z"/><path d="M90 75l58-30v57l-58 30z"/></g></svg>'}else if(p.type==='crosshair'){var gap=Number(p.gap),length=Number(p.length),w=Number(p.width),center=90,shape='';if(p.shape==='DOT')shape='<circle cx="90" cy="70" r="'+Math.max(1,w)+'"/>';else if(p.shape==='SQUARE')shape='<rect x="'+(center-gap-length)+'" y="'+(70-gap-length)+'" width="'+(2*(gap+length))+'" height="'+(2*(gap+length))+'" fill="none"/>';else shape='<path d="M'+(90-gap-length)+' 70h'+length+'m'+(2*gap)+' 0h'+length+'M90 '+(70+gap)+'v'+length+(p.shape==='T'?'':'M90 '+(70-gap-length)+'v'+length)+'" fill="none"/>';if(p.dot)shape+='<circle cx="90" cy="70" r="1"/>';art='<svg class="crosshair-preview" viewBox="0 0 180 140"><g transform="translate(90 70) scale(2) translate(-90 -70)" fill="#'+esc(p.color)+'" stroke="#'+esc(p.color)+'" stroke-width="'+w+'" opacity="'+Number(p.opacity)+'">'+(Number(p.outline)>0?'<g stroke="#080b10" stroke-width="'+(w+2*Number(p.outline))+'" fill="#080b10">'+shape+'</g>':'')+shape+'</g></svg>'}else if(p.type==='rarity'){art='<div class="rarity-preview">'+(p.colors||[]).map(function(c){return '<span class="'+(p.corners?'corners':'')+'" style="--rarity:'+esc(c.ink)+';border-color:'+esc(c.border)+';background:'+esc(c.fill)+'">'+moduleIcon('crafting')+'</span>'}).join('')+'</div>'}else if(p.type==='ore')art=p.image?'<img class="ore-preview" alt="Aperçu de la texture" src="data:image/png;base64,'+esc(p.image)+'">':'<span class="muted">Texture disponible en jeu</span>';return '<h3>'+esc(p.title||'Aperçu')+'</h3><div class="preview-stage">'+art+'</div><p>Les réglages se reflètent ici.</p>'}
function updateSettingsPreview(model){var host=document.getElementById('settings-live-preview');if(host&&model.preview){var source=host.cloneNode(false);source.innerHTML=previewMarkup(model.preview);morph(host,source)}}
function settingsSearch(){return '<div class="settings-tools"><label><svg viewBox="0 0 24 24"><circle cx="10" cy="10" r="6.5"/><path d="M15 15l5 5"/></svg><input id="settings-search" value="'+esc(settingsQuery)+'" placeholder="Trouver un réglage…" aria-label="Rechercher dans tous les réglages"><kbd aria-hidden="true">/</kbd></label></div>'}
function settingsBody(model){return '<div class="settings-body '+(model.preview?'has-preview':'')+'"><div class="settings-sections">'+(model.sections||[{id:'group:0',title:model.section,rows:model.rows,selected:true}]).map(function(section,index){return '<details class="settings-section" data-section="'+esc(section.id)+'" data-active="'+!!section.selected+'" '+(section.selected?'open':'hidden')+'><summary><span>'+esc(section.title)+'</span><span class="section-count">'+section.rows.length+' réglages</span></summary>'+settingRows(section)+'</details>'}).join('')+'<div role="status" class="settings-empty" hidden>Aucun réglage ne correspond à votre recherche.</div></div>'+(model.preview?'<aside id="settings-live-preview" class="settings-preview">'+previewMarkup(model.preview)+'</aside>':'')+'</div>'}
function settings(model){return settingsSearch()+settingsBody(model)}

function searchable(value){return String(value||'').normalize('NFD').replace(/[\u0300-\u036f]/g,'').toLocaleLowerCase('fr').trim()}
function filterSettings(query){query=searchable(query);var count=0;document.querySelectorAll('.settings-section').forEach(function(section){if(query&&!section.hasAttribute('data-before-search'))section.setAttribute('data-before-search',section.open?'open':'closed');var shown=0;section.querySelectorAll('.setting-row').forEach(function(row){var match=!query||searchable(row.textContent).indexOf(query)!==-1;row.hidden=!match;if(match)shown++});section.hidden=!shown||!query&&section.getAttribute('data-active')==='false';if(!query&&!section.hidden)section.open=true;if(query&&shown)section.open=true;else if(!query&&section.hasAttribute('data-before-search')){section.open=section.getAttribute('data-before-search')==='open';section.removeAttribute('data-before-search')}count+=shown});var empty=document.querySelector('.settings-empty');if(empty)empty.hidden=count>0}

function library(model){return '<div class="library"><div class="entry-list">'+(model.cards||[]).map(function(c){return '<button class="entry '+(c.selected?'selected':'')+'" data-action="entry:'+esc(c.id)+'">'+(c.icon?'<span class="item-icon" data-icon="'+esc(c.icon)+'"></span>':'')+'<span class="copy"><strong>'+esc(c.label)+'</strong><small>'+esc(c.help)+'</small></span></button>'}).join('')+'</div><article class="article"><h2>'+esc(model.detailTitle||'Choisissez une fiche')+'</h2><p class="muted">'+esc(model.detailSubtitle)+'</p>'+(model.sections||[]).map(function(section){return '<section><h3>'+esc(section.title)+'</h3>'+section.lines.map(function(line){return line.id?button({id:line.id,label:line.label},'link'):'<p>'+esc(line.label)+'</p>'}).join('')+'</section>'}).join('')+'</article></div>'}
function calculator(model){return '<div class="quantity"><label for="quantity">Quantité souhaitée</label><input id="quantity" data-field="quantity" type="text" maxlength="7" value="'+esc(model.quantity)+'" inputmode="numeric"></div><div class="materials">'+model.materials.map(function(r){return '<div class="material '+(r.ready?'ready':'')+'"><span class="item-icon" data-icon="'+esc(r.icon)+'"></span><div class="copy"><h3>'+esc(r.label)+'</h3><p>'+esc(r.help)+'</p></div><span class="counts">'+esc(r.owned)+' / '+esc(r.required)+'</span></div>'}).join('')+'</div>'}
function layoutMini(mode){var svg='<rect x="1" y="1" width="238" height="128" rx="5" fill="var(--mini-bg)" stroke="var(--mini-line)"/><path d="M1 16h238" stroke="var(--mini-line)"/><rect x="7" y="6" width="42" height="4" rx="2" fill="var(--mini-muted)"/>';function rect(x,y,w,h,detail){return '<g><rect x="'+x+'" y="'+y+'" width="'+w+'" height="'+h+'" rx="3" fill="var(--mini-card)" stroke="var(--mini-line)"/>'+(detail?'<circle cx="'+(x+w/2)+'" cy="'+(y+13)+'" r="7" fill="var(--preview-accent)" opacity=".5"/><rect x="'+(x+7)+'" y="'+(y+h-10)+'" width="'+(w-14)+'" height="3" rx="1" fill="var(--mini-muted)"/>':'<rect x="'+(x+5)+'" y="'+(y+5)+'" width="'+Math.min(8,w/4)+'" height="'+Math.min(8,h-10)+'" rx="2" fill="var(--preview-accent)" opacity=".65"/><path d="M'+(x+17)+' '+(y+8)+'h'+Math.max(6,w-24)+'" stroke="var(--mini-muted)"/>')+'</g>'}function rail(w){svg+='<path d="M'+w+' 16v113" stroke="var(--mini-line)"/>';for(var r=0;r<5;r++)svg+='<rect x="7" y="'+(26+r*16)+'" width="'+(w-14)+'" height="5" rx="2" fill="var(--mini-muted)" opacity="'+(r===0?'.9':'.35')+'"/>'}function grid(x,y,w,cols,rows,h,detail){var cw=(w-(cols-1)*5)/cols;for(var i=0;i<cols*rows;i++)svg+=rect(x+i%cols*(cw+5),y+Math.floor(i/cols)*(h+5),cw,h,detail)}if(mode==='COMPACT'){rail(25);grid(31,23,201,4,4,20,false)}else if(mode==='FOCUS'){for(var i=0;i<4;i++)svg+='<rect x="'+(35+i*44)+'" y="22" width="36" height="6" rx="3" fill="var(--mini-muted)" opacity=".4"/>';grid(55,37,130,1,2,36,false)}else if(mode==='LIST'){rail(34);grid(42,24,190,1,4,20,false)}else if(mode==='GALLERY'){rail(30);grid(37,23,195,3,2,47,true)}else if(mode==='INSPECTOR'){rail(25);grid(32,24,91,1,4,20,false);svg+='<rect x="132" y="24" width="100" height="95" rx="4" fill="var(--mini-card)" stroke="var(--mini-line)"/><circle cx="182" cy="45" r="11" fill="var(--preview-accent)" opacity=".5"/><path d="M145 69h74m-74 10h57m-57 10h65" stroke="var(--mini-muted)"/><rect x="145" y="103" width="74" height="7" rx="3" fill="var(--preview-accent)" opacity=".6"/>'}else if(mode==='RAIL'){rail(18);grid(25,24,207,3,3,28,false)}else if(mode==='WIDE'){rail(30);grid(38,24,194,2,3,28,false)}else{rail(35);grid(43,24,189,3,3,28,false)}return '<svg class="layout-mini" viewBox="0 0 240 130" aria-label="Aperçu de la disposition '+esc(mode)+'">'+svg+'</svg>'}
function gallery(model){return (model.kind==='setup'?'<div class="setup-progress">'+[0,1,2].map(function(i){return '<i class="'+(i<=model.step?'on':'')+'"></i>'}).join('')+'</div>':'')+'<div class="gallery">'+(model.cards||[]).map(function(c){var preview='';if(c.background){preview=model.galleryTab===1?layoutMini(c.mode):'<div class="miniature surface-mini"><span>Session de minage</span><small>18,94k$ · 12:34</small><i></i></div>'}return '<button data-action="'+esc(c.id)+'" '+(c.disabled?'disabled ':'')+'class="preview-card '+(c.selected?'selected ':'')+esc(c.style||'')+' '+esc(c.mode||'')+'" style="'+(c.background?'background:'+c.background+';color:'+c.ink+';--preview-accent:#'+c.accent:'')+'"><strong>'+esc(c.label)+'</strong>'+preview+'<p class="preview-help">'+esc(c.help||(!c.background?'Cliquez pour sélectionner':''))+'</p></button>'}).join('')+'</div>'}

function colour(model){return '<div class="colour-editor"><div class="colour-main"><div class="sv" data-sv="true" style="--hue:'+model.hue*360+'"><b style="left:'+model.saturation*100+'%;top:'+(1-model.brightness)*100+'%"></b></div><input type="range" min="0" max="1" step="0.001" value="'+model.hue+'" data-colour="hue" aria-label="Teinte"><div class="muted" style="font-size:10px">Teinte</div></div><div class="colour-values"><div class="colour-swatch" style="background:#'+model.hex+'"></div><input type="text" data-colour="hex" maxlength="7" value="#'+model.hex+'" aria-label="Code hexadécimal"><p>Déplacez le repère pour régler la saturation et la luminosité, puis choisissez la teinte.</p></div></div>'}

function studioTile(item,nativeIcons){
    var name=String(item.label),split=name.indexOf(' - ');
    var title=split<0?name:name.slice(0,split),detail=split<0?item.help:name.slice(split+3);
    return '<button class="model-tile '+(item.selected?'selected':'')+'" data-action="model:'+esc(item.id)+'" title="'+esc(name)+'" aria-label="'+esc(name)+'" aria-pressed="'+!!item.selected+'">'+
        '<span class="model-object" data-icon="'+esc(item.id)+'">'+(nativeIcons?'':moduleIcon('studio'))+'</span>'+
        '<strong>'+esc(title)+'</strong><small>'+esc(detail)+'</small>'+(item.selected?'<i class="model-check" aria-hidden="true">✓</i>':'')+'</button>';
}
function studio(m){var stage='<section class="studio-stage"><div class="stage-caption"><span class="section-label">APERÇU EN DIRECT</span><span class="live-dot"></span></div><div class="stage-art" data-surface="player"><div class="stage-orbit orbit-one"></div><div class="stage-orbit orbit-two"></div><div class="stage-platform"></div>'+(!m.inWorld?'<div class="stage-empty">'+moduleIcon('studio')+'<strong>Votre personnage vous attend</strong><p>Rejoignez une partie pour voir les modèles en 3D.</p></div>':'')+'</div><div class="stage-description"><h2>'+esc(m.chosen)+'</h2><p>Glisser pour tourner · Molette pour zoomer</p></div><div class="stage-controls">'+button({id:'reset-view',label:'Recentrer'},'quiet')+(!m.fullscreen?button({id:'enlarge',label:'Agrandir'},'quiet'):'')+'</div></section>';return '<div class="shell studio-shell enter"><header class="top">'+brandMarkup(m)+'<div class="studio-top-actions">'+(!m.fullscreen?button({id:'settings',label:'Réglages de la pioche'},'quiet'):'')+button({id:'back',label:'Retour'},'quiet')+'</div></header><main class="studio-workspace '+(m.fullscreen?'studio-fullscreen':'')+'">'+stage+(!m.fullscreen?'<section class="studio-library"><div class="studio-library-heading"><div><h1>Atelier de pioches</h1></div><span class="model-total">'+esc(m.total)+' modèles</span></div><div class="studio-search"><input id="search" placeholder="Rechercher un modèle…" value="'+esc(m.query)+'" aria-label="Rechercher un modèle">'+(m.query?'<button data-studio-clear>Effacer</button>':'')+'<button class="quiet" data-action="folder" title="Ouvrir le dossier des modèles">'+moduleIcon('inventory')+'</button></div><nav class="studio-filters">'+(m.navigation||[]).map(function(n){return button(n,n.selected?'selected':'')}).join('')+'</nav><div class="studio-model-scroll scroll"><div class="studio-model-grid">'+(m.items||[]).map(function(item){return studioTile(item,m.nativeIcons);}).join('')+'</div>'+(!(m.items||[]).length?'<div class="empty">Aucun modèle trouvé.</div>':'')+'</div><div class="studio-pagination"><span>'+esc(m.status||'Votre choix est enregistré automatiquement')+'</span><div>'+button({id:'previous',label:'‹',disabled:m.page<=1},'quiet')+'<small>'+m.page+' / '+m.pages+'</small>'+button({id:'next',label:'›',disabled:m.page>=m.pages},'quiet')+'</div></div></section>':'')+'</main><footer class="footer studio-footer">'+(!m.fullscreen?'<div class="studio-shortcuts">'+[['hand','Prise en main','inventory'],['swing','Animation','studio'],['presets','Préréglages','objectives']].map(function(a){return '<button data-action="'+a[0]+'">'+moduleIcon(a[2])+'<span>'+a[1]+'</span><i>↗</i></button>'}).join('')+'</div><div class="studio-file-actions">'+button({id:'native',label:'Modèle d’origine'},'link')+button({id:'reload',label:'Recharger les imports'},'link')+'</div>':'<span class="status">Le modèle, la texture et votre équipement sont rendus par Minecraft.</span>')+'</footer></div>'}
function collection(m){return (m.blocked?'<div class="collection-notice">Ce module est désactivé par l’administration. Les alertes ne sont pas actives.</div>':'')+(m.metrics?'<div class="metric-grid">'+m.metrics.map(function(v){return '<div class="metric-tile"><small>'+esc(v.label)+'</small><strong>'+esc(v.value)+'</strong><span>'+esc(v.help||'')+'</span></div>'}).join('')+'</div>':'')+'<div class="collection '+(m.grid?'collection-grid':'')+'">'+(m.entries||[]).map(function(e){return '<article class="collection-entry '+(e.selected?'selected':'')+'" '+(e.id?'role="button" tabindex="0" data-action="'+esc(e.id)+'"':'')+'>'+ (e.icon?'<span class="collection-icon" data-icon="'+esc(e.icon)+'">'+(!m.nativeIcons?moduleIcon('inventory'):'')+'</span>':'')+'<div class="copy"><h3>'+(e.labelHtml||esc(e.label))+'</h3><p>'+esc(e.help)+'</p></div>'+(e.value?'<strong class="entry-value">'+esc(e.value)+'</strong>':'')+'<div class="entry-actions">'+(e.actions||[]).map(function(a){return button(a,'quiet')}).join('')+'</div></article>'}).join('')+'</div>'+(!(m.entries||[]).length?'<div class="empty">'+esc(m.empty||'Aucun élément à afficher.')+'</div>':'')}


function editorRange(id,label,value,min,max){return '<label class="editor-range"><span>'+esc(label)+'<output>'+value+'%</output></span><input type="range" data-field="'+id+'" data-suffix="%" min="'+min+'" max="'+max+'" step="1" value="'+value+'" style="--fill:'+((value-min)/(max-min)*100)+'%"></label>'}
function hudEditor(m) {
    var tray=m.tray||'NONE';
    var panel='';
    if(tray==='WIDGETS'){
        panel='<div class="hud-tray-label">Panneaux du HUD '+button({id:'modules',label:'Modules'},'hud-route-back')+'</div><div class="hud-picker">'+(m.choices||[]).map(function(c){
            return button(c,c.selected?'selected':'');
        }).join('')+'</div><div class="hud-tray-tools">'+
        button({id:'examples',label:m.examples?'Vue en jeu':'Tous les aperçus'},'quiet')+
        button({id:'arrange',label:'Placement automatique'},'quiet')+
        button({id:'undo-placement',label:'Annuler le placement',disabled:!m.canUndoPlacement},'quiet')+'</div>';
    }else if(tray==='ADJUST'){
        panel='<div class="hud-tray-label">'+esc(m.selectedLabel)+'</div><div class="hud-tray-tools">'+
            button({id:'visible',label:m.visible?'Visible en jeu':'Masqué en jeu'},m.visible?'selected':'')+
            button({id:'style',label:m.style},'quiet')+button({id:'reset',label:'Rétablir'},'quiet')+'</div>'+
            editorRange('scale','Taille',m.scale,40,250)+editorRange('opacity','Opacité',m.opacity,0,100)+
            (m.selected===0?'<div class="hud-tray-tools"><span>'+esc(m.rows)+' lignes de trouvailles</span>'+
            button({id:'rows-down',label:'−',disabled:m.rows<=3})+button({id:'rows-up',label:'+',disabled:m.rows>=16})+'</div>':'');
    }else if(tray==='ALIGN'){
        panel='<div class="hud-tray-label">Aligner '+esc(m.selectedLabel)+'</div><div class="hud-picker">'+
            ['Gauche','Centrer H','Droite','Haut','Centrer V','Bas'].map(function(s,i){return button({id:'align:'+i,label:s})}).join('')+
            '</div><div class="hud-tray-tools">'+button({id:'snap',label:'Aimantation'},m.snapping?'selected':'')+
            button({id:'guides',label:'Repères'},m.guides?'selected':'')+button({id:'dock',label:m.dockTop?'Ancrer en bas':'Ancrer en haut'},'quiet')+'</div>';
    }
    if(m.hidden)return '<button class="hud-reopen" data-web-control data-action="hide">Outils du HUD · H</button>';
    var launch=m.playMenu && tray==='NONE' && !m.manipulating ? '<div class="play-orbit" data-web-control><img alt="" src="data:image/png;base64,{{LOGO}}"><button class="play-mods" data-action="modules">'+moduleIcon('overlay')+'<strong>MODS</strong></button><div>'+ (m.wardrobe?button({id:'wardrobe',label:'Cosmétiques'}):'')+button({id:'preferences',label:'Réglages'})+'</div></div>' : '';
    return launch+'<div class="hud-workbench '+(m.dockTop?'hud-dock-top':'')+'">'+
        (panel?'<section class="hud-tray" data-web-control>'+panel+'</section>':'')+
        '<nav class="hud-dock" data-web-control aria-label="Éditeur du HUD">'+
        '<img src="data:image/png;base64,{{LOGO}}" alt="">'+
        button({id:'widgets',label:'Panneaux'},tray==='WIDGETS'?'selected':'')+
        button({id:'adjust',label:m.selectedLabel+' ›'},tray==='ADJUST'?'selected':'')+
        button({id:'alignment',label:'Aligner'},tray==='ALIGN'?'selected':'')+
        button({id:'hide',label:'H'},'hud-hide')+button({id:'back',label:'Terminer'},'primary')+'</nav>'+
        '<div class="hud-hint">Glisser pour déplacer · Molette pour redimensionner · H pour masquer</div></div>';
}



function inventoryEditor(m){return '<div class="editor-overlay"><header class="editor-top" data-web-control>'+brandMarkup(m)+'<div class="editor-title"><strong>Vos commandes, à portée de clic.</strong><span>Glisser pour déplacer · clic droit pour personnaliser</span></div>'+button({id:'profiles',label:'Profils'},'quiet')+button({id:'back',label:'Terminer'},'primary')+'</header><aside class="editor-inspector" data-web-control><span class="section-label">BOUTONS D’INVENTAIRE</span><h2>'+esc(m.selectedLabel)+'</h2><p class="editor-copy">'+esc(m.selected?m.command?'Commande : /'+m.command:'Personnalisez son icône, son style et sa commande.':'Cliquez sur un bouton autour de l’inventaire ou ajoutez-en un nouveau.')+'</p>'+button({id:'edit',label:'Personnaliser ce bouton',disabled:!m.selected},'primary')+button({id:'add',label:'Ajouter un bouton',disabled:m.count>=32},'quiet')+'<div class="editor-control-row"><span>Grille d’alignement</span><button class="switch '+(m.snapping?'on':'')+'" data-action="snap" aria-label="Aimantation" role="switch" aria-checked="'+m.snapping+'"></button></div><div class="editor-profile"><small>PROFIL ACTUEL</small><strong>'+esc(m.profile)+'</strong><span>'+m.count+' / 32 boutons</span></div></aside><div class="editor-bottom" data-web-control><span>Les commandes ne sont pas exécutées dans l’éditeur.</span><span>Positions enregistrées automatiquement</span></div></div>'}
function wheel(m){return '<div class="wheel-overlay"><div class="wheel-space" data-surface="wheel"><div class="wheel-orbit"></div><div class="wheel-center"><small>COMMANDES</small><strong>'+esc(m.selected>=0?m.items[m.selected].label:'À vous de choisir')+'</strong><p>'+esc(m.selected>=0&&m.items[m.selected].command?'/'+m.items[m.selected].command:'Échap pour annuler')+'</p></div>'+m.items.map(function(c,i){var angle=(i*45-90)*Math.PI/180,x=50+Math.cos(angle)*41,y=50+Math.sin(angle)*41;return '<div class="wheel-tile '+(m.selected===i?'selected':'')+'" style="left:'+x+'%;top:'+y+'%"><span data-icon="'+i+'">'+(!m.nativeIcons?moduleIcon('wheel'):'')+'</span><strong>'+esc(c.label)+'</strong><small>'+(i+1)+'</small></div>'}).join('')+'</div><p class="wheel-hint">Relâchez la touche pour exécuter la commande.</p></div>'}

function website(m){return '<div class="website-shell"><header class="website-toolbar"><div class="website-brand">'+brandMarkup(m)+'</div><nav>'+m.actions.map(function(a){return button(a,'quiet')}).join('')+'</nav><span class="website-address" title="'+esc(m.url)+'">'+(m.loading?'Chargement… · ':'')+esc(m.url)+'</span><div class="website-zoom">'+button({id:'smaller',label:'−'},'quiet')+'<small>'+m.zoom+'%</small>'+button({id:'larger',label:'+'},'quiet')+'</div>'+button({id:'back',label:'Fermer'},'quiet')+'</header><main class="website-page">'+(m.error||m.outside?'<div class="website-message"><h2>'+(m.outside?'Lien externe':'Site indisponible')+'</h2><p>'+esc(m.error||'Ce lien ouvre un autre site dans votre navigateur.')+'</p>'+button({id:m.outside?'external':'reload',label:m.outside?'Ouvrir dans le navigateur':'Réessayer'},'primary')+button({id:'offline',label:'Consulter le wiki hors ligne'},'quiet')+'</div>':'<div class="website-viewport" data-surface="website"></div>')+'</main><footer class="website-footer"><span>Site communautaire · Connexion Internet nécessaire</span><nav>'+button({id:'external',label:'Navigateur externe'},'link')+button({id:'offline',label:'Wiki hors ligne'},'link')+'</nav></footer></div>'}
function frontMenu(model) {
    var icons = {modules:'tab',settings:'overlay',wardrobe:'cosmetics',clicker:'crafting',wiki:'servermenus'};
    var tools = (model.footer||[]).filter(function(a){return icons[a.id]});
    var other = (model.footer||[]).filter(function(a){return !icons[a.id]});
    var pause = model.kind === 'pause';
    var title = pause ? 'Partie en pause' : model.brand;
    return '<div class="entry-screen enter"><div class="entry-bar"><span></span><span class="entry-account">'+esc(model.username)+'</span></div>'+
        '<main class="entry-center"><img class="entry-crest" alt="" src="data:image/png;base64,{{LOGO}}"><h1>'+esc(title)+'</h1>'+
        '<div class="entry-play">'+(model.actions||[]).map(function(a){return button(a,a.primary?'primary':'')}).join('')+'</div>'+
        '<nav class="entry-tools" aria-label="Outils du client">'+tools.map(function(a){
            return '<button data-action="'+esc(a.id)+'"'+(a.disabled?' disabled':'')+'>'+moduleIcon(icons[a.id])+'<span>'+esc(a.label)+'</span></button>';
        }).join('')+'</nav></main><footer class="entry-foot">'+other.map(function(a){return button(a,'')}).join('')+'</footer></div>';
}
function setupPage(model) {
    var titles = ['Choisir une palette','Placer les informations en jeu','Activer les modules'];
    return '<section class="entry-setup"><header class="entry-setup-head"><img alt="" src="data:image/png;base64,{{LOGO}}"><strong>'+
        esc(model.brand)+'</strong><span>Premiers pas</span></header><nav class="setup-step-nav" aria-label="Étapes">'+
        (model.navigation||[]).map(function(n){return '<button data-action="'+esc(n.id)+'" aria-current="'+(n.selected?'step':'false')+'">'+esc(n.label)+'</button>'}).join('')+
        '</nav><main class="setup-options"><h1>'+esc(titles[model.step])+'</h1><p>'+esc(model.subtitle)+'</p><div class="setup-choices">'+
        (model.cards||[]).map(function(c){
            var preview = '';
            if(model.step===0)preview='<i class="setup-chip" style="border-color:'+esc(c.ink)+';background:#'+esc(c.accent)+'"></i>';
            if(model.step===1)preview='<span class="setup-hud-icon '+esc(c.mode)+'" aria-hidden="true"><i></i><i></i></span>';
            return '<button data-action="'+esc(c.id)+'" aria-pressed="'+(c.selected?'true':'false')+'"'+(c.disabled?' disabled':'')+'>'+preview+
                '<span>'+esc(c.label)+'</span>'+(c.selected?'<span class="check" aria-hidden="true">✓</span>':'')+'</button>';
        }).join('')+'</div></main><footer class="entry-setup-foot">'+(model.footer||[]).map(function(a){return button(a,a.id==='next'?'primary':'')}).join('')+'</footer></section>';
}

function featureWorkspace(model){
    var actions=model.footer||[],back=actions.filter(function(a){return a.id==='back'}),commands=actions.filter(function(a){return a.id!=='back'});
    var nav=model.navigation||[],kind=model.kind;
    var hasSearch=kind==='servers'||((kind==='library'||kind==='collection')&&model.query!=null);
    var prompt=kind==='servers'?'Rechercher un serveur…':kind==='library'?'Rechercher dans la bibliothèque…':'Rechercher…';
    var query=kind==='servers'?localQuery:model.query;
    var controls=hasSearch?'<label class="feature-search"><input type="text" id="search" aria-label="'+prompt+'" placeholder="'+prompt+'" value="'+esc(query||'')+'"><kbd aria-hidden="true">/</kbd></label>':'';
    if(kind==='servers')controls+='<div class="filters" role="group" aria-label="Serveurs"><button data-filter="all" aria-pressed="'+!favorites+'" class="'+(!favorites?'selected':'')+'">Tous</button><button data-filter="favorites" aria-pressed="'+favorites+'" class="'+(favorites?'selected':'')+'">Favoris</button></div>';
    var content=kind==='collection'?collection(model):kind==='library'?library(model):kind==='calculator'?calculator(model):kind==='gallery'?gallery(model):kind==='colour'?colour(model):cards(model);
    return '<div class="shell feature-workspace client-feature enter"><header class="client-bar">'+brandMarkup(model)+'<strong>'+esc(model.title)+'</strong>'+
        back.map(function(a){return button(a,'client-close')}).join('')+'</header><div class="library-body">'+
        (nav.length?'<aside class="mod-categories" aria-label="Sections">'+nav.map(function(a){return '<button data-action="'+esc(a.id)+'" aria-current="'+(a.selected?'page':'false')+'">'+esc(a.label)+'</button>'}).join('')+'</aside>':'')+
        '<main class="mod-list">'+(controls||model.subtitle?'<div class="feature-controls">'+controls+(model.subtitle?'<p>'+esc(model.subtitle)+'</p>':'')+'</div>':'')+
        '<div class="scroll '+(kind==='library'?'library-scroll':'')+'">'+content+'</div></main></div>'+
        (commands.length||model.status?'<footer class="library-foot"><nav aria-label="Actions">'+commands.map(function(a){return button(a,'quiet')}).join('')+'</nav><span role="status">'+esc(model.status||'')+'</span></footer>':'')+'</div>';
}
function render(model){if(model.kind==='setup')return setupPage(model);if(model.kind==='clicker')return window.renderClicker(model);if(model.kind==='website')return website(model);if(model.kind==='wheel')return wheel(model);if(model.kind==='inventoryeditor')return inventoryEditor(model);if(model.kind==='hudeditor')return hudEditor(model);if(model.kind==='studio')return studio(model);if(model.kind==='modules')return (model.layout||'STANDARD')==='STANDARD'?moduleDirectory(model):moduleWorkspace(model);if(model.kind==='settings'&&model.module)return moduleEditor(model);if(model.kind==='settings'&&(model.layout||'STANDARD')==='STANDARD')return settingsWorkspace(model);if(model.kind==='home'||model.kind==='pause')return frontMenu(model);if((model.layout||'STANDARD')==='STANDARD')return featureWorkspace(model);
return '<div class="shell '+(model.kind==='settings'?'settings-shell ':'')+'enter" '+(model.kind==='settings'?'style="--settings-height:'+Math.min(760,Math.max(430,225+Math.max.apply(null,(model.sections||[{rows:model.rows||[]}]).map(function(section){return section.rows.length}))*72))+'px"':'')+'>'+pageHeader(model)+'<div class="workspace">'+rail(model)+'<main class="content"><div class="heading"><div><h1 class="title">'+esc(model.title)+'</h1><p>'+esc(model.subtitle)+'</p></div>'+(model.kind==='modules'||model.kind==='servers'||(model.kind==='library'||model.kind==='collection')&&model.query!=null?'<input id="search" placeholder="'+(model.kind==='modules'?'Rechercher un module…':model.kind==='library'?'Rechercher dans le wiki…':model.kind==='collection'?'Rechercher…':'Rechercher un serveur…')+'" value="'+esc(model.kind==='servers'?localQuery:model.query)+'" aria-label="Rechercher">':'')+'</div><div class="scroll '+(model.kind==='library'?'library-scroll':'')+'">'+(model.kind==='servers'?'<div class="filters"><button data-filter="all" class="'+(!favorites?'selected':'')+'">Tous les serveurs</button><button data-filter="favorites" class="'+(favorites?'selected':'')+'">Favoris</button></div>':'')+(model.kind==='collection'?collection(model):model.kind==='settings'?settings(model):model.kind==='library'?library(model):model.kind==='calculator'?calculator(model):model.kind==='gallery'||model.kind==='setup'?gallery(model):model.kind==='colour'?colour(model):cards(model))+'</div></main></div>'+footer(model)+'</div>'}
function moduleColour(){return 'var(--accent)'}
function moduleIcon(id){var paths={
clicker:'<path d="M4 8l8-5 8 5v9l-8 4-8-4zM4 8l8 5 8-5M12 13v8"/>',
cameralock:'<path d="M4 8V5h3m10 0h3v3M4 16v3h3m10 0h3v-3"/><rect x="8" y="10" width="8" height="7" rx="1.5"/><path d="M10 10V8a2 2 0 014 0v2"/>',
smartauto:'<path d="M4 5h13a3 3 0 010 6H7a3 3 0 000 6h13M17 14l3 3-3 3"/><circle cx="4" cy="5" r="1.5"/>',
session:'<circle cx="12" cy="12" r="8.2" fill="currentColor" fill-opacity=".09"/><path d="M12 6.5v5.7l3.6 2.2M8.5 2.8h7"/><path d="M19.4 5.7l1.4-1.4"/>',
objectives:'<path d="M5 21V4.5c4-4 9 3.5 14-.5v10c-5 4-10-3.5-14 .5"/><path d="M9 8.5l2 2 4-4"/>',
crafting:'<path d="M3.5 7.2L12 3l8.5 4.2v10L12 22l-8.5-4.8z" fill="currentColor" fill-opacity=".09"/><path d="M3.5 7.2L12 12l8.5-4.8M12 12v10M8 5l8.5 4.7M7.5 10v4"/>',
alerts:'<path d="M6 15.8l1.2-2.9V9.5a4.8 4.8 0 019.6 0v3.4l1.2 2.9H6z" fill="currentColor" fill-opacity=".1"/><path d="M9.7 19a2.5 2.5 0 004.6 0M12 2v1M3 5l1.5 1.5M21 5l-1.5 1.5"/>',
counters:'<ellipse cx="9" cy="7" rx="6" ry="3" fill="currentColor" fill-opacity=".1"/><path d="M3 7v4c0 1.7 2.7 3 6 3M3 11v4c0 1.7 2.7 3 6 3M15 7v3"/><ellipse cx="15" cy="13" rx="6" ry="3"/><path d="M9 13v4c0 1.7 2.7 3 6 3s6-1.3 6-3v-4"/>',
fps:'<rect x="3" y="4" width="18" height="13" rx="2" fill="currentColor" fill-opacity=".07"/><path d="M7 12l3-4 3 3 4-5M8 21h8m-4-4v4"/>',
coordinates:'<path d="M5 17c0-4 3-7 7-7h6M6 5h1m10 14h1M12 3v4M3 12h4m10 0h4M12 17v4"/><circle cx="12" cy="12" r="3" fill="currentColor" fill-opacity=".1"/>',
inventory:'<path d="M4 7h16v14H4zM3 3h18v4H3z" fill="currentColor" fill-opacity=".08"/><path d="M9 11h6M7 16h10"/>',
playerstatus:'<path d="M20.5 5.5a5 5 0 00-8.5 1 5 5 0 00-8.5-1C.5 10 6 16 12 21c6-5 11.5-11 8.5-15.5z" fill="currentColor" fill-opacity=".12"/><path d="M5 12h4l2-4 3 8 2-4h3"/>',
nameplates:'<path d="M3 5h10l8 8-8 8L3 11z" fill="currentColor" fill-opacity=".1"/><circle cx="7" cy="9" r="1.4"/><path d="M11 9l6 6m-8-3l5 5"/>',
studio:'<path d="M3 4c7-1 14 2 18 11l-4 2C13 9 9 7 3 8V4z" fill="currentColor" fill-opacity=".1"/><path d="M12 9L4 21l-2-2L12 9M16 3l1-2m3 6l2-1"/>',
textures:'<path d="M12 2l9 5v10l-9 5-9-5V7z" fill="currentColor" fill-opacity=".08"/><path d="M3 7l9 5 9-5m-9 5v10M7 5l9 5m-9 0v9m9-9v9M3 12l9 5 9-5"/>',
cosmetics:'<path d="M8 7L3 9v5l3 1v7h12v-7l3-1V9l-5-2a4 4 0 01-8 0z" fill="currentColor" fill-opacity=".1"/><path d="M8 7a4 4 0 018 0M10 17h4"/>',
rarity:'<path d="M8 6h8l4 6-8 9-8-9z" fill="currentColor" fill-opacity=".12"/><path d="M4 12h16M8 6l4 15 4-15M2 7V3h4m12 0h4v4"/>',
overlay:'<path d="M12 5l7 4v8l-7 4-7-4V9z" fill="currentColor" fill-opacity=".08"/><path d="M5 9l7 4 7-4m-7 4v8M2 8V2h6m8 0h6v6"/>',
crosshair:'<circle cx="12" cy="12" r="6" fill="currentColor" fill-opacity=".08"/><path d="M12 1v6m0 10v6M1 12h6m10 0h6"/><circle cx="12" cy="12" r="1" fill="currentColor" stroke="none"/>',
zoom:'<circle cx="10.5" cy="10.5" r="7" fill="currentColor" fill-opacity=".1"/><path d="M16 16l5 5M7 10.5h7m-3.5-3.5v7"/>',
chat:'<path d="M3 4h18v13H9l-6 4V4z" fill="currentColor" fill-opacity=".1"/><path d="M7 9h10m-10 4h6"/>',
inventoryStyle:'<rect x="4" y="6" width="16" height="16" rx="3" fill="currentColor" fill-opacity=".09"/><path d="M8 6V5a4 4 0 018 0v1M4 12h16m-10 0v3h4v-3"/>',
hotbar:'<rect x="1.5" y="8" width="21" height="10" rx="2" fill="currentColor" fill-opacity=".07"/><path d="M7 8v10m5-10v10m5-10v10M3 5h7"/>',
tab:'<rect x="3" y="3" width="18" height="18" rx="3" fill="currentColor" fill-opacity=".08"/><path d="M8 8h9M8 12h9M8 16h6M6 8h0m0 4h0m0 4h0"/>',
servermenus:'<rect x="3" y="3" width="18" height="18" rx="2" fill="currentColor" fill-opacity=".07"/><path d="M3 8h18M9 8v13m4-9h4m-4 5h4"/>',
frontmenus:'<path d="M3 10l9-8 9 8v11H3z" fill="currentColor" fill-opacity=".08"/><path d="M9 21v-8h6v8M6 6V3h3"/>',
wheel:'<circle cx="12" cy="12" r="9" fill="currentColor" fill-opacity=".08"/><circle cx="12" cy="12" r="2.5"/><path d="M12 3v6.5m0 5V21M3 12h6.5m5 0H21M5.6 5.6l4.6 4.6m3.6 3.6l4.6 4.6"/>',
angles:'<circle cx="12" cy="12" r="9"/><path d="M15.5 8.5l-2 5-5 2 2-5z" fill="currentColor" fill-opacity=".18"/><path d="M12 1v3m0 16v3M1 12h3m16 0h3"/>',
auto:'<path d="M5 5h5m4 0h5M5 5v5m14-5v5M5 19h5m4 0h5M5 19v-5m14 5v-5"/><path d="M10 8l6 4-6 4z" fill="currentColor" fill-opacity=".2"/>'};return '<svg viewBox="0 0 24 24" aria-hidden="true">'+(paths[id]||'<path d="M8 3h8v5h5v8h-5v5H8v-5H3V8h5z" fill="currentColor" fill-opacity=".1"/>')+'</svg>'}
function contentScroller(){
    return document.querySelector('.directory-results,.vector-settings-scroll')||document.querySelector('.scroll');
}
function pageKey(m){return m?[m.kind,m.title,m.directoryId||'',m.module&&m.module.id||'',m.module&&m.module.view||''].join('|'):''}
function shape(m){function rows(list){return (list||[]).map(function(r){return {id:r.id,label:r.label,help:r.help,type:r.type,min:r.min,max:r.max,step:r.step,suffix:r.suffix,disabled:r.disabled,default:r.default,precise:r.precise}})}return JSON.stringify({kind:m.kind,title:m.title,subtitle:m.subtitle,previewType:m.preview&&m.preview.type,module:m.module,section:m.section,navigation:m.navigation,footer:m.footer,rows:rows(m.rows),sections:(m.sections||[]).map(function(s){return {id:s.id,title:s.title,rows:rows(s.rows)}})})}
function patchSettings(old,model){if(!old||model.kind!=='settings'||pageKey(old)!==pageKey(model)||shape(old)!==shape(model))return false;var index={},rowIndex={};document.querySelectorAll('[data-field],[data-action]').forEach(function(n){var id=n.dataset.field||n.dataset.action;(index[id]||(index[id]=[])).push(n)});document.querySelectorAll('[data-setting-row]').forEach(function(n){rowIndex[n.dataset.settingRow]=n});(model.sections?model.sections.reduce(function(all,s){return all.concat(s.rows)},[]):model.rows||[]).forEach(function(r){(index[r.id]||[]).forEach(function(n){if(r.type==='toggle'){n.classList.toggle('on',r.checked);n.setAttribute('aria-checked',r.checked)}else if(r.type==='slider'){if(n!==document.activeElement){n.value=r.value;n.style.setProperty('--fill',(r.value-r.min)/(r.max-r.min)*100+'%');setSliderValue(n,r.value,r.suffix)}}else if(r.type==='field'){if(n!==document.activeElement)n.value=r.value}else if(r.type==='action')n.textContent=r.value||'Ouvrir'});if(r.type==='info'){var row=rowIndex[r.id],v=row&&row.querySelector('.value');if(v)v.textContent=r.value}});var status=document.querySelector('.status');if(status)status.textContent=model.status||'';return true}
var renderedModuleFilter='';
function moduleShape(m){return JSON.stringify({navigation:m.navigation,query:m.query,layout:m.layout,surface:m.surface,cards:(m.cards||[]).map(function(c){var copy={};Object.keys(c).forEach(function(k){if(k!=='checked'&&k!=='selected')copy[k]=c[k]});return copy})})}
function patchModules(old,m){if(!old||m.kind!=='modules'||old.kind!==m.kind||m.layout==='INSPECTOR'||moduleFilter!=='all'||renderedModuleFilter!==moduleFilter||moduleShape(old)!==moduleShape(m))return false;var nodes={};document.querySelectorAll('.module-card').forEach(function(n){var sw=n.querySelector('[role=switch][data-action], .switch');if(sw)nodes[sw.dataset.action]=n});(m.cards||[]).forEach(function(c){var n=nodes['toggle:'+c.id];if(!n)return;n.classList.toggle('is-on',c.checked);n.classList.toggle('is-off',!c.checked);var sw=n.querySelector('[role=switch][data-action], .switch');sw.classList.toggle('on',c.checked);sw.setAttribute('aria-checked',c.checked);if(sw.classList.contains('tile-identity'))sw.title=(c.disabled?'Indisponible':c.checked?'Activé':'Désactivé')+' · '+c.label;var state=n.querySelector('.module-state');if(state&&!c.disabled)state.textContent=c.checked?'Activé':(n.classList.contains('index-row')?'Inactif':'Désactivé')});var heading=document.querySelector('.module-heading p');if(heading)heading.textContent=activeCount(m);return true}

var draggingControl=null,pendingModel=null;
function applyChrome(model){
    document.body.className='theme-'+(model.theme||'VECTOR')+' '+(model.light?'light ':'')+(model.contrast?'high-contrast ':'')+(!model.motion?'no-motion ':'')+'layout-'+(model.layout||'STANDARD')+' surface-'+(model.surface||'FILLED')+' page-'+model.kind;
    document.body.classList.toggle('game-transitions',!!model.gameTransitions);
    var style=document.body.style;
    style.setProperty('--route-duration',(model.motion?(model.switchMillis||150):0)+'ms');
    style.setProperty('--control-duration',(model.controlMillis==null?120:model.controlMillis)+'ms');
    var colors={'--accent':model.accent,'--text':model.ink,'--muted':model.muted,'--line':model.line,'--canvas':model.background,'--panel':model.panel,'--raised':model.raised};
    Object.keys(colors).forEach(function(key){if(colors[key])style.setProperty(key,colors[key]);else style.removeProperty(key)});
    var opacity=Math.max(0,Math.min(1,model.opacity==null?1:model.opacity));
    style.setProperty('--pane',(model.panel||'#212a2c')+Math.round(opacity*255).toString(16).padStart(2,'0'));
    if(model.radius!=null)style.setProperty('--radius',model.radius+'px');
    var flat=['hudeditor','inventoryeditor','wheel'].indexOf(model.kind)>=0;
    var bg=model.background||'#171e20',dim=model.dim==null?.65:Math.max(0,Math.min(1,model.dim));
    var entry = model.kind==='home'||model.kind==='pause';
    style.background = flat ? 'transparent' : bg+Math.round(dim*(entry?.48:.76)*255).toString(16).padStart(2,'0');
    if(model.accent){
        var rgb=[1,3,5].map(function(k){var n=parseInt(model.accent.slice(k,k+2),16)/255;return n<=.04045?n/12.92:Math.pow((n+.055)/1.055,2.4)});
        var luminance=.2126*rgb[0]+.7152*rgb[1]+.0722*rgb[2];
        style.setProperty('--on-accent',luminance>.25?'#102017':'#ffffff');
    }
    if(model.brand)document.title=model.title?model.title+' · '+model.brand:model.brand;
}
function nodeKey(n){if(n.nodeType!==1)return '';return n.id?'id:'+n.id:n.hasAttribute('data-number')?'number:'+n.getAttribute('data-number'):n.hasAttribute('data-field')?'field:'+n.getAttribute('data-field'):n.hasAttribute('data-action')?'action:'+n.getAttribute('data-action'):n.hasAttribute('data-icon')?'icon:'+n.getAttribute('data-icon'):''}
function morph(target,source){if(target.nodeType!==source.nodeType||target.nodeName!==source.nodeName){var replacement=source.cloneNode(true);target.replaceWith(replacement);return replacement}if(target.nodeType===3){if(target.nodeValue!==source.nodeValue)target.nodeValue=source.nodeValue;return target}if(target.nodeType!==1)return target;Array.from(target.attributes).forEach(function(a){if(!(target.tagName==='DETAILS'&&(a.name==='open'||a.name==='data-before-search'))&&!source.hasAttribute(a.name))target.removeAttribute(a.name)});Array.from(source.attributes).forEach(function(a){if(!(target.tagName==='DETAILS'&&(a.name==='open'||a.name==='data-before-search'))&&target.getAttribute(a.name)!==a.value)target.setAttribute(a.name,a.value)});if(target.tagName==='INPUT'&&target!==document.activeElement&&target.value!==source.value)target.value=source.value;var keyed={};Array.from(target.childNodes).forEach(function(n){var key=nodeKey(n);if(key)keyed[key]=n});var cursor=target.firstChild;Array.from(source.childNodes).forEach(function(n){var key=nodeKey(n),existing=key?keyed[key]:cursor;if(existing&&nodeKey(existing)!==key)existing=null;if(!existing){existing=n.cloneNode(true);target.insertBefore(existing,cursor)}else{if(existing!==cursor)target.insertBefore(existing,cursor);existing=morph(existing,n)}cursor=existing.nextSibling});while(cursor){var next=cursor.nextSibling;target.removeChild(cursor);cursor=next}return target}
function patchColour(old,model){if(!old||old.kind!=="colour"||model.kind!=="colour"||pageKey(old)!==pageKey(model))return false;var square=document.querySelector("[data-sv]"),hue=document.querySelector("[data-colour=hue]"),hex=document.querySelector("[data-colour=hex]"),swatch=document.querySelector(".colour-swatch");square.style.setProperty("--hue",model.hue*360);if(!colourDragging){square.querySelector("b").style.left=model.saturation*100+"%";square.querySelector("b").style.top=(1-model.brightness)*100+"%"}if(hue!==document.activeElement)hue.value=model.hue;if(hex!==document.activeElement)hex.value="#"+model.hex;swatch.style.background="#"+model.hex;return true}
window.updatePage=function(model){if(model.kind==='clicker'){var ckSame=current&&current.kind==='clicker'&&document.querySelector('.clicker-game');if(!ckSame||!current||current.accent!==model.accent||current.light!==model.light||current.motion!==model.motion||current.contrast!==model.contrast||current.panel!==model.panel||current.opacity!==model.opacity||current.radius!==model.radius)applyChrome(model);current=model;signature=JSON.stringify(model);if(!ckSame){document.getElementById('root').innerHTML=window.renderClicker(model);window.uiUpdates=(window.uiUpdates||0)+1}window.updateClicker(model);return;}var text=JSON.stringify(model);if(text===signature)return;var samePage=pageKey(current)===pageKey(model);if(!samePage){rememberDirectory();if(model.kind==='modules'){var saved=directoryReturn&&directoryReturn.id===model.directoryId?directoryReturn:null;moduleFilter=saved?saved.filter:'all';inspectedId=saved?saved.inspected:''}settingsQuery='';pendingModel=null;draggingControl=null;colourDragging=false}applyChrome(model);if(samePage)updateSettingsPreview(model);if(patchColour(current,model)){signature=text;current=model;return}if(draggingControl&&samePage){pendingModel=model;patchSettings(current,model);return}signature=text;if(patchModules(current,model)){current=model;return}if(patchSettings(current,model)){current=model;return}var root=document.getElementById('root'),old=current,focus=document.activeElement,key=samePage&&focus&&(focus.getAttribute('data-field')||(focus.id==='search'?'search':null)),start=focus&&focus.selectionStart,end=focus&&focus.selectionEnd,scroll=contentScroller(),position=scroll?scroll.scrollTop:0,rail=document.querySelector('.rail'),railTop=rail?rail.scrollTop:0;current=model;var template=document.createElement('div');template.id='root';template.innerHTML=render(model);window.uiUpdates=(window.uiUpdates||0)+1;if(samePage)morph(root,template);else root.innerHTML=template.innerHTML;if(model.kind==='settings')filterSettings(settingsQuery);if(samePage){var settingsSearch=document.getElementById('settings-search');if(settingsSearch)filterSettings(settingsQuery);var enter=root.querySelector('.enter');if(enter)enter.classList.remove('enter');scroll=contentScroller();if(scroll)scroll.scrollTop=old.section!==model.section&&!model.module?0:position;rail=document.querySelector('.rail');if(rail)rail.scrollTop=railTop}if(old&&!samePage&&model.motion){var stage=root.querySelector('.content,.home-stage');if(stage){stage.classList.remove('page-arrive');void stage.offsetWidth;stage.classList.add('page-arrive')}}if(!samePage){var initialScroll=root.querySelector('.scroll');if(initialScroll)initialScroll.scrollTop=0;restoreDirectory(model)}if(key){var replacement=key==='search'?document.getElementById('search'):Array.prototype.find.call(document.querySelectorAll('[data-field]'),function(n){return n.getAttribute('data-field')===key});if(replacement){if(document.activeElement!==replacement)replacement.focus({preventScroll:true});if(replacement.type==='text'){replacement.value=focus.value;try{replacement.setSelectionRange(start,end)}catch(e){}}}}};
document.addEventListener('mousedown',function(e){if(e.button===0){var n=e.target.closest('input[type=range],[data-sv]');if(n)draggingControl=n}});function finishControlDrag(){draggingControl=null;colourDragging=false;if(pendingModel){var m=pendingModel;pendingModel=null;signature='';window.updatePage(m)}}document.addEventListener('mouseup',finishControlDrag);window.addEventListener('blur',finishControlDrag);document.addEventListener('click',function(e){var moduleTab=e.target.closest('[data-module-filter]');if(moduleTab){moduleFilter=moduleTab.getAttribute('data-module-filter');signature='';window.updatePage(current);return}var filter=e.target.closest('[data-filter]');if(filter){favorites=filter.dataset.filter==='favorites';signature='';window.updatePage(current);return}var b=e.target.closest('[data-action]');if(b&&!b.disabled){if(b.dataset.action.indexOf('inspect:')===0){inspectedId=b.dataset.action.slice(8);signature='';window.updatePage(current);return}if(current.kind==='settings'&&b.dataset.action.indexOf('group:')===0){settingsQuery='';var settingsSearch=document.getElementById('settings-search');if(settingsSearch){settingsSearch.value='';filterSettings('')}}send(b.dataset.action,'');return}var card=e.target.closest('.module-card');if(card&&!card.classList.contains('index-row')){var open=card.querySelector('.module-open');if(open&&!open.disabled)open.click();return}var row=e.target.closest('[data-select]');if(row)send('select:'+row.dataset.select,'')});
document.addEventListener('keydown',function(e){var b=e.target.closest&&e.target.closest('button[data-action],[role=button][data-action]');if(b&&b.tagName!=='BUTTON'&&!b.disabled&&(e.keyCode===13||e.keyCode===32)){e.preventDefault();b.click()}});
document.addEventListener('input',function(e){var field=e.target;if(field.disabled)return;if(field.dataset.number){var number=Number(field.value.replace(',','.')),valid=field.value.trim()!==''&&isFinite(number)&&number>=Number(field.dataset.min)&&number<=Number(field.dataset.max);field.setAttribute('aria-invalid',!valid);if(valid)send(field.dataset.number,number);return}if(field.id==='settings-search'){settingsQuery=field.value;filterSettings(settingsQuery);return}if(field.id==='search'){if(current.kind!=='servers')send('search',field.value);else{localQuery=field.value;signature='';window.updatePage(current)}return}var colourKey=field.getAttribute('data-colour');if(colourKey){send(colourKey,field.value);return}var key=field.getAttribute('data-field');if(!key)return;if(key==='quantity'){send('quantity',field.value);return}if(field.type==='range'){var percent=(+field.value-field.min)/(field.max-field.min)*100;field.style.setProperty('--fill',percent+'%');setSliderValue(field,field.value,field.dataset.suffix)}send(key,field.value)});
window.iconBoxes=function(){var boxes=[];document.querySelectorAll('[data-icon]').forEach(function(n){var r=n.getBoundingClientRect(),parent=n.closest('.entry-list')||n.closest('.scroll')||n.closest('.workspace'),p=(parent||document.body).getBoundingClientRect();if(r.top>=p.top&&r.bottom<=p.bottom)boxes.push({id:n.dataset.icon,x:r.left,y:r.top,size:r.width})});document.querySelectorAll('[data-native-glyph]').forEach(function(n){var r=n.getBoundingClientRect(),p=n.closest('.scroll');if(!p||r.top>=p.getBoundingClientRect().top&&r.bottom<=p.getBoundingClientRect().bottom)boxes.push({glyph:n.dataset.nativeGlyph,x:r.left,y:r.top,size:r.width})});return JSON.stringify(boxes)};
var colourDragging=false;function pickColour(e){var square=document.querySelector('[data-sv]');if(!square)return;var r=square.getBoundingClientRect(),s=Math.max(0,Math.min(1,(e.clientX-r.left)/r.width)),b=1-Math.max(0,Math.min(1,(e.clientY-r.top)/r.height));send('saturation',s);send('brightness',b);if(!square||!colourDragging)return;square.querySelector('b').style.left=s*100+'%';square.querySelector('b').style.top=(1-b)*100+'%'}document.addEventListener('mousedown',function(e){if(e.button===0&&e.target.closest('[data-sv]')){colourDragging=true;pickColour(e);e.preventDefault()}});document.addEventListener('mousemove',function(e){if(colourDragging)pickColour(e)});document.addEventListener('mouseup',function(){colourDragging=false});
window.escapePage=function(){if(current&&current.kind==='clicker'&&window.escapeClicker&&window.escapeClicker())return true;var input=document.activeElement;if(input&&(input.id==='search'||input.id==='settings-search')&&input.value){input.value='';input.dispatchEvent(new Event('input',{bubbles:true}));return true}if(input&&input.tagName==='INPUT'){input.blur();return true}return false};window.pasteText=function(text){var input=document.activeElement;if(!input||input.tagName!=='INPUT'||input.type!=='text')return;var start=input.selectionStart,end=input.selectionEnd,max=input.maxLength>=0?input.maxLength:1024,value=input.value.slice(0,start)+text+input.value.slice(end);input.value=value.slice(0,max);input.setSelectionRange(Math.min(start+text.length,input.value.length),Math.min(start+text.length,input.value.length));input.dispatchEvent(new Event('input',{bubbles:true}))};window.selectedText=function(cut){var input=document.activeElement;if(!input||input.tagName!=='INPUT'||input.type!=='text')return String(window.getSelection()||'');var start=input.selectionStart,end=input.selectionEnd,text=input.value.slice(start,end);if(cut){input.value=input.value.slice(0,start)+input.value.slice(end);input.setSelectionRange(start,start);input.dispatchEvent(new Event('input',{bubbles:true}))}return text};

window.surfaceBoxes=function(){return JSON.stringify(Array.from(document.querySelectorAll('[data-surface]')).map(function(n){var r=n.getBoundingClientRect();return {id:n.dataset.surface,x:r.left,y:r.top,w:r.width,h:r.height}}))};

window.controlBoxes=function(){return JSON.stringify(Array.from(document.querySelectorAll('[data-web-control]')).map(function(n){var r=n.getBoundingClientRect();return {x:r.left,y:r.top,w:r.width,h:r.height}}))};

document.addEventListener('keydown',function(event){
    if(event.key!=='/'||event.altKey||event.ctrlKey||event.metaKey||!current||current.kind==='clicker')return;
    if(event.target.closest&&event.target.closest('input,textarea,select,[contenteditable=true]'))return;
    var input=document.getElementById('settings-search')||document.getElementById('search');
    if(input){event.preventDefault();input.focus();input.select()}
});
