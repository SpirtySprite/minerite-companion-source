/* Native PNGs are rendered from the same authored SVG definitions used by the UI. */
const fs=require('fs'),path=require('path');
const {chromium}=require(process.argv[2]||'playwright');
(async()=>{
 const identities=JSON.parse(fs.readFileSync('assets/kiru/ui/module-identities.json','utf8'));
 const output='assets/kiru/textures/ui/modules';fs.mkdirSync(output,{recursive:true});
 const browser=await chromium.launch({channel:'msedge',headless:true});
 const page=await browser.newPage({viewport:{width:64,height:64},deviceScaleFactor:1});
 for(const [id,entry]of Object.entries(identities)){
  const svg=`<svg xmlns="http://www.w3.org/2000/svg" width="64" height="64" viewBox="-2 -2 28 28" fill="none" stroke="#${entry.color}" stroke-width="1.65" stroke-linecap="round" stroke-linejoin="round">${entry.path}</svg>`;
  const name=id.toLowerCase();fs.writeFileSync(path.join(output,name+'.svg'),svg+'\n');
  await page.setContent('<style>html,body{margin:0;background:transparent}</style>'+svg);
  await page.screenshot({path:path.join(output,name+'.png'),omitBackground:true});
 }
 await browser.close();console.log('Rendered '+Object.keys(identities).length+' distinct module and HUD icons.');
})().catch(error=>{console.error(error);process.exit(1);});
