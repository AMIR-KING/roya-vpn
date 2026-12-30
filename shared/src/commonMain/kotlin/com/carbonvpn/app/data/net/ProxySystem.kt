package com.carbonvpn.app.data.net

import com.carbonvpn.app.platform.httpGetText
import com.carbonvpn.app.platform.tcpConnectMillis
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

object ProxySystem {
    data class Item(val protocol:String,val host:String,val port:Int,val user:String="",val pass:String="",val country:String="",val pingMs:Long=-2L){
        val link:String get()=buildString{append(if(protocol=="socks5")"socks5" else "http");append("://");if(user.isNotBlank()){append(user);if(pass.isNotBlank())append(":").append(pass);append("@")};append(host).append(":").append(port);append("#").append(if(country.isNotBlank())country+" " else "").append(protocol.uppercase()).append(" ").append(host)}
    }
    private val json=Json{ignoreUnknownKeys=true;isLenient=true}
    suspend fun fetch():List<Item>{
        val out=LinkedHashMap<String,Item>();var last:Throwable?=null
        for(url in listOf(
          "https://proxylist.geonode.com/api/proxy-list?limit=100&page=1&sort_by=lastChecked&sort_type=desc&protocols=socks5%2Chttp",
          "https://api.proxyscrape.com/v2/?request=displayproxies&protocol=socks5&timeout=5000&country=all",
          "https://api.proxyscrape.com/v2/?request=displayproxies&protocol=http&timeout=5000&country=all"
        )){
          runCatching{withContext(Dispatchers.Default){httpGetText(url,"Mozilla/5.0",connectTimeoutMs=15000,readTimeoutMs=25000)}}.onSuccess{text->
            if(text.trimStart().startsWith("{")){
              val data=(json.parseToJsonElement(text).jsonObject["data"] as? JsonArray).orEmpty()
              data.forEach{el->val o=el.jsonObject;val ip=o["ip"]?.jsonPrimitive?.contentOrNull.orEmpty();val port=o["port"]?.jsonPrimitive?.contentOrNull?.toIntOrNull();val country=o["country"]?.jsonPrimitive?.contentOrNull.orEmpty();val protos=(o["protocols"] as? JsonArray)?.mapNotNull{it.jsonPrimitive.contentOrNull}.orEmpty();protos.forEach{pr->val proto=if(pr.contains("socks"))"socks5" else if(pr=="http")"http" else return@forEach;if(ip.isNotBlank()&&port!=null){val item=Item(proto,ip,port,country=country);out.putIfAbsent(item.link,item)}}}
            }else{
              val proto=if(url.contains("socks5"))"socks5" else "http"
              text.lines().forEach{line->parseLine(line,proto)?.let{out.putIfAbsent(it.link,it)}}
            }
          }.onFailure{last=it}
        }
        if(out.isEmpty())throw last?:IllegalStateException("no proxies")
        return out.values.take(160)
    }
    fun parseLine(raw:String,defaultProtocol:String="socks5"):Item?{
        var s=raw.trim().trim(',',';');if(s.isBlank())return null
        var proto=defaultProtocol
        when{ s.startsWith("socks5://",true)->{proto="socks5";s=s.substring(9)};s.startsWith("socks://",true)->{proto="socks5";s=s.substring(8)};s.startsWith("http://",true)->{proto="http";s=s.substring(7)};s.startsWith("https://",true)->{proto="http";s=s.substring(8)} }
        s=s.substringBefore('#').substringBefore('?').trim()
        var user="";var pass=""
        if('@' in s){val auth=s.substringBeforeLast('@');s=s.substringAfterLast('@');user=auth.substringBefore(':');pass=auth.substringAfter(':',"")}
        val parts=s.split(':')
        // host:port:user:pass and user:pass@host:port / host:port
        if(parts.size>=4&&user.isBlank()){user=parts[2];pass=parts[3]}
        val host=parts.getOrNull(0).orEmpty();val port=parts.getOrNull(1)?.toIntOrNull()?:return null
        if(host.isBlank()||port !in 1..65535)return null
        return Item(proto,host,port,user,pass)
    }
    fun parseMany(text:String):List<Item> = text.lines().mapNotNull{parseLine(it)}.distinctBy{it.link}
    suspend fun pingAll(items:List<Item>):List<Item> = withContext(Dispatchers.Default){
        val gate=Semaphore(20);items.map{item->async{gate.withPermit{val ms=runCatching{tcpConnectMillis(item.host,item.port,3000)}.getOrDefault(-1L);item.copy(pingMs=if(ms>=0)ms else -1L)}}}.awaitAll().sortedWith(compareBy<Item>{if(it.pingMs>=0)0 else 1}.thenBy{it.pingMs})
    }
}
