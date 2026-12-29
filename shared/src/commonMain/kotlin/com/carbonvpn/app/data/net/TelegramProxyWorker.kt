package com.carbonvpn.app.data.net

/**
 * The Cloudflare Worker deployed on the user's own account: a Telegram WEB
 * proxy (https carrier) written for Roya VPN. It checks the bridge capability
 * derived from the MTProxy secret, serves the bridge page, multiplexes the
 * shared OPEN/DATA/CLOSE/WINDOW frames in a Durable Object, and relays each
 * stream to a Telegram data center with the standard MTProxy obfuscated2
 * transform. Provide/sharing does not exist here; it only carries the
 * owner's own Telegram traffic. Secret arrives as a Worker secret binding.
 */
internal fun workerScript(): String = """
import { connect } from "cloudflare:sockets";

const DC_IPS = {1:"149.154.175.50",2:"149.154.167.51",3:"149.154.175.100",4:"149.154.167.91",5:"149.154.171.5"};
const FRAME = {OPEN:1,DATA:2,CLOSE:3,WINDOW:4,PING:5,PONG:6,HELLO:16,WELCOME:17,BYE:31};
const INITIAL_WINDOW = 4*1024*1024;

function hexBytes(hex){const out=new Uint8Array(hex.length/2);for(let i=0;i<out.length;i++)out[i]=parseInt(hex.substr(i*2,2),16);return out;}
function b64url(bytes){let s="";for(const b of bytes)s+=String.fromCharCode(b);let r=btoa(s).replace(/\+/g,"-").replace(/\//g,"_");while(r.endsWith("="))r=r.slice(0,-1);return r;}
function concat(parts){let n=0;for(const p of parts)n+=p.length;const out=new Uint8Array(n);let o=0;for(const p of parts){out.set(p,o);o+=p.length;}return out;}
function randomToken(){const b=new Uint8Array(32);crypto.getRandomValues(b);return b64url(b);}
async function sha256(data){return new Uint8Array(await crypto.subtle.digest("SHA-256",data));}
async function hmac(key,data){const k=await crypto.subtle.importKey("raw",key,{name:"HMAC",hash:"SHA-256"},false,["sign"]);return new Uint8Array(await crypto.subtle.sign("HMAC",k,data));}
function frame(type,id,payload){const p=payload||new Uint8Array(0);const out=new Uint8Array(8+p.length);out[0]=type;out[1]=(id>>16)&255;out[2]=(id>>8)&255;out[3]=id&255;const n=p.length;out[4]=(n>>>24)&255;out[5]=(n>>>16)&255;out[6]=(n>>>8)&255;out[7]=n&255;out.set(p,8);return out;}
function parseFrames(buf){const frames=[];let o=0;while(o<buf.length){if(buf.length-o<8)return null;const type=buf[o];const id=(buf[o+1]<<16)|(buf[o+2]<<8)|buf[o+3];const n=((buf[o+4]<<24)>>>0)|(buf[o+5]<<16)|(buf[o+6]<<8)|buf[o+7];if(n>1024*1024||o+8+n>buf.length)return null;frames.push({type:type,id:id,payload:buf.slice(o+8,o+8+n)});o+=8+n;}return frames;}

// AES-256-CTR keystream with a byte-exact running counter (obfuscated2).
class Ctr{
  constructor(key,iv){this.key=key;this.counter=new Uint8Array(iv);this.stream=new Uint8Array(0);this.pos=0;this.cryptoKey=null;}
  async init(){this.cryptoKey=await crypto.subtle.importKey("raw",this.key,{name:"AES-CTR"},false,["encrypt"]);return this;}
  advance(blocks){let carry=blocks;for(let i=15;i>=0&&carry>0;i--){const v=this.counter[i]+(carry&255);this.counter[i]=v&255;carry=(carry>>8)+(v>>8);}}
  async fill(need){
    while(this.stream.length-this.pos<need){
      const chunk=16384;
      const ks=new Uint8Array(await crypto.subtle.encrypt({name:"AES-CTR",counter:this.counter,length:128},this.cryptoKey,new Uint8Array(chunk)));
      this.advance(chunk/16);
      const rest=this.stream.slice(this.pos);
      this.stream=concat([rest,ks]);this.pos=0;
    }
  }
  async xor(data){
    await this.fill(data.length);
    const out=new Uint8Array(data.length);
    for(let i=0;i<data.length;i++)out[i]=data[i]^this.stream[this.pos+i];
    this.pos+=data.length;
    if(this.pos>65536){this.stream=this.stream.slice(this.pos);this.pos=0;}
    return out;
  }
}

// One logical stream: MTProxy obfuscated2 in, plain MTProto framing to the DC.
class MtStream{
  constructor(secret,sendFrame,onClose){
    this.secret=secret;this.sendFrame=sendFrame;this.onClose=onClose;
    this.initBuf=new Uint8Array(0);this.ready=false;this.closed=false;
    this.credit=INITIAL_WINDOW;this.creditWaiters=[];
    this.socket=null;this.writer=null;this.clientCtr=null;this.serverCtr=null;
    this.dcOutCtr=null;this.dcInCtr=null;this.writeChain=Promise.resolve();
  }
  addCredit(n){this.credit+=n;const w=this.creditWaiters;this.creditWaiters=[];for(const r of w)r();}
  async waitCredit(){while(this.credit<=0&&!this.closed)await new Promise(r=>this.creditWaiters.push(r));}
  async feed(data){
    if(this.closed)return;
    if(!this.ready){
      this.initBuf=concat([this.initBuf,data]);
      if(this.initBuf.length<64)return;
      const init=this.initBuf.slice(0,64);
      const rest=this.initBuf.slice(64);
      this.initBuf=new Uint8Array(0);
      await this.handshake(init);
      if(rest.length&&!this.closed)await this.feed(rest);
      return;
    }
    const plain=await this.clientCtr.xor(data);
    const wire=await this.dcOutCtr.xor(plain);
    await this.writer.write(wire);
  }
  async handshake(init){
    const encKey=await sha256(concat([init.slice(8,40),this.secret]));
    this.clientCtr=await new Ctr(encKey,init.slice(40,56)).init();
    const keystream=await this.clientCtr.xor(new Uint8Array(64));
    const tail=new Uint8Array(8);
    for(let i=0;i<8;i++)tail[i]=init[56+i]^keystream[56+i];
    const tag=tail[0];
    if(!(tag===0xef||tag===0xee||tag===0xdd)||tail[1]!==tag||tail[2]!==tag||tail[3]!==tag){
      throw new Error("bad mtproxy tag");
    }
    let dc=tail[4]|(tail[5]<<8);if(dc>32767)dc-=65536;
    const ip=DC_IPS[Math.abs(dc)]||DC_IPS[2];
    const rev=new Uint8Array(init.slice(8,56)).reverse();
    const decKey=await sha256(concat([rev.slice(0,32),this.secret]));
    this.serverCtr=await new Ctr(decKey,rev.slice(32,48)).init();
    // Our own obfuscated2 init toward the DC (no secret on that leg).
    const init2=new Uint8Array(64);
    do{crypto.getRandomValues(init2);}while(init2[0]===0xef);
    init2[56]=tag;init2[57]=tag;init2[58]=tag;init2[59]=tag;
    init2[60]=tail[4];init2[61]=tail[5];init2[62]=0;init2[63]=0;
    this.dcOutCtr=await new Ctr(init2.slice(8,40),init2.slice(40,56)).init();
    const ks2=await this.dcOutCtr.xor(new Uint8Array(64));
    const wireInit=new Uint8Array(init2);
    for(let i=0;i<8;i++)wireInit[56+i]=init2[56+i]^ks2[56+i];
    const rev2=new Uint8Array(init2.slice(8,56)).reverse();
    this.dcInCtr=await new Ctr(rev2.slice(0,32),rev2.slice(32,48)).init();
    this.socket=connect({hostname:ip,port:443});
    this.writer=this.socket.writable.getWriter();
    await this.writer.write(wireInit);
    this.ready=true;
    this.readLoop();
  }
  async readLoop(){
    try{
      const reader=this.socket.readable.getReader();
      for(;;){
        const res=await reader.read();
        if(res.done||this.closed)break;
        let plain=await this.dcInCtr.xor(new Uint8Array(res.value));
        while(plain.length>0&&!this.closed){
          await this.waitCredit();
          if(this.closed)break;
          const n=Math.min(plain.length,65536,this.credit);
          const enc=await this.serverCtr.xor(plain.slice(0,n));
          this.credit-=n;
          this.sendFrame(frame(FRAME.DATA,this.id,enc));
          plain=plain.slice(n);
        }
      }
    }catch(e){/* fall through to close */}
    this.close(true);
  }
  close(notify){
    if(this.closed)return;
    this.closed=true;
    this.addCredit(0);
    try{if(this.writer)this.writer.close();}catch(e){}
    try{if(this.socket)this.socket.close();}catch(e){}
    if(notify)this.sendFrame(frame(FRAME.CLOSE,this.id));
    if(this.onClose)this.onClose(this.id);
  }
}

export class Relay{
  constructor(state,env){
    this.env=env;this.sessions=new Map();this.bootstraps=new Map();
  }
  secretBytes(){return hexBytes((this.env.PROXY_SECRET||"").toLowerCase());}
  async capability(host,withDd){
    const secret=this.secretBytes();
    const key=withDd?concat([new Uint8Array([0xdd]),secret]):secret;
    const msg=new TextEncoder().encode("tdesktop-web-proxy-bridge-v1\n"+host);
    return b64url(await hmac(key,msg));
  }
  decoy(){
    return new Response("<!doctype html><html><head><meta charset=utf-8><title>Roya VPN</title></head>"+
      "<body style='font-family:sans-serif;text-align:center;padding:48px'>"+
      "<h1>Roya VPN</h1><p>Telegram WEB proxy endpoint. Add it from the Roya VPN app link.</p></body></html>",
      {headers:{"Content-Type":"text/html; charset=utf-8","Cache-Control":"no-store"}});
  }
  bridgePage(bootstrap){
    const js=[
      "const BOOT="+JSON.stringify(bootstrap)+";",
      "let session=null,seq=0,cursor=0,queue=[],sending=false,port=null,closed=false;",
      "function post(v){try{if(port)port.postMessage(v);else if(window.TelegramWebProxy)TelegramWebProxy.postMessage(v);}catch(e){}}",
      "function status(s){post(JSON.stringify({t:'status',state:s}));}",
      "function sleep(ms){return new Promise(r=>setTimeout(r,ms));}",
      "async function api(path,opts){opts=opts||{};opts.mode='same-origin';opts.credentials='omit';opts.cache='no-store';opts.redirect='error';opts.referrerPolicy='no-referrer';return fetch(path,opts);}",
      "async function createSession(){",
      " const hello=new Uint8Array([16,0,0,0,0,0,0,1,1]);",
      " const r=await api('/api/v1/session',{method:'POST',headers:{'Authorization':'Bearer '+BOOT,'Content-Type':'application/octet-stream'},body:hello});",
      " if(!r.ok)throw new Error('session '+r.status);",
      " session=r.headers.get('X-Session-Token');cursor=parseInt(r.headers.get('X-Down-Cursor')||'0',10);",
      " const welcome=new Uint8Array(await r.arrayBuffer());",
      " if(welcome.length)post(welcome.buffer);",
      "}",
      "async function pumpUp(){",
      " if(sending||!session)return;sending=true;",
      " while(queue.length&&!closed){",
      "  let batch=[],size=0;",
      "  while(queue.length&&size+queue[0].length<=1048576){const f=queue.shift();batch.push(f);size+=f.length;}",
      "  const body=new Uint8Array(size);let o=0;for(const f of batch){body.set(f,o);o+=f.length;}",
      "  seq++;let done=false;",
      "  for(let attempt=0;attempt<60&&!done&&!closed;attempt++){",
      "   try{const r=await api('/api/v1/up',{method:'POST',headers:{'Authorization':'Bearer '+session,'X-Up-Seq':String(seq),'Content-Type':'application/octet-stream'},body:body});",
      "    if(r.ok)done=true;else await sleep(1000);}",
      "   catch(e){status('reconnecting');await sleep(1000);}",
      "  }",
      "  if(!done){closed=true;status('reconnecting');break;}",
      " }",
      " sending=false;",
      "}",
      "function splitFrames(buf){const out=[];let o=0;const b=new Uint8Array(buf);while(o+8<=b.length){const n=((b[o+4]<<24)>>>0)|(b[o+5]<<16)|(b[o+6]<<8)|b[o+7];if(o+8+n>b.length)break;out.push(b.slice(o,o+8+n));o+=8+n;}return out;}",
      "async function downLoop(){",
      " while(!closed){",
      "  try{",
      "   const r=await api('/api/v1/down',{method:'POST',headers:{'Authorization':'Bearer '+session,'X-Down-Cursor':String(cursor),'Content-Type':'application/octet-stream'}});",
      "   if(r.status===200){cursor=parseInt(r.headers.get('X-Down-Cursor')||String(cursor),10);const buf=await r.arrayBuffer();for(const f of splitFrames(buf))post(f.buffer);}",
      "   else if(r.status===204){cursor=parseInt(r.headers.get('X-Down-Cursor')||String(cursor),10);}",
      "   else{status('reconnecting');await sleep(1500);}",
      "  }catch(e){status('reconnecting');await sleep(1500);}",
      " }",
      "}",
      "function onAppMessage(data){",
      " if(typeof data==='string'){try{const o=JSON.parse(data);if(o&&o.t==='close'){closed=true;if(session)api('/api/v1/session',{method:'DELETE',headers:{'Authorization':'Bearer '+session}}).catch(()=>{});}}catch(e){}return;}",
      " const buf=data instanceof ArrayBuffer?new Uint8Array(data):new Uint8Array(data);",
      " for(const f of splitFrames(buf.buffer))queue.push(f);",
      " pumpUp();",
      "}",
      "async function start(){",
      " status('connecting');",
      " try{await createSession();downLoop();pumpUp();}",
      " catch(e){status('reconnecting');setTimeout(start,3000);}",
      "}",
      "const hash=location.hash||'';",
      "const m=hash.match(/android=([A-Za-z0-9_-]+)/);",
      "try{history.replaceState(null,'',location.pathname);}catch(e){}",
      "if(window.TelegramWebProxy){",
      " TelegramWebProxy.onmessage=function(ev){onAppMessage(ev&&ev.data!==undefined?ev.data:ev);};",
      " if(m)post(JSON.stringify({t:'tproxy-android-init',v:1,nonce:m[1]}));",
      "}",
      "window.addEventListener('message',function(ev){",
      " if(ev.data&&ev.data.t==='tproxy-init'&&ev.ports&&ev.ports[0]){port=ev.ports[0];port.onmessage=function(e){onAppMessage(e.data);};}",
      "});",
      "start();",
    ].join("\n");
    const html="<!doctype html><html><head><meta charset=utf-8><title>bridge</title></head><body><script>"+js+"<\/script></body></html>";
    return new Response(html,{headers:{
      "Content-Type":"text/html; charset=utf-8","Cache-Control":"no-store",
      "Referrer-Policy":"no-referrer","X-Content-Type-Options":"nosniff",
    }});
  }
  bearer(req){
    const a=req.headers.get("Authorization")||"";
    return a.startsWith("Bearer ")?a.slice(7):"";
  }
  async fetch(req){
    const url=new URL(req.url);
    const host=url.hostname.toLowerCase();
    if(req.method==="GET"&&url.pathname==="/"){
      const bridge=url.searchParams.get("bridge");
      if(bridge){
        const expectedDd=await this.capability(host,true);
        const expectedPlain=await this.capability(host,false);
        if(bridge===expectedDd||bridge===expectedPlain){
          const token=randomToken();
          this.bootstraps.set(token,Date.now()+120000);
          return this.bridgePage(token);
        }
      }
      return this.decoy();
    }
    if(url.pathname==="/api/v1/session"&&req.method==="POST"){
      const token=this.bearer(req);
      const expiry=this.bootstraps.get(token);
      if(!expiry||expiry<Date.now())return new Response("not found",{status:404});
      const body=new Uint8Array(await req.arrayBuffer());
      const frames=parseFrames(body);
      if(!frames||frames.length!==1||frames[0].type!==FRAME.HELLO||frames[0].id!==0){
        return new Response("bad hello",{status:400});
      }
      this.bootstraps.delete(token);
      const sessionToken=randomToken();
      const session={
        token:sessionToken,streams:new Map(),queue:[],cursor:0,lastBatch:null,
        lastSeq:0,lastBody:null,lastSeen:Date.now(),closed:false,
      };
      session.push=(f)=>{session.queue.push(f);};
      this.sessions.set(sessionToken,session);
      return new Response(frame(FRAME.WELCOME,0),{headers:{
        "Content-Type":"application/octet-stream",
        "X-Session-Token":sessionToken,"X-Down-Cursor":"0","X-Carrier-Mode":"https",
        "Cache-Control":"no-store",
      }});
    }
    const session=this.sessions.get(this.bearer(req));
    if(url.pathname.startsWith("/api/v1/")){
      if(!session||session.closed)return new Response("not found",{status:404});
      session.lastSeen=Date.now();
      if(url.pathname==="/api/v1/session"&&req.method==="DELETE"){
        session.closed=true;
        for(const s of session.streams.values())s.close(false);
        session.streams.clear();
        this.sessions.delete(session.token);
        return new Response(null,{status:204});
      }
      if(url.pathname==="/api/v1/up"&&req.method==="POST"){
        const seq=parseInt(req.headers.get("X-Up-Seq")||"0",10);
        const body=new Uint8Array(await req.arrayBuffer());
        if(seq===session.lastSeq&&session.lastBody&&body.length===session.lastBody.length&&
           body.every((b,i)=>b===session.lastBody[i])){
          return new Response(null,{status:204,headers:{"X-Up-Ack":String(seq)}});
        }
        if(seq!==session.lastSeq+1){
          return new Response("bad seq",{status:409,headers:{"X-Up-Ack":String(session.lastSeq)}});
        }
        const frames=parseFrames(body);
        if(!frames)return new Response("bad frames",{status:400});
        session.lastSeq=seq;session.lastBody=body;
        for(const f of frames){
          try{await this.handleFrame(session,f);}catch(e){
            const s=session.streams.get(f.id);
            if(s)s.close(true);else if(f.id)session.push(frame(FRAME.CLOSE,f.id));
          }
        }
        return new Response(null,{status:204,headers:{"X-Up-Ack":String(seq)}});
      }
      if(url.pathname==="/api/v1/down"&&req.method==="POST"){
        const cursor=parseInt(req.headers.get("X-Down-Cursor")||"0",10);
        if(cursor===session.cursor&&session.lastBatch){
          return new Response(session.lastBatch,{headers:{
            "Content-Type":"application/octet-stream",
            "X-Down-Cursor":String(session.cursor+1),"Cache-Control":"no-store"}});
        }
        const deadline=Date.now()+25000;
        while(session.queue.length===0&&!session.closed&&Date.now()<deadline){
          await new Promise(r=>setTimeout(r,150));
        }
        if(session.queue.length===0){
          return new Response(null,{status:204,headers:{"X-Down-Cursor":String(cursor)}});
        }
        const parts=[];let size=0;
        while(session.queue.length&&size+session.queue[0].length<=2*1024*1024){
          const f=session.queue.shift();parts.push(f);size+=f.length;
        }
        const batch=concat(parts);
        session.cursor=cursor;session.lastBatch=batch;
        return new Response(batch,{headers:{
          "Content-Type":"application/octet-stream",
          "X-Down-Cursor":String(cursor+1),"Cache-Control":"no-store"}});
      }
      return new Response("not found",{status:404});
    }
    return this.decoy();
  }
  async handleFrame(session,f){
    if(f.type===FRAME.OPEN&&f.id!==0){
      if(session.streams.has(f.id))return;
      if(session.streams.size>=64){session.push(frame(FRAME.CLOSE,f.id));return;}
      const stream=new MtStream(this.secretBytes(),(fr)=>session.push(fr),(id)=>session.streams.delete(id));
      stream.id=f.id;
      session.streams.set(f.id,stream);
      return;
    }
    const stream=session.streams.get(f.id);
    if(f.type===FRAME.DATA&&stream){
      await stream.feed(f.payload);
      // Return window credit for bytes accepted toward the DC.
      const credit=new Uint8Array(4);
      const n=f.payload.length;
      credit[0]=(n>>>24)&255;credit[1]=(n>>>16)&255;credit[2]=(n>>>8)&255;credit[3]=n&255;
      session.push(frame(FRAME.WINDOW,f.id,credit));
      return;
    }
    if(f.type===FRAME.WINDOW&&stream&&f.payload.length===4){
      const n=((f.payload[0]<<24)>>>0)|(f.payload[1]<<16)|(f.payload[2]<<8)|f.payload[3];
      stream.addCredit(n);
      return;
    }
    if(f.type===FRAME.CLOSE&&stream){stream.close(false);session.streams.delete(f.id);return;}
    if(f.type===FRAME.PONG)return;
  }
}

export default {
  async fetch(req,env){
    const id=env.RELAY.idFromName("roya-webproxy");
    return env.RELAY.get(id).fetch(req);
  }
};
""".trimIndent()
