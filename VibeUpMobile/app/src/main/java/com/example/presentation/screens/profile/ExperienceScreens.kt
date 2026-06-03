package com.example.presentation.screens.profile

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Map
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.*
import com.example.presentation.viewmodel.AppViewModel
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable fun FavoritesScreen(viewModel:AppViewModel,onBack:()->Unit,onClub:(String)->Unit,onVenue:(String)->Unit){
 var data by remember{mutableStateOf<Favorites?>(null)};var suggestions by remember{mutableStateOf<List<ConnectionSuggestion>>(emptyList())};var postEvent by remember{mutableStateOf<List<ConnectionSuggestion>>(emptyList())};var query by remember{mutableStateOf("")};var filter by remember{mutableStateOf("Tumu")};val context=LocalContext.current
 LaunchedEffect(Unit){viewModel.getFavorites().onSuccess{data=it};viewModel.getConnectionSuggestions().onSuccess{suggestions=it};viewModel.getPostEventConnections().onSuccess{postEvent=it}}
 Scaffold(topBar={TopAppBar(title={Text("Favoriler")},navigationIcon={IconButton(onClick=onBack){Icon(Icons.Default.ArrowBack,null)}})}){p->
  LazyColumn(Modifier.padding(p).padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
   item{OutlinedTextField(query,{query=it},label={Text("Favorilerde ara")},modifier=Modifier.fillMaxWidth());Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){listOf("Tumu","Kulupler","Sahalar").forEach{f->FilterChip(filter==f,{filter=f},{Text(f)})}}}
   if(suggestions.isNotEmpty())item{Text("Tanıyor olabileceğin kişiler",fontWeight=FontWeight.ExtraBold)}
   items(suggestions.take(6)){s->SuggestionCard(s){viewModel.followUser(s.userId){result->if(result.isSuccess)suggestions=suggestions.filterNot{it.userId==s.userId}}}}
   if(postEvent.isNotEmpty())item{Text("Etkinlik sonrası bağlantılar",fontWeight=FontWeight.ExtraBold)}
   items(postEvent.take(4)){s->SuggestionCard(s){viewModel.followUser(s.userId){result->if(result.isSuccess)postEvent=postEvent.filterNot{it.userId==s.userId}}}}
   if(filter!="Sahalar")item{Text("Kulupler",fontWeight=FontWeight.ExtraBold)}
   if(filter!="Sahalar")items(data?.clubs.orEmpty().filter{it.name.contains(query,true)}){c->Card(Modifier.fillMaxWidth().clickable{onClub(c.id)}){Column(Modifier.padding(14.dp)){Text(c.name,fontWeight=FontWeight.Bold);Text("${c.memberCount} uye")}}}
   if(filter!="Kulupler")item{Text("Sahalar",fontWeight=FontWeight.ExtraBold)}
   if(filter!="Kulupler")items(data?.venues.orEmpty().filter{it.name.contains(query,true)||it.district.contains(query,true)}){v->Card(Modifier.fillMaxWidth()){Column(Modifier.padding(14.dp)){Text(v.name,fontWeight=FontWeight.Bold);Text("${v.district} - ${v.pricePerHour.toInt()} TL");Row{TextButton(onClick={onVenue(v.id)}){Text("Detay")};TextButton(onClick={context.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse("geo:${v.latitude},${v.longitude}?q=${v.latitude},${v.longitude}(${Uri.encode(v.name)})")))}){Icon(Icons.Default.Map,null);Text("Haritada Ac")}}}}}
  }
 }
}

@Composable private fun SuggestionCard(item:ConnectionSuggestion,onFollow:()->Unit){Card(Modifier.fillMaxWidth()){Row(Modifier.padding(12.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)){Column(Modifier.weight(1f)){Text(item.fullName,fontWeight=FontWeight.Bold);Text(item.reason,style=MaterialTheme.typography.bodySmall)};TextButton(onClick=onFollow){Text("Takip Et")}}}}

