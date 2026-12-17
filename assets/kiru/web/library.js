function vectorDirectoryRow(c,searching,inspect){
    var identity=window.vectorIdentities&&window.vectorIdentities[c.id],color=c.customAccent||(identity&&identity.color);
    var id=esc(c.id),label=esc(c.label),off=c.disabled?' disabled':'',accent=color?' style="--module-accent:#'+esc(color)+'"':'';
    if(c.customAccent)accent=' style="--module-accent:#'+esc(c.customAccent)+';--library-icon:#'+esc(c.customAccent)+'"';
    var hint=esc(c.disabled?c.reason:c.showDescription===false?'':c.help);
    function tool(action,name,icon,attributes){
        return '<button data-action="'+action+':'+id+'" title="'+name+'" aria-label="'+name+' · '+label+'" '+(attributes||'')+off+'>'+icon+'</button>';
    }
    var pin='<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linejoin="round" aria-hidden="true"><path class="pin-head" d="m12 2 3.1 6.4 7 1-5.1 5 1.2 7-6.2-3.3-6.2 3.3 1.2-7-5.1-5 7-1z"/></svg>';
    var state=c.disabled?'Indisponible':c.checked?'Activé':'Désactivé';
    var cog='<svg viewBox="0 0 24 24" fill="currentColor"><path fill-rule="evenodd" d="M10 1h4l.7 3 2 .8 2.7-1.6 2.8 3-1.7 2.6.7 1.8 2.8.5v3l-3 .8-.9 1.9 1.4 2.6-2.7 2.4-2.6-1.5-2 .7-.5 3h-3.5l-.7-3-2-.9-2.5 1.4-2.7-2.7 1.5-2.7-.8-2L0 14v-4l3-.6.9-2-1.5-2.5 2.7-2.6L8 4l1.5-.5zM12 8a4.3 4.3 0 1 0 .1 0z"/></svg>';
    if(c.catalogue)state=esc(c.action);
    return '<article class="module-card '+(c.checked?'is-on':'is-off')+' '+esc(c.style||'')+'"'+accent+'>'+
        (c.catalogue?'':tool('pin','Favori',pin,'aria-pressed="'+!!c.favourite+'"'))+
        '<button class="tile-name" data-action="open:'+id+'" title="'+hint+'"'+off+'>'+
        (c.showIcon===false?'':moduleIcon(c.id))+'<span>'+label+'</span></button>'+
        (searching||inspect?'<p>'+hint+'</p>':'')+
        '<div class="tile-options">'+tool('open','Options',c.catalogue?esc(c.detail):'Options')+tool('customize',c.catalogue?'Détails':'Apparence',cog)+'</div>'+
        '<button class="tile-identity" role="switch" aria-checked="'+!!c.checked+'" data-action="toggle:'+id+'" title="'+state+' · '+label+'" aria-label="'+label+'"'+off+'>'+
        '<span class="module-state">'+state+'</span></button></article>';
}
