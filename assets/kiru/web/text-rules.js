(function(rules,atlas) {
    if (!document.body) return 'wait';
    if (window.vectorRestoreText) window.vectorRestoreText();
    if (!rules.length) return 'ok';
    var css=document.createElement('style');
    css.textContent='@keyframes vectorRGB{0%,100%{color:#ff2e2e}16.67%{color:#ffff2e}33.33%{color:#2eff2e}50%{color:#2effff}66.67%{color:#2e2eff}83.33%{color:#ff2eff}}';
    document.head.appendChild(css);
    var colors='000000 0000aa 00aa00 00aaaa aa0000 aa00aa ffaa00 aaaaaa 555555 5555ff 55ff55 55ffff ff5555 ff55ff ffff55 ffffff'.split(' ');
    function insert(parent,value,row) {
        var badge=atlas && row>0 && value.length, joined=false;
        function tile(index,palette,overlap) {
            var el=document.createElement('span'), s=el.style;
            s.cssText='display:inline-block;width:.875em;height:1em;vertical-align:middle;image-rendering:pixelated;background-repeat:no-repeat;';
            s.marginLeft=(-overlap/8)+'em';
            s.backgroundSize='56em '+atlas.height+'em';
            s.backgroundImage='url(data:image/png;base64,'+atlas.png+')';
            s.backgroundPosition=(-index*.875)+'em '+(-palette)+'em';
            parent.appendChild(el);
            return el;
        }
        if (badge && row===1) tile(atlas.abc.length,1,0);
        var color='',bold=false,italic=false,under=false,strike=false,rgb=false,offset=0,run='';
        function flush() {
            if (!run) return;
            var span=document.createElement('span'), s=span.style;
            if (color) s.color=color;
            if (bold) s.fontWeight='bold';
            if (italic) s.fontStyle='italic';
            if (under || strike) s.textDecoration=(under?'underline ':'')+(strike?'line-through':'');
            if (rgb) s.animation='vectorRGB 3s linear infinite -'+(offset%15)*200+'ms';
            span.textContent=run;
            parent.appendChild(span);
            run='';
        }
        var chars=Array.from(value);
        for(var i=0;i<chars.length;i++) {
            var c=chars[i];
            if ((c==='&'||c==='§') && i+1<chars.length) {
                var code=chars[i+1].toLowerCase();
                if (code===c) i++;
                else if ('0123456789abcdefklmnorz'.indexOf(code)>=0) {
                    flush(); i++;
                    if (code==='z') rgb=true;
                    else if (code==='l') bold=true;
                    else if (code==='o') italic=true;
                    else if (code==='n') under=true;
                    else if (code==='m') strike=true;
                    else if (code!=='k') {
                        rgb=bold=italic=under=strike=false;
                        color=code==='r'?'':'#'+colors[parseInt(code,16)];
                    }
                    continue;
                }
            }
            var index=badge?atlas.abc.indexOf(c):-1;
            if(index>=0 && !rgb && !color){
                flush();
                tile(index,row===1 && offset%3===1?atlas.height-1:row,joined?1:0);
                joined=true;
                offset++;
                continue;
            }
            joined=false;
            run+=c;
            if (rgb) flush();
            offset++;
        }
        flush();
        if (badge && row===1) tile(atlas.abc.length+1,1,0);
    }
    // Replace text nodes only. Never parse the user's text as markup or rewrite action IDs.
    function paint(node) {
        if (!node.parentElement || node.parentElement.closest('input,textarea,script,style,svg,[contenteditable],[data-vector-original]')) return;
        var source=node.data, cursor=0, result=null;
        while(cursor<source.length) {
            var match=null,start=source.length;
            for(var i=0;i<rules.length;i++) {
                var at=source.indexOf(rules[i].find,cursor);
                if (at>=0 && at<start) { match=rules[i]; start=at; }
                if (at===cursor) break;
            }
            if (!match) break;
            if (!result) {
                result=document.createElement('span');
                result.setAttribute('data-vector-original',source);
                result.style.pointerEvents='none';
            }
            result.appendChild(document.createTextNode(source.slice(cursor,start)));
            insert(result,match.replacement,match.look);
            cursor=start+match.find.length;
        }
        if (result) {
            result.appendChild(document.createTextNode(source.slice(cursor)));
            node.parentNode.replaceChild(result,node);
        }
    }
    function visit(root) {
        if (root.nodeType===3) return paint(root);
        if (root.nodeType!==1 || root.hasAttribute('data-vector-original')) return;
        var walk=document.createTreeWalker(root,NodeFilter.SHOW_TEXT), nodes=[];
        while(walk.nextNode()) nodes.push(walk.currentNode);
        nodes.forEach(paint);
    }
    var observer=new MutationObserver(function(records) {
        records.forEach(function(r){
            if(r.type==='characterData') paint(r.target);
            else Array.prototype.forEach.call(r.addedNodes,visit);
        });
    });
    visit(document.body);
    observer.observe(document.body,{subtree:true,childList:true,characterData:true});
    window.vectorRestoreText=function(){
        observer.disconnect();
        document.querySelectorAll('[data-vector-original]').forEach(function(n){
            n.parentNode.replaceChild(document.createTextNode(n.getAttribute('data-vector-original')),n);
        });
        css.remove();
        delete window.vectorRestoreText;
    };
    return 'ok';
})
