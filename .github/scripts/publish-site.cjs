const fs=require('node:fs');
const path=require('node:path');
const crypto=require('node:crypto');
const site=process.argv[2];
if(!site||!fs.existsSync(path.join(site,'.git')))throw Error('Expected checked-out public repository');
fs.mkdirSync(path.join(site,'docs'),{recursive:true});
fs.cpSync('docs',path.join(site,'docs'),{recursive:true,filter:file=>path.basename(file)!=='module-policy.json'});
fs.mkdirSync(path.join(site,'docs/addons'),{recursive:true});
const addonCatalogue=JSON.parse(fs.readFileSync('build/generated/addon-resources/assets/kiru/addons/catalogue.json'));
const catalogueFile=path.join(site,'docs/addon-catalogue.json');
if(fs.existsSync(catalogueFile)){
 const existing=JSON.parse(fs.readFileSync(catalogueFile));
 for(const entry of existing.addons||[]){
  const same=addonCatalogue.addons.find(row=>row.manifest.id===entry.manifest.id&&row.manifest.version===entry.manifest.version);
  if(same&&same.sha256!==entry.sha256)throw Error('An approved add-on version cannot be replaced: '+entry.manifest.id+' '+entry.manifest.version);
  if(!same)addonCatalogue.addons.push(entry);
 }
 addonCatalogue.revoked=existing.revoked||{};
}
fs.writeFileSync(catalogueFile,JSON.stringify(addonCatalogue,null,2)+'\n');
for(const entry of addonCatalogue.addons){const archive=path.join('build/addon-catalogue',path.basename(entry.file));if(fs.existsSync(archive))fs.copyFileSync(archive,path.join(site,'docs',entry.file));}
fs.mkdirSync(path.join(site,'docs/fonts'),{recursive:true});
for(const file of fs.readdirSync('assets/kiru/font'))if(file.endsWith('.ttf'))fs.copyFileSync(path.join('assets/kiru/font',file),path.join(site,'docs/fonts',file));
fs.copyFileSync('assets/kiru/textures/ui/minerite.png',path.join(site,'docs/minerite.png'));
fs.copyFileSync('third-party/noto-sans/OFL.txt',path.join(site,'docs/OFL.txt'));
fs.mkdirSync(path.join(site,'assets/kiru'),{recursive:true});
for(const target of ['docs/patch-notes.json','assets/kiru/patch-notes.json'])fs.copyFileSync('assets/kiru/patch-notes.json',path.join(site,target));
fs.copyFileSync('FEATURES.md',path.join(site,'FEATURES.md'));
const version=JSON.parse(fs.readFileSync('fabric.mod.json')).version;
fs.mkdirSync(path.join(site,'docs/sdk'),{recursive:true});
for(const minecraft of ['26.2','26.3']){
 const folder=path.join(minecraft==='26.2'?'build':'build/26.3','java-sdk');
 for(const suffix of ['.jar','-sources.jar']){
  const filename=`minerite-companion-java-api-${version}+${minecraft}${suffix}`;
  const file=path.join(folder,filename);if(!fs.existsSync(file))throw Error('Missing Java SDK: '+filename);
  fs.copyFileSync(file,path.join(site,'docs/sdk',filename));
 }
}
const javaStarter=`minerite-companion-java-starter-${version}.zip`;
fs.copyFileSync(path.join('build/java-sdk',javaStarter),path.join(site,'docs/sdk',javaStarter));
if(process.env.PUBLISH_RELEASE==='true'){
 fs.mkdirSync(path.join(site,'docs/downloads'),{recursive:true});
 for(const minecraft of ['26.2','26.3']){
  const filename=`minerite-companion-${version}+${minecraft}.jar`;
  const source=path.join(minecraft==='26.2'?'build':'build/26.3','libs',filename);
  if(!fs.existsSync(source))throw Error(`Missing tested artifact ${filename}`);
  fs.copyFileSync(source,path.join(site,'docs/downloads',filename));
 }
 fs.mkdirSync(path.join(site,'release-notes'),{recursive:true});
 fs.copyFileSync('build/release-notes.md',path.join(site,'release-notes',`${version}.md`));
}
const notes=JSON.parse(fs.readFileSync('assets/kiru/patch-notes.json'));
const releases=[];
for(const release of notes.releases){
 for(const minecraft of ['26.2','26.3']){
  const filename=`minerite-companion-${release.version}+${minecraft}.jar`,file=path.join(site,'docs/downloads',filename);
  if(!fs.existsSync(file))continue;
  releases.push({version:release.version,minecraft,channel:release.channel,date:release.date,filename,url:`downloads/${filename}`,size:fs.statSync(file).size,sha256:crypto.createHash('sha256').update(fs.readFileSync(file)).digest('hex')});
 }
}
fs.writeFileSync(path.join(site,'docs/downloads.json'),JSON.stringify({schema:1,releases},null,2)+'\n');
