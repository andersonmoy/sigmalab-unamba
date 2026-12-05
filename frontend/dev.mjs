import {spawn} from 'node:child_process';
// Adapter for preview hosts that pass Vite's strictPort flag to every framework.
const args=process.argv.slice(2).filter(x=>x!=='--strictPort');
const child=spawn(process.execPath,['node_modules/@angular/cli/bin/ng.js','serve','--proxy-config','proxy.conf.json',...args],{stdio:'inherit'});
for(const sig of ['SIGTERM','SIGINT'])process.on(sig,()=>child.kill(sig));
child.on('exit',code=>process.exit(code??1));
