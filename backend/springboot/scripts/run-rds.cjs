// Run only after isolated tests pass. Does not change nginx, Express, or the database schema.
const {spawn}=require('node:child_process');
const {resolve}=require('node:path');
const {existsSync}=require('node:fs');
const root=resolve(__dirname,'..'), nodeRoot=resolve(root,'../nodejs');
const {DB_HOST:host,DB_NAME:db,DB_USER:user,DB_PASSWORD:password,DB_CA_PATH:ca,DB_SSL:ssl,JWT_SECRET:secret}=process.env;
const port=Number(process.env.DB_PORT||5432);
if(!host||!host.endsWith('.rds.amazonaws.com')||!/^([a-zA-Z0-9.-]+)$/.test(host)||db!=='happy_paws'||!user||!password||!ca||ssl!=='true'||!secret||!Number.isInteger(port)||port<1||port>65535)throw Error('Configuración RDS inválida; se requiere SSL verificado');
const cert=resolve(nodeRoot,ca);const jar=resolve(root,'target/backend-0.0.1-SNAPSHOT.jar');if(!existsSync(cert)||!existsSync(jar))throw Error('Falta certificado CA de RDS o JAR compilado');
const env={...process.env,HP_PORT:'8081',HP_JDBC_URL:`jdbc:postgresql://${host}:${port}/${db}?sslmode=verify-full&sslrootcert=${encodeURIComponent(cert)}`};
for(const k of Object.keys(env))if(k.startsWith('SPRING_')||k.startsWith('SERVER_')||['JAVA_TOOL_OPTIONS','JDK_JAVA_OPTIONS','_JAVA_OPTIONS'].includes(k))delete env[k];
const child=spawn('java',['-jar',jar],{env,cwd:root,stdio:'inherit'});for(const sig of ['SIGINT','SIGTERM'])process.on(sig,()=>child.kill(sig));child.on('exit',(code)=>{process.exitCode=code??1;});child.on('error',()=>{process.exitCode=1;});
