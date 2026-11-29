// Run with Node 22 and the existing isolated database configuration, not production .env.
const { spawn, spawnSync } = require('node:child_process');
const { resolve } = require('node:path');
const { existsSync, mkdirSync, openSync, closeSync } = require('node:fs');
const net = require('node:net');
const root=resolve(__dirname,'..');
const jar=resolve(root,'target/backend-0.0.1-SNAPSHOT.jar');
const log=resolve(root,'target/spring-isolated.log');
const required=['DB_USER','DB_PASSWORD','JWT_SECRET'];
if (!['localhost','127.0.0.1'].includes(process.env.DB_HOST) || process.env.DB_NAME!=='happy_paws_test' || process.env.DB_SSL==='true' || required.some(k=>!process.env[k]) || !existsSync(jar)) throw Error('Se requiere jar y .env.test local; no se permite RDS.');
const port=Number(process.env.DB_PORT||5432);
if(!Number.isInteger(port)||port<1||port>65535)throw Error('DB_PORT inválido');
const env={...process.env,HP_PORT:'18081',HP_JDBC_URL:`jdbc:postgresql://127.0.0.1:${port}/happy_paws_test?sslmode=disable`,HP_SPRING_CONTRACT:'isolated-java'};
// Remove overrides that could redirect data or binding.
for(const k of Object.keys(env)) if(k.startsWith('SPRING_')||k.startsWith('SERVER_')||['JAVA_TOOL_OPTIONS','JDK_JAVA_OPTIONS','_JAVA_OPTIONS'].includes(k))delete env[k];
function ensureFree(){return new Promise((ok,no)=>{const s=net.createServer();s.once('error',no);s.listen(18081,'127.0.0.1',()=>s.close(ok));});}
async function main(){
 await ensureFree(); mkdirSync(resolve(root,'target'),{recursive:true}); const fd=openSync(log,'w',0o600);
 const image=process.env.HP_TEST_DOCKER_IMAGE;
 const name=`happy-paws-test-${process.pid}`;
 const opts={cwd:root,env,stdio:['ignore',fd,fd]};
 const keys=['HP_PORT','HP_JDBC_URL','DB_USER','DB_PASSWORD','JWT_SECRET','JWT_ISSUER','JWT_AUDIENCE','JWT_EXPIRES_IN','CORS_ORIGINS'].filter(k=>env[k]!==undefined);
 const proc=image?spawn('docker',['run','--rm','--name',name,'--network','host',...keys.flatMap(k=>['--env',k]),image],opts):spawn('java',['-jar',jar],opts);closeSync(fd);
 const stop=()=>{if(image)spawnSync('docker',['rm','-f',name],{stdio:'ignore'}); if(proc.exitCode===null)proc.kill('SIGTERM');};process.on('SIGINT',()=>{stop();process.exitCode=130;});process.on('SIGTERM',()=>{stop();process.exitCode=143;});
 try{
  let ready=false;for(let i=0;i<60;i++){if(proc.exitCode!==null)break;try{const r=await fetch('http://127.0.0.1:18081/api/v1/health',{signal:AbortSignal.timeout(1500)});if(r.ok&&(await r.json()).backend==='Spring Boot'){ready=true;break;}}catch{}await new Promise(r=>setTimeout(r,1000));}
  if(!ready)throw Error('Spring no inició; revisar '+log);
  const r=spawnSync(process.execPath,['--test',resolve(__dirname,'contract.test.cjs')],{env,cwd:root,stdio:'inherit'});process.exitCode=r.status??1;
 }finally{stop();}
}
main().catch(e=>{console.error(e.message);process.exitCode=1;});