@OptIn(ExperimentalMaterial3Api::class)
@Composable fun TrustCenterScreen(viewModel:AppViewModel,onBack:()->Unit){
 var data by remember{mutableStateOf<TrustScoreSummary?>(null)};var reason by remember{mutableStateOf("")};var message by remember{mutableStateOf("")}
 fun load(){viewModelScopeLaunch(viewModel){viewModel.getTrustScore().onSuccess{data=it}}};LaunchedEffect(Unit){viewModel.getTrustScore().onSuccess{data=it}}
 Scaffold(topBar={TopAppBar(title={Text("Guven Merkezi")},navigationIcon={IconButton(onClick=onBack){Icon(Icons.Default.ArrowBack,null)}})}){p->LazyColumn(Modifier.padding(p).padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
  item{Text("${data?.score?:"-"} / 100",style=MaterialTheme.typography.headlineLarge,fontWeight=FontWeight.ExtraBold);Text(data?.label.orEmpty());Text("No-show kayitlari guven puanini dusurur. Hatali islem icin itiraz olustur.")}
  items(data?.adjustments.orEmpty()){a->Card(Modifier.fillMaxWidth()){Column(Modifier.padding(12.dp)){Text("${if(a.delta>0)"+" else ""}${a.delta} puan - ${a.reason}",fontWeight=FontWeight.Bold);Text(a.createdAt)}}}
  item{OutlinedTextField(reason,{reason=it},label={Text("Itiraz aciklamasi")},modifier=Modifier.fillMaxWidth());Button(onClick={viewModelScopeLaunch(viewModel){viewModel.createTrustScoreAppeal(reason).fold({message="Itiraz gonderildi.";reason="";load()},{message=it.message.orEmpty()})}},enabled=reason.length>=10){Text("Itiraz Gonder")};if(message.isNotBlank())Text(message)}
 }}
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable fun ClubCalendarScreen(viewModel:AppViewModel,clubId:String,canManage:Boolean,onBack:()->Unit){
 val now=remember{LocalDate.now()};var events by remember{mutableStateOf<List<ClubCalendarEvent>>(emptyList())};var title by remember{mutableStateOf("")};var mode by remember{mutableStateOf("Hafta")}
 suspend fun load(){viewModel.getClubCalendar(clubId,now.year,now.monthValue).onSuccess{events=it}};LaunchedEffect(clubId){load()}
 Scaffold(topBar={TopAppBar(title={Text("Kulup Takvimi")},navigationIcon={IconButton(onClick=onBack){Icon(Icons.Default.ArrowBack,null)}})}){p->LazyColumn(Modifier.padding(p).padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
  item{Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){listOf("Gun","Hafta","Ay").forEach{f->FilterChip(mode==f,{mode=f},{Text(f)})}}}
  items(events.filter{mode!="Gun"||it.startDate.contains(now.toString())}){e->Card(Modifier.fillMaxWidth()){Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){Text(e.title,fontWeight=FontWeight.Bold);Text("${e.startDate} - ${e.currentParticipants}/${e.maxParticipants}");if(canManage&&e.recurrenceGroupId!=null){OutlinedTextField(title,{title=it},label={Text("Seri basligi")});Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){Button(onClick={viewModelScopeLaunch(viewModel){viewModel.updateClubEventSeries(clubId,e.recurrenceGroupId,title).onSuccess{load()}}},enabled=title.isNotBlank()){Text("Seriyi Guncelle")};OutlinedButton(onClick={viewModelScopeLaunch(viewModel){viewModel.cancelClubEventSeries(clubId,e.recurrenceGroupId).onSuccess{load()}}}){Text("Seriyi Iptal Et")}}}}}}
 }}
}
private fun viewModelScopeLaunch(viewModel:AppViewModel,block:suspend()->Unit){viewModel.runAsync(block)}
