@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.carbonvpn.app.ui.servers
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.carbonvpn.app.data.config.ConfigRepository
import com.carbonvpn.app.data.net.ProxySystem
import com.carbonvpn.app.ui.components.seated
import com.carbonvpn.app.ui.components.seatedCard
import com.carbonvpn.app.ui.components.seatedTextFieldColors
import com.carbonvpn.app.ui.platform.LocalPlatform
import com.carbonvpn.app.ui.settings.AiLook
import kotlinx.coroutines.launch

@Composable
internal fun ProxySystemPage(repository:ConfigRepository,onDismiss:()->Unit,onSaved:()->Unit){
 val fa=Locale.current.language=="fa";val platform=LocalPlatform.current;val look=AiLook.current();val scope=rememberCoroutineScope()
 var proto by remember{mutableStateOf("socks5")};var host by remember{mutableStateOf("")};var port by remember{mutableStateOf("1080")};var user by remember{mutableStateOf("")};var pass by remember{mutableStateOf("")};var paste by remember{mutableStateOf("")}
 var items by remember{mutableStateOf<List<ProxySystem.Item>>(emptyList())};var loading by remember{mutableStateOf(false)};var testing by remember{mutableStateOf(false)};var error by remember{mutableStateOf<String?>(null)}
 fun add(item:ProxySystem.Item,activate:Boolean){
   val before=repository.profiles.value.map{it.id}.toSet()
   repository.importText(item.link).onSuccess{
     val added=repository.profiles.value.firstOrNull{it.id !in before}?:repository.profiles.value.firstOrNull{it.address==item.host&&it.port==item.port}
     if(activate&&added!=null)repository.setActive(added.id)
     platform.toast(if(fa)"پروکسی افزوده و فعال شد؛ برای اتصال کل گوشی دکمه اتصال را بزن" else "Proxy added and activated; tap Connect for whole-phone VPN")
     if(activate)onSaved()
   }.onFailure{platform.toast(it.message?:"error")}
 }
 fun test(list:List<ProxySystem.Item>){if(list.isEmpty())return;testing=true;scope.launch{runCatching{ProxySystem.pingAll(list)}.onSuccess{items=it}.onFailure{error=it.message};testing=false}}
 EnginePageScaffold(title=if(fa)"پروکسی SOCKS5 و HTTP" else "SOCKS5 & HTTP Proxy",subtitle=if(fa)"اتصال کل گوشی از راه VPN" else "Whole-phone connection through VPN",whyBody=if(fa)"این پروکسی مثل سرور داخل برنامه وصل می‌شود؛ تلگرام، اینستاگرام و بقیه برنامه‌ها از همان مسیر می‌روند. HTTP فقط TCP را می‌برد و UDP ندارد؛ برای بازی و تماس SOCKS5 بهتر است." else "This proxy connects as an in-app VPN server for all apps. HTTP has no UDP; SOCKS5 is better for calls/games.",status=if(items.isNotEmpty())EnginePageStatus(title=if(fa)"${items.size} پروکسی" else "${items.size} proxies",body=if(fa)"${items.count{it.pingMs>=0}} تا روی گوشی تو جواب دادند." else "${items.count{it.pingMs>=0}} answered on your phone.") else null,activateTitle=if(fa)"افزودن پروکسی" else "Add proxy",wrapContentInActivateCard=false,onDismiss=onDismiss){
  Column(Modifier.fillMaxWidth().padding(horizontal=16.dp,vertical=8.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
   Column(Modifier.fillMaxWidth().seatedCard().padding(14.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
      listOf("socks5" to "SOCKS5","http" to "HTTP").forEach{(key,label)->Button(onClick={proto=key;if(port=="1080"&&key=="http")port="8080";if(port=="8080"&&key=="socks5")port="1080"},modifier=Modifier.weight(1f).height(48.dp),colors=ButtonDefaults.buttonColors(containerColor=if(proto==key)Color(0xFF0A84FF) else look.fill,contentColor=if(proto==key)Color.White else look.text)){Text(label,textAlign=androidx.compose.ui.text.style.TextAlign.Center,modifier=Modifier.fillMaxWidth())}}
    }
    OutlinedTextField(host,{host=it},label={Text(if(fa)"آدرس سرور" else "Host")},singleLine=true,modifier=Modifier.fillMaxWidth().seated(),shape=androidx.compose.foundation.shape.RoundedCornerShape(28.dp),colors=seatedTextFieldColors())
    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
      OutlinedTextField(port,{port=it.filter{c->c.isDigit()}},label={Text(if(fa)"پورت" else "Port")},singleLine=true,modifier=Modifier.weight(0.42f).seated(),shape=androidx.compose.foundation.shape.RoundedCornerShape(28.dp),colors=seatedTextFieldColors())
      OutlinedTextField(user,{user=it},label={Text(if(fa)"نام کاربری (اختیاری)" else "Username")},singleLine=true,modifier=Modifier.weight(1f).seated(),shape=androidx.compose.foundation.shape.RoundedCornerShape(28.dp),colors=seatedTextFieldColors())
    }
    OutlinedTextField(pass,{pass=it},label={Text(if(fa)"رمز (اختیاری)" else "Password")},singleLine=true,modifier=Modifier.fillMaxWidth().seated(),shape=androidx.compose.foundation.shape.RoundedCornerShape(28.dp),colors=seatedTextFieldColors())
    Button(onClick={val p=port.toIntOrNull();if(host.isBlank()||p==null)platform.toast(if(fa)"آدرس و پورت را درست وارد کن" else "Enter host and port") else add(ProxySystem.Item(proto,host.trim(),p,user.trim(),pass),true)},modifier=Modifier.fillMaxWidth().height(52.dp),colors=ButtonDefaults.buttonColors(containerColor=Color(0xFF0A84FF),contentColor=Color.White,disabledContainerColor=Color(0xFF0A84FF).copy(alpha=0.45f),disabledContentColor=Color.White)){Text(if(fa)"افزودن و فعال‌کردن" else "Add & activate")}
   }
   Column(Modifier.fillMaxWidth().seatedCard().padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
    Text(if(fa)"وارد کردن چند پروکسی" else "Import proxies",style=look.body.copy(fontWeight=FontWeight.Bold),color=look.text)
    OutlinedTextField(paste,{paste=it},label={Text(if(fa)"هر پروکسی در یک خط" else "One proxy per line")},placeholder={Text("socks5://host:1080\nhttp://user:pass@host:8080\nhost:port:user:pass")},minLines=3,maxLines=6,modifier=Modifier.fillMaxWidth().seated(),shape=androidx.compose.foundation.shape.RoundedCornerShape(28.dp),colors=seatedTextFieldColors())
    Button(onClick={val parsed=ProxySystem.parseMany(paste);if(parsed.isEmpty())platform.toast(if(fa)"پروکسی معتبری پیدا نشد" else "No valid proxy") else {items=parsed;test(parsed)}},modifier=Modifier.fillMaxWidth().height(52.dp),colors=ButtonDefaults.buttonColors(containerColor=Color(0xFF0A84FF),contentColor=Color.White,disabledContainerColor=Color(0xFF0A84FF).copy(alpha=0.45f),disabledContentColor=Color.White)){Text(if(fa)"بررسی و تست" else "Parse & test")}
   }
   Column(Modifier.fillMaxWidth().seatedCard().padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
    Text(if(fa)"پروکسی آماده عمومی" else "Public proxies",style=look.body.copy(fontWeight=FontWeight.Bold),color=look.text)
    Text(if(fa)"لیست عمومی زنده دریافت و روی گوشی تو تست می‌شود؛ فقط آن‌هایی که جواب دادند اول می‌آیند. پروکسی عمومی امن نیست؛ برای حساب حساس استفاده نکن." else "Live public list tested on your phone. Public proxies are not private.",style=look.body.copy(fontSize=12.5.sp),color=look.soft)
    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
      Button(onClick={loading=true;error=null;scope.launch{runCatching{ProxySystem.fetch()}.onSuccess{items=it;test(it)}.onFailure{error=it.message};loading=false}},enabled=!loading,modifier=Modifier.weight(1f).height(52.dp),colors=ButtonDefaults.buttonColors(containerColor=Color(0xFF0A84FF),contentColor=Color.White,disabledContainerColor=Color(0xFF0A84FF).copy(alpha=0.45f),disabledContentColor=Color.White)){Text(if(loading)"…" else if(fa)"دریافت پروکسی" else "Fetch proxies",textAlign=androidx.compose.ui.text.style.TextAlign.Center,modifier=Modifier.fillMaxWidth())}
      OutlinedButton(onClick={test(items)},enabled=!testing&&items.isNotEmpty(),modifier=Modifier.weight(1f).height(52.dp)){Text(if(testing)"…" else if(fa)"تست همه" else "Test all",textAlign=androidx.compose.ui.text.style.TextAlign.Center,modifier=Modifier.fillMaxWidth())}
    }
    if(error!=null)Text(error?:"",color=MaterialTheme.colorScheme.error,style=look.body)
    if(items.isNotEmpty())Text(if(fa)"${items.size} پروکسی؛ ${items.count{it.pingMs>=0}} تا جواب دادند" else "${items.size} proxies; ${items.count{it.pingMs>=0}} answered",style=look.body.copy(fontWeight=FontWeight.SemiBold),color=look.text)
   }
   items.forEach{item->
     Column(Modifier.fillMaxWidth().seatedCard().padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
       Row(verticalAlignment=Alignment.CenterVertically){
         Column(Modifier.weight(1f)){
           Text((if(item.country.length==2)flag(item.country)+" "+item.country+" · " else "")+item.protocol.uppercase(),style=look.body.copy(fontWeight=FontWeight.Bold),color=look.text)
           Text("${item.host}:${item.port}",style=look.body.copy(fontSize=12.5.sp),color=look.soft)
         }
         Text(when{item.pingMs>=0->"${item.pingMs} ms";item.pingMs==-1L->if(fa)"جواب نداد" else "no answer";else->"…"},style=look.body.copy(fontWeight=FontWeight.Bold),color=if(item.pingMs>=0)Color(0xFF34C759) else look.soft)
       }
       Button(onClick={add(item,true)},enabled=item.pingMs!=-1L,modifier=Modifier.fillMaxWidth().height(48.dp),colors=ButtonDefaults.buttonColors(containerColor=Color(0xFF0A84FF),contentColor=Color.White,disabledContainerColor=Color(0xFF0A84FF).copy(alpha=0.45f),disabledContentColor=Color.White)){Text(if(fa)"افزودن و فعال‌کردن برای کل گوشی" else "Add & activate whole phone",textAlign=androidx.compose.ui.text.style.TextAlign.Center,modifier=Modifier.fillMaxWidth())}
     }
   }
   Spacer(Modifier.height(24.dp))
  }
 }
}
private fun flag(code:String):String{val c=code.uppercase();if(c.length!=2)return "";return c.map{buildString{append(0xD83C.toChar());append((0xDDE6+(it-'A')).toChar())}}.joinToString("")}
