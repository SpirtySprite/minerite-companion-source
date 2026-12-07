const palette=['#694128','#9d6032','#c88c40','#e9b95b','#ffdc83','#fff0b9','#c8a78b','#ead1b2','#f7e6c9','#fff1d6','#fffbea','#ffffff','#d9ac69','#8f5d40','#d3e6df','#f6ffff'];
const canvas=document.createElement('canvas');canvas.width=canvas.height=256;const ctx=canvas.getContext('2d');
for(let i=0;i<16;i++){const x=i%4*64,y=Math.floor(i/4)*64;ctx.fillStyle=palette[i];ctx.fillRect(x,y,64,64)}
const tex=new Texture({name:'nocturne_feathers.png'}).fromDataURL(canvas.toDataURL());tex.add(false);
const groups={};function group(name,origin,parent){const g=new Group({name,origin});g.addTo(parent?groups[parent]:undefined).init();groups[name]=g;return g}
group('attachment',[0,0,0]);
for(const s of ['l','r']){const sign=s==='l'?1:-1;group('wing_'+s,[sign*2.5,0,0],'attachment');group('forearm_'+s,[sign*10,4,0],'wing_'+s);group('hand_'+s,[sign*15,8,0],'forearm_'+s);group('pendant_'+s,[sign*22,-1,1.5],'hand_'+s)}
const meshes={};function mesh(g){if(meshes[g])return meshes[g];const m=new Mesh({name:'Auréole / '+g,vertices:{},faces:{}});m.addTo(groups[g]).init();meshes[g]=m;return m}
function face(m,keys,tone){const u=(tone%4)*64+32,v=Math.floor(tone/4)*64+32;const uv={};for(let i=1;i<keys.length-1;i++){const tri=[keys[0],keys[i],keys[i+1]],uv={};tri.forEach((k,j)=>uv[k]=[u+6*Math.cos(j*Math.PI*2/3),v+6*Math.sin(j*Math.PI*2/3)]);m.addFaces(new MeshFace(m,{vertices:tri,uv,texture:tex.uuid}))}}
function tube(g,points,radii,tone=3,sides=8){if(points.length>=4){const path=new THREE.CatmullRomCurve3(points.map(p=>new THREE.Vector3(...p)));const rr=radii.slice(),nn=points.length;points=path.getPoints(Math.min(128,(nn-1)*4)).map(p=>p.toArray());radii=points.map((_,j)=>{const f=j/(points.length-1)*(nn-1),i=Math.floor(f);return(rr[i]??rr[0])*(1-(f-i))+(rr[Math.min(nn-1,i+1)]??rr[0])*(f-i)})}const m=mesh(g),rings=[];for(let j=0;j<points.length;j++){const p=points[j],a=points[Math.max(0,j-1)],b=points[Math.min(points.length-1,j+1)],d=new THREE.Vector3(b[0]-a[0],b[1]-a[1],b[2]-a[2]).normalize();const u=new THREE.Vector3(-d.y,d.x,0).normalize();if(u.length()<.1)u.set(1,0,0);const v=new THREE.Vector3().crossVectors(d,u).normalize(),r=radii[j]??radii[0];const ring=[];for(let k=0;k<sides;k++){const t=k*Math.PI*2/sides;ring.push(m.addVertices([p[0]+r*(u.x*Math.cos(t)+v.x*Math.sin(t)),p[1]+r*(u.y*Math.cos(t)+v.y*Math.sin(t)),p[2]+r*(u.z*Math.cos(t)+v.z*Math.sin(t))])[0])}rings.push(ring)}
face(m,[...rings[0]].reverse(),tone-1);for(let j=1;j<rings.length;j++)for(let k=0;k<sides;k++)face(m,[rings[j-1][k],rings[j-1][(k+1)%sides],rings[j][(k+1)%sides],rings[j][k]],Math.max(0,tone+(k===1||k===2?1:k>=5?-1:0)));face(m,rings[rings.length-1],tone)}
function leaf(g,root,tip,width,sign=1,bend=.6){const m=mesh(g),d=tip.map((v,i)=>v-root[i]),len=Math.hypot(d[0],d[1]),n=[-d[1]/len,d[0]/len,0],rings=[],steps=[0,.13,.34,.58,.78,.91,1],w=[.05,.70,1,.94,.63,.30,.008];
for(let j=0;j<steps.length;j++){const t=steps[j],c=root.map((v,i)=>v+d[i]*t);c[0]+=sign*bend*Math.sin(t*Math.PI);c[2]+=Math.sin(t*Math.PI)*.5;const ww=width*w[j],th=.10+.22*Math.sin(t*Math.PI);const points=[[c[0]+n[0]*ww,c[1]+n[1]*ww,c[2]],[c[0]+n[0]*ww*.36,c[1]+n[1]*ww*.36,c[2]-.20],[c[0],c[1],c[2]-.38-th],[c[0]-n[0]*ww*.66,c[1]-n[1]*ww*.66,c[2]-.16],[c[0]-n[0]*ww,c[1]-n[1]*ww,c[2]],[c[0],c[1],c[2]+th]];
rings.push(points.map(p=>m.addVertices(p)[0]));}
face(m,[...rings[0]].reverse(),6);for(let j=1;j<rings.length;j++)for(let k=0;k<6;k++){const tone=j===1?7:[9,10,10,9,8,9][k];face(m,[rings[j-1][k],rings[j-1][(k+1)%6],rings[j][(k+1)%6],rings[j][k]],tone)}face(m,rings.at(-1),10);
const ridge=[0,.24,.55,.82,.98].map(t=>[root[0]+d[0]*t+sign*bend*Math.sin(t*Math.PI),root[1]+d[1]*t,root[2]+d[2]*t-.49+Math.sin(t*Math.PI)*.23]);tube(g,ridge,[.045,.085,.07,.035,.004],9,5);
}
function orb(g,c,r,tone=10){const m=mesh(g),rings=[];for(let j=0;j<=8;j++){const lat=Math.PI*j/8;const ring=[];for(let k=0;k<12;k++){const a=k*Math.PI/6;ring.push(m.addVertices([c[0]+r*Math.sin(lat)*Math.cos(a),c[1]+r*Math.cos(lat),c[2]+r*.65*Math.sin(lat)*Math.sin(a)])[0])}rings.push(ring)}for(let j=1;j<rings.length;j++)for(let k=0;k<12;k++)face(m,[rings[j-1][k],rings[j-1][(k+1)%12],rings[j][(k+1)%12],rings[j][k]],Math.min(15,tone+(j<4?1:0)))}
for(const side of ['l','r']){
const s=side==='l'?1:-1,wing='wing_'+side,arm='forearm_'+side,hand='hand_'+side,pendant='pendant_'+side;
let ornament=false;const p=(x,y,z=0)=>[s*x,y,z+(ornament?4.8:0)];
const feathers=[
[arm,[7.7,3,1],[23.8,22,1],2.3],
[hand,[10.1,4.3,1.4],[25.6,16.4,2.2],2.2],
[hand,[11.5,3.5,2.2],[26.0,10.8,2.6],2.2],
[hand,[11.2,1,2],[24.3,5.0,2.7],2.3],
[arm,[10,-1,2],[23,-.3,2.6],2.2],
[arm,[9.3,-3.6,2],[21.4,-5.2,2.6],2.2],
[wing,[8,-5.3,2.2],[18,-9.5,2.2],2.2],
[wing,[7.5,-6.6,2.2],[14.7,-13.5,2.1],1.65],
[wing,[6.2,-6.1,1.5],[10.7,-17.7,2.2],1.6]
];for(const[g,r,t,w]of feathers)leaf(g,p(...r),p(...t),w,s,.65);
ornament=true;tube(wing,[p(2.5,-.5),p(4,1.3),p(6,3.4),p(8.5,5.7),p(11.4,6),p(13.4,4),p(13.9,1),p(12.8,-2.6),p(10.4,-5.7),p(8.8,-8),p(8.1,-12.1),p(9.5,-16.8)],[.42,.52,.64,.70,.65,.56,.52,.51,.54,.67,.57,.03],3,10);
tube(wing,[p(4.3,.4,-.55),p(7.1,2.7,-.55),p(9.4,3.8,-.55),p(11.6,2.5,-.55),p(12.2,-.2,-.55),p(10.6,-3.4,-.55),p(8.2,-5.3,-.55),p(6.8,-7.2,-.55),p(7.2,-10.8,-.55)],[.20,.24,.30,.32,.29,.30,.26,.23,.01],4,8);
const center=p(9,-1.1,-.7),ring=[];for(let j=0;j<=48;j++){const a=j*Math.PI/24;ring.push(p(9+Math.cos(a)*2.7,-1.1+Math.sin(a)*3,-.70))}tube(wing,ring,[.37],3,8);
const inner=[];for(let j=0;j<=48;j++){const a=j*Math.PI/24;inner.push(p(9+Math.cos(a)*2.15,-1.1+Math.sin(a)*2.45,-.83))}tube(wing,inner,[.12],5,6);
orb(wing,p(9,-1.1,-.9),1.7,9);orb(wing,p(8.5,-.45,-1.8),.34,14);
for(let j=0;j<8;j++){const a=j*Math.PI/4;orb(wing,p(9+Math.cos(a)*2.7,-1.1+Math.sin(a)*3,-.9),.21,5)}
tube(arm,[p(10.7,5.4,-.25),p(11.4,8.0,-.3),p(10.1,10.3,-.3),p(8.2,11.0,-.3),p(7.4,9.8,-.3),p(8.2,8.9,-.3),p(9.1,9.7,-.3)],[.43,.47,.41,.36,.30,.23,.015],3,8);
tube(wing,[p(8.4,-5.3,-.6),p(6.9,-6.4,-.6),p(7.5,-8.5,-.6),p(9.0,-8.7,-.6),p(9.8,-7.4,-.6),p(8.7,-6.6,-.6)],[.22,.27,.29,.28,.22,.01],3,8);
ornament=false;leaf(arm,p(11,4.1,.1),p(16.4,12.3,.1),.82,s,.4);
leaf(wing,p(6.8,-6.6,.4),p(4.8,-12.0,.8),.86,s,-.6);
for(let j=0;j<3;j++){const x=20.7-j*3.8,y=j===0?0:j===1?-4.3:-8.1;const path=[];for(let k=0;k<=8;k++)path.push(p(x+Math.sin(k*Math.PI/4)*.08,y-k*.65,1.5));tube(pendant,path,[.055],3,5);for(let k=1;k<=3;k++)orb(pendant,p(x,y-k*1.2,1.5),.10,4);leaf(pendant,p(x,y-5.2,1.5),p(x,y-7.5,1.5),.48,s,0);orb(pendant,p(x,y-6.2,1.1),.22,10);}
}
tube('attachment',[[0,-5.5,0],[0,0,0],[0,2.4,0]],[.10,.33,.02],3,8);
for(const m of Mesh.all){const keys=Object.keys(m.vertices),adj=new Map(keys.map(k=>[k,new Set()]));for(const f of Object.values(m.faces))for(const a of f.vertices)for(const b of f.vertices)adj.get(a).add(b);const seen=new Set();for(const key of keys){if(seen.has(key))continue;const stack=[key],part=new Set();seen.add(key);while(stack.length){const k=stack.pop();part.add(k);for(const n of adj.get(k))if(!seen.has(n)){seen.add(n);stack.push(n)}}const faces=Object.values(m.faces).filter(f=>part.has(f.vertices[0]));let volume=0;for(const f of faces){const [a,b,c]=f.vertices.map(k=>new THREE.Vector3(...m.vertices[k]));volume+=a.dot(new THREE.Vector3().crossVectors(b,c))}if(volume<0)for(const f of faces)f.invert();}}Canvas.updateAll();Project.name='Auréole';return JSON.stringify({meshes:Mesh.all.length,vertices:Mesh.all.reduce((s,m)=>s+Object.keys(m.vertices).length,0),faces:Mesh.all.reduce((s,m)=>s+Object.keys(m.faces).length,0),bones:Group.all.length});
