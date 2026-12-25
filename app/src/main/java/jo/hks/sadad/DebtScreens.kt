package jo.hks.sadad

import android.app.DatePickerDialog
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONObject
import java.time.LocalDate
import java.util.UUID

@Composable internal fun Dashboard(data:JSONObject,direction:String,onPerson:(String)->Unit,onDebt:(String)->Unit,onPay:(JSONObject)->Unit,onAdd:()->Unit,onAll:()->Unit){
 val people=data.items("people");val upcoming=data.items("upcoming")
 LazyColumn(Modifier.fillMaxSize().padding(horizontal=16.dp),verticalArrangement=Arrangement.spacedBy(12.dp),contentPadding=PaddingValues(top=12.dp,bottom=24.dp)){
 item{Surface(color=emerald,shape=RoundedCornerShape(24.dp)){Column(Modifier.fillMaxWidth().padding(22.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){Text(if(direction=="receivable")"إجمالي المتبقي إليّ" else "إجمالي المتبقي عليّ",color=Color.White);Text(money(data.num("remaining")),color=Color.White,fontSize=32.sp,fontWeight=FontWeight.Bold);Progress(data.optDouble("progress").toFloat(),true);Text(people.count{it.num("remaining")>0}.toString()+" حسابات نشطة",color=Color.White,fontSize=13.sp)}}}
 item{Row(horizontalArrangement=Arrangement.spacedBy(10.dp)){Metric("إجمالي الالتزامات",data.num("total"),"جميع المبالغ",Modifier.weight(1f));Metric("تم سداده",data.num("paid"),"مجموع الدفعات",Modifier.weight(1f),true)}}
 item{Section("الأشخاص")}
 if(people.isEmpty())item{EmptyState("لا توجد حسابات","أضف أول شخص من صفحة الديون.")}
 items(people,key={it.string("id")}){g->PersonCard(g){onPerson(g.string("id"))}}
 if(upcoming.isNotEmpty()){item{Section("الأقساط والتذكيرات","عرض الكل",onAll)};items(upcoming.take(4)){d->DueCard(d,{onDebt(d.string("debt_id"))},{onPay(d)})}}
 }
}
@Composable internal fun DueCard(d:JSONObject,onOpen:()->Unit,onPay:(()->Unit)?=null){Panel(Modifier.fillMaxWidth().clickable(onClick=onOpen)){Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){Text(d.string("name"),fontWeight=FontWeight.Bold,modifier=Modifier.weight(1f));ChipText(if(d.string("state")=="reminder")"تذكير اختياري" else dueText(d.num("days")),d.num("days")<0&&d.string("state")!="reminder")};Text(d.string("creditor")+"  •  "+d.string("due"),color=MaterialTheme.colorScheme.onSurfaceVariant,fontSize=13.sp);Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){Text(money(d.num("amount")),fontWeight=FontWeight.Bold);if(onPay!=null)TextButton(onClick=onPay){Text("تسجيل دفعة")}}}}
@Composable internal fun DebtList(debts:List<JSONObject>,onOpen:(String)->Unit,onAdd:()->Unit){
 var filter by remember{mutableStateOf("all")};var query by remember{mutableStateOf("")}
 val list=debts.filter{(filter=="all"||(filter=="active"&&it.num("remaining")>0)||(filter=="done"&&it.num("remaining")==0L))&&(it.string("name")+" "+it.string("creditor")).contains(query.trim(),ignoreCase=true)}
 LazyColumn(Modifier.fillMaxSize().padding(horizontal=16.dp),verticalArrangement=Arrangement.spacedBy(12.dp),contentPadding=PaddingValues(top=12.dp,bottom=100.dp)){
 item{Section("الديون والالتزامات","إضافة دين",onAdd);OutlinedTextField(query,{query=it},placeholder={Text("ابحث عن دين أو جهة")},singleLine=true,modifier=Modifier.fillMaxWidth());Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){listOf("all" to "الكل","active" to "نشطة","done" to "مكتملة").forEach{(v,l)->FilterChip(selected=filter==v,onClick={filter=v},label={Text(l)})}}}
 if(list.isEmpty())item{EmptyState("لا توجد التزامات هنا","أضف دينًا جديدًا أو غيّر البحث.","إضافة دين",onAdd)}
 items(list,key={it.string("id")}){d->Panel(Modifier.fillMaxWidth().clickable{onOpen(d.string("id"))}){Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text(d.string("name"),fontWeight=FontWeight.Bold,modifier=Modifier.weight(1f));ChipText(if(d.num("remaining")==0L)"مكتمل"else"نشط")};Text(d.string("creditor"),fontSize=13.sp);Text("المتبقي "+money(d.num("remaining")),fontSize=19.sp,fontWeight=FontWeight.Bold);Progress(d.optDouble("progress").toFloat());Text(d.percent().toString()+"٪ مكتمل  •  "+frequency(d.string("frequency")),fontSize=13.sp)}}
 }
}
@Composable private fun Field(value:String,onChange:(String)->Unit,label:String,numeric:Boolean=false,lines:Int=1){OutlinedTextField(value,onChange,label={Text(label)},modifier=Modifier.fillMaxWidth(),singleLine=lines==1,minLines=lines,keyboardOptions=if(numeric)KeyboardOptions(keyboardType=KeyboardType.Decimal)else KeyboardOptions.Default)}
@Composable private fun DateField(value:String,onChange:(String)->Unit,label:String){val ctx=LocalContext.current;OutlinedButton(onClick={val d=runCatching{LocalDate.parse(value)}.getOrDefault(LocalDate.now());DatePickerDialog(ctx,{_,y,m,day->onChange(LocalDate.of(y,m+1,day).toString())},d.year,d.monthValue-1,d.dayOfMonth).show()},modifier=Modifier.fillMaxWidth()){Text(label+"  •  "+value)}}
@Composable internal fun DebtForm(existing:JSONObject?,direction:String,presetPerson:String?,onCancel:()->Unit,onSave:(JSONObject)->Unit){
 var name by remember(existing){mutableStateOf(existing?.string("name")?:"")};var creditor by remember(existing){mutableStateOf(existing?.string("creditor")?:presetPerson.orEmpty())};var amount by remember(existing){mutableStateOf(existing?.let{inputMoney(it.optLong("principal",it.num("amount")))}?:"")};var installment by remember(existing){mutableStateOf(existing?.let{inputMoney(it.num("installment"))}?:"")};var repeat by remember(existing){mutableStateOf(existing?.string("frequency")?:"open")};var start by remember(existing){mutableStateOf(existing?.string("start")?:LocalDate.now().toString())};var due by remember(existing){mutableStateOf(existing?.string("due")?.takeIf{it.isNotBlank()}?:LocalDate.now().plusMonths(1).toString())};var reminder by remember(existing){mutableStateOf(existing?.string("frequency")=="open"&&existing?.string("due").orEmpty().isNotBlank())};var notes by remember(existing){mutableStateOf(existing?.string("notes")?:"")};var error by remember{mutableStateOf("")}
 Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
 Panel{Section("معلومات الدين");Field(creditor,{creditor=it},"اسم الشخص أو الجهة");Field(name,{name=it},"سبب المبلغ (اختياري)");Field(amount,{amount=it},if(repeat=="open")"المبلغ الأول (د.أ)" else "المبلغ الإجمالي (د.أ)",true)}
 Panel{Section("طريقة السداد");FilterChip(repeat=="open",{repeat="open"},label={Text("حساب مفتوح (بدون موعد)")});if(repeat=="open")Text("أضف أي مبالغ جديدة وتسديدات لنفس الشخص وقت ما بدك، بدون قسط أو تاريخ استحقاق.",fontSize=13.sp,color=MaterialTheme.colorScheme.onSurfaceVariant);Row(horizontalArrangement=Arrangement.spacedBy(5.dp)){listOf("monthly","weekly","once").forEach{v->FilterChip(repeat==v,{repeat=v},label={Text(frequency(v),fontSize=12.sp)})}};Row(horizontalArrangement=Arrangement.spacedBy(5.dp)){listOf("quarterly","yearly").forEach{v->FilterChip(repeat==v,{repeat=v},label={Text(frequency(v))})}};if(repeat!="once"&&repeat!="open")Field(installment,{installment=it},"قيمة القسط (د.أ)",true);DateField(start,{start=it},"تاريخ المبلغ الأول");if(repeat!="open")DateField(due,{due=it},"أول استحقاق")else{Row(verticalAlignment=Alignment.CenterVertically){Text("تذكير اختياري",modifier=Modifier.weight(1f));Switch(reminder,{reminder=it})};if(reminder)DateField(due,{due=it},"موعد التذكير")}}
 Panel{Section("ملاحظات");Field(notes,{notes=it},"تفاصيل اختيارية",lines=3)}
 if(error.isNotEmpty())Text(error,color=MaterialTheme.colorScheme.error)
 Button(onClick={try{val a=NativeCore.amount(amount);val p=when(repeat){"open"->0L;"once"->a;else->{require(installment.isNotBlank()){"أدخل قيمة القسط أو اختر حساب مفتوح"};NativeCore.amount(installment)}};require(creditor.isNotBlank()&&a>0&&(repeat=="open"||p in 1..a)){"أدخل اسم الشخص والمبلغ"};onSave(JSONObject().put("id",existing?.string("id")?:UUID.randomUUID().toString()).put("direction",existing?.string("direction")?:direction).put("name",name.trim().ifBlank{"دين"}).put("creditor",creditor.trim()).put("amount",a).put("installment",p).put("frequency",repeat).put("start",start).put("due",if(repeat=="open"&&!reminder)"" else due).put("notes",notes).put("payments",existing?.optJSONArray("payments")?:org.json.JSONArray()))}catch(e:Exception){error=e.message?:"تحقق من البيانات"}},modifier=Modifier.fillMaxWidth().height(52.dp)){Text("حفظ الدين")};TextButton(onClick=onCancel,modifier=Modifier.fillMaxWidth()){Text("إلغاء")}
 }
}
@Composable internal fun DebtDetails(d:JSONObject,onPay:()->Unit,onEdit:()->Unit,onDelete:()->Unit,onDeletePayment:(JSONObject)->Unit,onAdvance:()->Unit,onDeleteAdvance:(JSONObject)->Unit){
 val open=d.string("frequency")=="open"
 LazyColumn(Modifier.fillMaxSize().padding(horizontal=16.dp),verticalArrangement=Arrangement.spacedBy(12.dp),contentPadding=PaddingValues(top=12.dp,bottom=28.dp)){
 item{Surface(color=emerald,shape=RoundedCornerShape(24.dp)){Column(Modifier.fillMaxWidth().padding(22.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){Text("الرصيد المتبقي",color=Color.White);Text(money(d.num("remaining")),fontSize=30.sp,fontWeight=FontWeight.Bold,color=Color.White);Progress(d.optDouble("progress").toFloat(),true);Text("تم سداد "+money(d.num("paid"))+" من "+money(d.num("amount")),color=Color.White)}}}
 item{Panel{Section(if(open)"حساب مفتوح" else "خطة السداد");if(open){Text("بدون موعد أو قسط إلزامي",color=MaterialTheme.colorScheme.onSurfaceVariant);Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){OutlinedButton(onClick=onAdvance,modifier=Modifier.weight(1f)){Text("إضافة مبلغ")};Button(onClick=onPay,enabled=d.num("remaining")>0,modifier=Modifier.weight(1f)){Text("تسجيل دفعة")}}}else{Text("قيمة القسط: "+money(d.num("installment")));Text("التكرار: "+frequency(d.string("frequency")));Text("تاريخ البداية: "+d.string("start"));Text("الأقساط المكتملة: "+d.num("installments_paid")+" من "+d.num("installments_total"));if(d.string("notes").isNotBlank())Text(d.string("notes"));Button(onClick=onPay,enabled=d.num("remaining")>0,modifier=Modifier.fillMaxWidth()){Text("تسجيل دفعة")}}}}
 if(!open||d.items("upcoming").isNotEmpty()){item{Section("الاستحقاقات والتذكيرات")};items(d.items("upcoming")){DueCard(it,{},{onPay()})}}
 item{Section(if(open)"حركات الحساب" else "سجل الدفعات")}
 if(open){
  val moves=(listOf("initial" to JSONObject().put("id","initial").put("amount",d.optLong("principal",d.num("amount"))).put("date",d.string("start")).put("note",d.string("notes")))+d.items("advances").map{"advance" to it}+d.items("payments").map{"payment" to it}).sortedByDescending{it.second.string("date")}
  items(moves,key={it.first+it.second.string("id")}){(kind,p)->Panel{Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){ChipText(if(kind=="payment")"سداد" else if(kind=="initial")"المبلغ الأول" else "مبلغ مضاف",neutral=kind!="payment");Text((if(kind=="payment")"− " else "+ ")+money(p.num("amount")),fontWeight=FontWeight.Bold,color=if(kind=="payment")MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)};Text(p.string("date"),fontSize=13.sp);if(p.string("note").isNotBlank())Text(p.string("note"));if(kind=="payment")TextButton(onClick={onDeletePayment(p)}){Text("حذف الدفعة",color=MaterialTheme.colorScheme.error)}else if(kind=="advance")TextButton(onClick={onDeleteAdvance(p)}){Text("حذف المبلغ",color=MaterialTheme.colorScheme.error)}}}
 }else{
  if(d.items("payments").isEmpty())item{EmptyState("لا توجد دفعات","ستظهر الدفعات المسجلة هنا.")}
  items(d.items("payments").sortedByDescending{it.string("date")},key={it.string("id")}){p->Panel{Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text(money(p.num("amount")),fontWeight=FontWeight.Bold);Text(p.string("date"))};Text(p.string("method")+"  "+p.string("note"));TextButton(onClick={onDeletePayment(p)}){Text("حذف الدفعة",color=MaterialTheme.colorScheme.error)}}}
 }
 item{Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)){OutlinedButton(onClick=onEdit,modifier=Modifier.weight(1f)){Text("تعديل")};TextButton(onClick=onDelete,modifier=Modifier.weight(1f)){Text("حذف الدين",color=MaterialTheme.colorScheme.error)}}}
 }
}
@Composable internal fun PaymentDialog(d:JSONObject,onDismiss:()->Unit,onSave:(JSONObject)->Unit){
 var amount by remember{mutableStateOf(if(d.string("frequency")=="open")"" else inputMoney(d.items("upcoming").firstOrNull()?.num("amount")?:d.num("remaining")))};var date by remember{mutableStateOf(LocalDate.now().toString())};var method by remember{mutableStateOf("نقدًا")};var note by remember{mutableStateOf("")};var error by remember{mutableStateOf("")}
 AlertDialog(onDismissRequest=onDismiss,title={Text("تسجيل دفعة")},text={Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(9.dp)){Text(d.string("name")+" • المتبقي "+money(d.num("remaining")));Field(amount,{amount=it},"قيمة الدفعة",true);DateField(date,{date=it},"تاريخ الدفع");Row(horizontalArrangement=Arrangement.spacedBy(5.dp)){listOf("نقدًا","تحويل","أخرى").forEach{m->FilterChip(method==m,{method=m},label={Text(m,fontSize=12.sp)})}};Field(note,{note=it},"ملاحظات",lines=2);if(error.isNotEmpty())Text(error,color=MaterialTheme.colorScheme.error)}},confirmButton={Button(onClick={try{val a=NativeCore.amount(amount);require(a>0&&a<=d.num("remaining")){"الدفعة تتجاوز المتبقي أو غير صحيحة"};onSave(JSONObject().put("id",UUID.randomUUID().toString()).put("amount",a).put("date",date).put("recorded_at",System.currentTimeMillis()).put("method",method).put("note",note))}catch(e:Exception){error=e.message?:"تحقق من القيمة"}}){Text("تسجيل")}},dismissButton={TextButton(onClick=onDismiss){Text("إلغاء")}})
}

@Composable internal fun AdvanceDialog(d:JSONObject,onDismiss:()->Unit,onSave:(JSONObject)->Unit){
 var amount by remember{mutableStateOf("")};var date by remember{mutableStateOf(LocalDate.now().toString())};var note by remember{mutableStateOf("")};var error by remember{mutableStateOf("")}
 AlertDialog(onDismissRequest=onDismiss,title={Text("إضافة مبلغ للحساب")},text={Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(9.dp)){Text(d.string("name")+" • الرصيد الحالي "+money(d.num("remaining")));Field(amount,{amount=it},"المبلغ الجديد (د.أ)",true);DateField(date,{date=it},"تاريخ المبلغ");Field(note,{note=it},"السبب أو تفاصيل المبلغ",lines=2);if(error.isNotEmpty())Text(error,color=MaterialTheme.colorScheme.error)}},confirmButton={Button(onClick={try{val a=NativeCore.amount(amount);onSave(JSONObject().put("id",UUID.randomUUID().toString()).put("amount",a).put("date",date).put("note",note))}catch(e:Exception){error=e.message?:"أدخل مبلغًا صالحًا"}}){Text("إضافة")}},dismissButton={TextButton(onClick=onDismiss){Text("إلغاء")}})
}
