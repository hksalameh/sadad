package jo.hks.sadad
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONObject

@Composable internal fun DirectionPicker(direction:String,onChange:(String)->Unit){
 Row(Modifier.fillMaxWidth().padding(horizontal=16.dp,vertical=3.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)){
  listOf("payable" to "ديون عليّ","receivable" to "ديون إليّ").forEach{(v,l)->FilterChip(selected=direction==v,onClick={onChange(v)},label={Text(l,fontWeight=FontWeight.SemiBold)},modifier=Modifier.weight(1f))}
 }
}
@Composable internal fun PersonCard(g:JSONObject,onOpen:()->Unit){
 Panel(Modifier.clickable(onClick=onOpen)){
  Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){Text(g.string("name"),fontWeight=FontWeight.Bold,fontSize=19.sp,modifier=Modifier.weight(1f));ChipText(if(g.num("remaining")==0L)"مسدد" else "نشط")}
  Text(if(g.string("direction")=="receivable")"المتبقي إليك عنده" else "المتبقي عليك لهذا الشخص",fontSize=13.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
  Text(money(g.num("remaining")),fontSize=25.sp,fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.primary)
  Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text("الإجمالي "+money(g.num("amount")),fontSize=12.sp);Text("المسدد "+money(g.num("paid")),fontSize=12.sp)}
  Progress(g.optDouble("progress").toFloat())
 }
}
@Composable internal fun PeopleList(people:List<JSONObject>,onOpen:(String)->Unit,onAdd:()->Unit){
 var query by remember{mutableStateOf("")};var filter by remember{mutableStateOf("all")}
 val shown=people.filter{it.string("name").contains(query.trim(),true)&&(filter=="all"||(filter=="active"&&it.num("remaining")>0)||(filter=="done"&&it.num("remaining")==0L))}
 LazyColumn(Modifier.fillMaxSize().padding(horizontal=16.dp),verticalArrangement=Arrangement.spacedBy(12.dp),contentPadding=PaddingValues(top=12.dp,bottom=100.dp)){
  item{Section("حسابات الأشخاص","إضافة دين",onAdd);OutlinedTextField(query,{query=it},placeholder={Text("ابحث باسم الشخص")},modifier=Modifier.fillMaxWidth(),singleLine=true);Row(horizontalArrangement=Arrangement.spacedBy(7.dp)){listOf("all" to "الكل","active" to "نشطة","done" to "مسددة").forEach{(v,l)->FilterChip(filter==v,{filter=v},label={Text(l)})}}}
  if(shown.isEmpty())item{EmptyState("لا توجد حسابات","أضف شخصًا أو ابحث باسم آخر.","إضافة دين",onAdd)}
  items(shown,key={it.string("id")}){g->PersonCard(g){onOpen(g.string("id"))}}
 }
}
@Composable internal fun PersonDetails(g:JSONObject,onAdd:()->Unit,onPay:()->Unit,onScheduled:()->Unit,onDebt:(String)->Unit,onRemove:(JSONObject)->Unit){
 val received=g.string("direction")=="receivable"
 LazyColumn(Modifier.fillMaxSize().padding(horizontal=16.dp),verticalArrangement=Arrangement.spacedBy(12.dp),contentPadding=PaddingValues(top=12.dp,bottom=28.dp)){
  item{Surface(color=emerald,shape=RoundedCornerShape(24.dp)){Column(Modifier.fillMaxWidth().padding(22.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){Text(if(received)"المتبقي إلك عند "+g.string("name") else "المتبقي عليك لـ "+g.string("name"),color=Color.White);Text(money(g.num("remaining")),fontSize=30.sp,fontWeight=FontWeight.Bold,color=Color.White);Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Column{Text("إجمالي الدين",fontSize=12.sp,color=Color.White);Text(money(g.num("amount")),fontWeight=FontWeight.SemiBold,color=Color.White)};Column{Text("تم سداده",fontSize=12.sp,color=Color.White);Text(money(g.num("paid")),fontWeight=FontWeight.SemiBold,color=Color.White)}};Progress(g.optDouble("progress").toFloat(),true)}}}
  item{Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){Button(onClick=onAdd,modifier=Modifier.weight(1f)){Text("إضافة مبلغ")};OutlinedButton(onClick=onPay,modifier=Modifier.weight(1f),enabled=g.num("remaining")>0){Text(if(received)"استلام دفعة" else "تسجيل دفعة")}};TextButton(onClick=onScheduled,modifier=Modifier.fillMaxWidth()){Text("إضافة مبلغ بخطة أقساط أو تذكير")}}
  item{Section("كشف الحساب");Text("جميع المبالغ والسدادات لهذا الشخص",fontSize=12.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)}
  items(g.items("transactions"),key={it.string("id")}){p->
   val payment=p.string("kind")=="payment"
   Panel{Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){ChipText(if(payment)if(received)"استلام" else "سداد" else "دين",neutral=!payment);Text((if(payment)"− " else "+ ")+money(p.num("amount")),fontWeight=FontWeight.Bold,color=if(payment)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)};Text(p.string("date"),fontSize=12.sp,color=MaterialTheme.colorScheme.onSurfaceVariant);if(p.string("note").isNotBlank())Text(p.string("note"));if(payment)TextButton(onClick={onRemove(p)}){Text("حذف الدفعة",color=MaterialTheme.colorScheme.error)}else TextButton(onClick={onDebt(p.string("debt_id"))}){Text("تفاصيل وتعديل")}}
  }
  item{Section("تفاصيل الالتزامات")};items(g.items("debts"),key={it.string("id")}){d->Panel(Modifier.clickable{onDebt(d.string("id"))}){Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text(d.string("name"),modifier=Modifier.weight(1f));Text(money(d.num("remaining")),fontWeight=FontWeight.Bold)};Text(frequency(d.string("frequency")),fontSize=12.sp)}}
 }
}
