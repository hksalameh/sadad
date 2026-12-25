package jo.hks.sadad
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

internal val emerald=Color(0xFF0D7C59)
internal val paper=Color(0xFFFCF9F4)
private val plex=FontFamily(Font(R.font.plex_regular),Font(R.font.plex_semibold,FontWeight.SemiBold),Font(R.font.plex_bold,FontWeight.Bold))
private val light=lightColorScheme(primary=Color(0xFF006144),onPrimary=Color.White,primaryContainer=emerald,onPrimaryContainer=Color.White,secondaryContainer=Color(0xFFD4FAE4),onSecondaryContainer=Color(0xFF153628),background=paper,onBackground=Color(0xFF1C1C19),surface=paper,onSurface=Color(0xFF1C1C19),surfaceVariant=Color(0xFFD9E5DD),onSurfaceVariant=Color(0xFF3E4943),outline=Color(0xFFBDC9C1),error=Color(0xFFBA1A1A))
private val dark=darkColorScheme(primary=Color(0xFF7BD9AF),onPrimary=Color(0xFF003826),primaryContainer=emerald,onPrimaryContainer=Color(0xFFE2FFF0),secondaryContainer=Color(0xFF2C4D3E),onSecondaryContainer=Color(0xFFD4FAE4),background=Color(0xFF131411),onBackground=Color(0xFFE5E2DD),surface=Color(0xFF131411),onSurface=Color(0xFFE5E2DD),surfaceVariant=Color(0xFF3E4943),onSurfaceVariant=Color(0xFFBDC9C1),outline=Color(0xFF52625A),error=Color(0xFFFFB4AB))
internal fun money(v:Long):String=DecimalFormat("#,##0.000",DecimalFormatSymbols(Locale.US)).format(BigDecimal(v).movePointLeft(3))+" د.أ"
internal fun inputMoney(v:Long)=BigDecimal(v).movePointLeft(3).toPlainString()
internal fun JSONObject.items(k:String):List<JSONObject>{val a=optJSONArray(k)?:return emptyList();return (0 until a.length()).mapNotNull{a.optJSONObject(it)}}
internal fun JSONObject.string(k:String)=optString(k,"")
internal fun JSONObject.num(k:String)=optLong(k,0)
internal fun JSONObject.percent():Int=(optDouble("progress",0.0).coerceIn(0.0,1.0)*100).toInt()
internal fun frequency(s:String)=when(s){"open"->"حساب مفتوح";"weekly"->"أسبوعي";"quarterly"->"ربع سنوي";"yearly"->"سنوي";"once"->"دفعة واحدة";else->"شهري"}
internal fun dueText(days:Long)=when{days<0->"متأخر "+(-days)+" يوم";days==0L->"يستحق اليوم";days<=3->"يستحق خلال "+days+" يوم";else->"بعد "+days+" يوم"}

@Composable private fun SadadTheme(mode:String,content:@Composable ()->Unit){
 val night=mode=="dark"||(mode=="system"&&isSystemInDarkTheme());val t=Typography()
 val typography=t.copy(displayLarge=t.displayLarge.copy(fontFamily=plex),headlineLarge=t.headlineLarge.copy(fontFamily=plex,fontWeight=FontWeight.Bold),headlineMedium=t.headlineMedium.copy(fontFamily=plex,fontWeight=FontWeight.Bold),titleLarge=t.titleLarge.copy(fontFamily=plex,fontWeight=FontWeight.SemiBold),titleMedium=t.titleMedium.copy(fontFamily=plex,fontWeight=FontWeight.SemiBold),titleSmall=t.titleSmall.copy(fontFamily=plex),bodyLarge=t.bodyLarge.copy(fontFamily=plex),bodyMedium=t.bodyMedium.copy(fontFamily=plex),bodySmall=t.bodySmall.copy(fontFamily=plex),labelLarge=t.labelLarge.copy(fontFamily=plex,fontWeight=FontWeight.SemiBold),labelMedium=t.labelMedium.copy(fontFamily=plex))
 CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl){MaterialTheme(colorScheme=if(night)dark else light,typography=typography,content=content)}
}
@Composable internal fun Section(title:String,action:String?=null,onAction:()->Unit={}){
 Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){Text(title,style=MaterialTheme.typography.titleLarge,modifier=Modifier.weight(1f));if(action!=null)TextButton(onClick=onAction){Text(action)}}
}
@Composable internal fun Panel(modifier:Modifier=Modifier,content:@Composable ColumnScope.()->Unit){
 val c=MaterialTheme.colorScheme;Surface(modifier.fillMaxWidth(),shape=RoundedCornerShape(22.dp),color=if(c.background==paper)Color.White else Color(0xFF1C1C19),border=androidx.compose.foundation.BorderStroke(1.dp,c.outline.copy(alpha=.55f))){Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(9.dp),content=content)}
}
@Composable internal fun ChipText(text:String,problem:Boolean=false,neutral:Boolean=false){val c=MaterialTheme.colorScheme;Surface(shape=RoundedCornerShape(50),color=when{problem->c.error.copy(alpha=.14f);neutral->c.surfaceVariant.copy(alpha=.65f);else->c.secondaryContainer}){Text(text,Modifier.padding(horizontal=10.dp,vertical=4.dp),fontSize=12.sp,color=when{problem->c.error;neutral->c.onSurfaceVariant;else->c.onSecondaryContainer})}}
@Composable internal fun Progress(p:Float,white:Boolean=false){
 val c=MaterialTheme.colorScheme;Box(Modifier.fillMaxWidth().height(8.dp).background(if(white)Color.White.copy(alpha=.24f) else c.outline.copy(alpha=.45f),RoundedCornerShape(9.dp))){Box(Modifier.fillMaxWidth(p.coerceIn(0f,1f)).fillMaxHeight().background(if(white)Color(0xFFD4FAE4)else c.primary,RoundedCornerShape(9.dp)))}
}
@Composable internal fun Metric(title:String,amount:Long,caption:String,modifier:Modifier=Modifier,green:Boolean=false){Panel(modifier){Text(title,style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant);Text(money(amount),fontWeight=FontWeight.Bold,fontSize=18.sp,color=if(green)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface);Text(caption,style=MaterialTheme.typography.bodySmall)}}
@Composable internal fun EmptyState(title:String,sub:String,button:String?=null,action:()->Unit={}){Panel{Icon(Icons.Default.Info,null,tint=MaterialTheme.colorScheme.primary,modifier=Modifier.size(32.dp));Text(title,style=MaterialTheme.typography.titleMedium);Text(sub,color=MaterialTheme.colorScheme.onSurfaceVariant);if(button!=null)Button(onClick=action){Text(button)}}}
@Composable private fun Header(title:String,subtitle:String,onBack:(()->Unit)?=null,onBell:(()->Unit)?=null,onTheme:()->Unit){
 Surface(color=MaterialTheme.colorScheme.background,modifier=Modifier.statusBarsPadding()){Row(Modifier.fillMaxWidth().padding(horizontal=16.dp,vertical=12.dp),verticalAlignment=Alignment.CenterVertically){if(onBack!=null){IconButton(onClick=onBack){Icon(Icons.Default.ArrowBack,"رجوع")}}else{Surface(color=emerald,shape=RoundedCornerShape(14.dp)){Icon(Icons.Default.Check,"سداد",tint=Color.White,modifier=Modifier.padding(10.dp).size(22.dp))};Spacer(Modifier.width(10.dp))};Column(Modifier.weight(1f)){Text(title,style=MaterialTheme.typography.titleLarge);Text(subtitle,fontSize=12.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)};IconButton(onClick=onTheme){Text("◐",fontSize=23.sp)};if(onBell!=null)IconButton(onClick=onBell){Icon(Icons.Default.Notifications,"التنبيهات")}}}
}

@Composable fun SadadApp(app:MainActivity){
 val night=app.theme=="dark"||(app.theme=="system"&&isSystemInDarkTheme())
 SideEffect{androidx.core.view.WindowCompat.getInsetsController(app.window,app.window.decorView).apply{isAppearanceLightStatusBars=!night;isAppearanceLightNavigationBars=!night}}
 SadadTheme(app.theme){
  if(app.locked){Surface(Modifier.fillMaxSize()){Column(Modifier.padding(28.dp).fillMaxSize(),verticalArrangement=Arrangement.Center,horizontalAlignment=Alignment.CenterHorizontally){Surface(color=emerald,shape=RoundedCornerShape(24.dp)){Icon(Icons.Default.Check,null,tint=Color.White,modifier=Modifier.padding(24.dp).size(48.dp))};Spacer(Modifier.height(20.dp));Text("سداد",style=MaterialTheme.typography.headlineLarge);Text("بياناتك محمية");Spacer(Modifier.height(24.dp));Button(onClick={app.authenticate()}){Text("فتح ببصمة أو قفل الهاتف")}}};return@SadadTheme}
  var tab by remember{mutableIntStateOf(0)};var direction by remember{mutableStateOf("payable")};var screen by remember{mutableStateOf("main")};var selectedId by remember{mutableStateOf("")};var personId by remember{mutableStateOf("")};var detailOrigin by remember{mutableStateOf("person")};var presetPerson by remember{mutableStateOf<String?>(null)};var editDebt by remember{mutableStateOf<JSONObject?>(null)}
  var payDebt by remember{mutableStateOf<JSONObject?>(null)};var payPerson by remember{mutableStateOf<JSONObject?>(null)};var advanceDebt by remember{mutableStateOf<JSONObject?>(null)};var advancePerson by remember{mutableStateOf<JSONObject?>(null)};var chooseAdd by remember{mutableStateOf(false)};var sharePerson by remember{mutableStateOf<JSONObject?>(null)};var renamePerson by remember{mutableStateOf<JSONObject?>(null)}
  var confirm by remember{mutableStateOf<(() -> Unit)?>(null)};var confirmTitle by remember{mutableStateOf("")}
  fun summary()=app.summary.optJSONObject("directions")?.optJSONObject(direction)?:app.summary
  val data=summary();val debts=data.items("debts");val people=data.items("people");val current=debts.firstOrNull{it.string("id")==selectedId};val person=people.firstOrNull{it.string("id")==personId}
  fun detail(id:String){detailOrigin=if(screen=="person_debts")"person_debts" else "person";selectedId=id;personId=debts.firstOrNull{it.string("id")==id}?.string("person_id")?:personId;screen="detail"}
  fun showPerson(id:String){personId=id;screen="person"}
  fun newForm(name:String?=null){editDebt=null;presetPerson=name;screen="form"}
  fun add(){if(people.isEmpty())newForm()else chooseAdd=true}
  fun ask(title:String,action:()->Unit){confirmTitle=title;confirm=action}
  fun back(){screen=when(screen){"form"->if(editDebt!=null&&current!=null)"detail" else if(person!=null&&presetPerson!=null)"person" else "main";"detail"->if(person!=null)detailOrigin else "main";"person_debts","person_payments"->"person";else->"main"}}
  fun removePayment(p:JSONObject,d:JSONObject?=null){ask("حذف الدفعة وتصحيح الرصيد بالكامل؟"){
     val pid=p.optString("payment_id",p.string("id"));if(pid.startsWith("group-"))app.mutate("delete_person_payment",JSONObject().put("person_id",d?.string("person_id")?:personId).put("payment_id",pid))
     else app.mutate("delete_payment",JSONObject().put("debt_id",d?.string("id")?:p.string("debt_id")).put("payment_id",pid))
  }}
  LaunchedEffect(app.showReminders){if(app.showReminders){direction="payable";screen="reminders";app.showReminders=false}}
  BackHandler(screen!="main"){back()}
  Scaffold(containerColor=MaterialTheme.colorScheme.background,topBar={Column{
   Header(when(screen){"form"->if(editDebt==null)"إضافة دين جديد" else "تعديل الدين";"person"->person?.string("name")?:"حساب الشخص";"person_debts"->"تفاصيل الديون";"person_payments"->"تفاصيل الدفعات";"detail"->current?.string("name")?:"تفاصيل الدين";"reminders"->"التنبيهات والتذكيرات";"backup"->"النسخ الاحتياطي والاستعادة";else->"سداد"},when(screen){"form"->"أدخل الشخص والمبلغ وتاريخ الحركة";"person"->if(direction=="receivable")"ديون إليّ" else "ديون عليّ";"person_debts","person_payments"->person?.string("name")?:"";"detail"->current?.let{it.string("creditor")+" • "+frequency(it.string("frequency"))}?:"";"reminders"->"الأقساط والتذكيرات الاختيارية";"backup"->"حفظ واسترجاع بيانات سداد بأمان";else->"حسابات الأشخاص والسداد"},onBack=if(screen=="main")null else { {back()} },onBell=if(screen=="main"){ {screen="reminders"} }else null,onTheme={app.setAppearance(if(app.theme=="dark")"light" else "dark")})
   if(screen=="main"&&tab!=3)DirectionPicker(direction){direction=it;personId="";selectedId=""}
  }},
   bottomBar={if(screen=="main")NavigationBar(containerColor=MaterialTheme.colorScheme.background){listOf("الرئيسية","الديون","التقارير","الإعدادات").forEachIndexed{i,label->val icons=listOf(Icons.Default.Home,Icons.Default.List,Icons.Default.Info,Icons.Default.Settings);NavigationBarItem(selected=i==tab,onClick={tab=i},icon={Icon(icons[i],label)},label={Text(label,fontSize=12.sp)})}}},
   floatingActionButton={}
  ){padding->Box(Modifier.fillMaxSize().padding(padding)){
   if(app.loadError!=null&&screen!="backup"&&!(screen=="main"&&tab==3)){Column(Modifier.padding(16.dp)){EmptyState("البيانات محمية",app.loadError!!,"استعادة نسخة"){screen="backup";tab=3}}}
   else when(screen){
    "form"->DebtForm(editDebt,direction,presetPerson,onCancel={back()},onSave={v->if(app.mutate(if(editDebt==null)"add_debt" else "edit_debt",JSONObject().put("debt",v))){
      val updated=summary().items("debts").firstOrNull{it.string("id")==v.string("id")};selectedId=v.string("id");personId=updated?.string("person_id")?:personId
      app.toast("تم حفظ المبلغ وتحديث حساب الشخص");screen=if(editDebt!=null)"detail" else "person";presetPerson=null
    }})
    "person"->if(person!=null)PersonDetails(person,{advancePerson=person},{payPerson=person},{newForm(person.string("name"))},{screen="person_debts"},{screen="person_payments"},{sharePerson=person},{renamePerson=person})else Column(Modifier.padding(16.dp)){EmptyState("الحساب غير موجود","ارجع إلى قائمة الأشخاص","الرجوع"){screen="main"}}
    "person_debts","person_payments"->if(person!=null)PersonTransactions(person,screen=="person_payments",::detail,{p->removePayment(p)})else Column(Modifier.padding(16.dp)){EmptyState("الحساب غير موجود","ارجع لقائمة الديون","رجوع"){screen="main"}}
    "detail"->if(current!=null)DebtDetails(current,{payDebt=current},{editDebt=current;presetPerson=null;screen="form"},{ask("حذف هذا الالتزام وسجل دفعاته؟"){if(app.mutate("delete_debt",JSONObject().put("debt_id",selectedId)))screen="person"}},{p->removePayment(p,current)},{advanceDebt=current},{a->ask("حذف هذا المبلغ وتصحيح الرصيد؟"){app.mutate("delete_advance",JSONObject().put("debt_id",selectedId).put("advance_id",a.string("id")))}})else Column(Modifier.padding(16.dp)){EmptyState("الدين غير موجود","ارجع إلى الحساب","الرجوع"){back()}}
    "reminders"->ReminderScreen(data,app.remindersEnabled,{app.toggleReminders(it)},::detail)
    "backup"->BackupScreen(app)
    else->when(tab){0->Dashboard(data,direction,::showPerson,::detail,{d->payDebt=debts.firstOrNull{it.string("id")==d.string("debt_id")}},::add,{screen="reminders"});1->PeopleList(people,::showPerson,::add);2->Reports(data);3->SettingsScreen(app,{screen="reminders"},{screen="backup"})}
   }
  }}
  if(chooseAdd)AlertDialog(onDismissRequest={chooseAdd=false},title={Text("لأي شخص هذا الدين؟")},text={Column(Modifier.heightIn(max=360.dp).verticalScroll(rememberScrollState())){people.forEach{g->TextButton(onClick={chooseAdd=false;personId=g.string("id");screen="person";advancePerson=g},modifier=Modifier.fillMaxWidth()){Text(g.string("name")+" • "+money(g.num("remaining")))}};OutlinedButton(onClick={chooseAdd=false;personId="";newForm()},modifier=Modifier.fillMaxWidth()){Text("شخص جديد")}}},confirmButton={TextButton(onClick={chooseAdd=false}){Text("إلغاء")}})
  payDebt?.let{d->PaymentDialog(d,onDismiss={payDebt=null}){p->if(app.mutate("add_payment",JSONObject().put("debt_id",d.string("id")).put("payment",p))){payDebt=null;app.toast("تم تسجيل الدفعة وتحديث الرصيد")}}}
  payPerson?.let{g->PaymentDialog(g,onDismiss={payPerson=null}){p->if(app.mutate("pay_person",JSONObject().put("person_id",g.string("id")).put("payment",p))){payPerson=null;app.toast("تم تسجيل الدفعة وتحديث حساب الشخص")}}}
  advanceDebt?.let{d->AdvanceDialog(d,onDismiss={advanceDebt=null}){a->if(app.mutate("add_advance",JSONObject().put("debt_id",d.string("id")).put("advance",a))){advanceDebt=null;app.toast("تم إضافة المبلغ وتحديث الرصيد")}}}
  advancePerson?.let{g->AdvanceDialog(g,onDismiss={advancePerson=null}){a->if(app.mutate("add_person_amount",JSONObject().put("person_id",g.string("id")).put("advance",a))){advancePerson=null;app.toast("تم إضافة المبلغ لنفس الحساب")}}}
  confirm?.let{action->AlertDialog(onDismissRequest={confirm=null},title={Text(confirmTitle)},text={Text("تأكد قبل المتابعة.")},confirmButton={Button(onClick={confirm=null;action()}){Text("تأكيد")}},dismissButton={TextButton(onClick={confirm=null}){Text("إلغاء")}})}
  app.backupDialog?.let{mode->PasswordDialog(mode,onDismiss={app.backupDialog=null}){password->if(mode=="restore_password")app.restore(password)else app.beginBackup(mode,password)}}
  app.restorePreview?.let{p->AlertDialog(onDismissRequest={app.cancelRestore()},title={Text("معاينة النسخة قبل الاستعادة")},text={Text("تحتوي النسخة على "+p.items("debts").size+" التزام. سيتم استبدال البيانات الحالية مع الاحتفاظ بنسخة محلية للتراجع.")},confirmButton={Button(onClick={app.confirmRestore()}){Text("استعادة")}},dismissButton={TextButton(onClick={app.cancelRestore()}){Text("إلغاء")}})}
  renamePerson?.let{g->
    var name by remember(g.string("id")){mutableStateOf(g.string("name"))}
    AlertDialog(onDismissRequest={renamePerson=null},title={Text("تعديل اسم الشخص")},text={Column(verticalArrangement=Arrangement.spacedBy(8.dp)){Text("يتغير الاسم في جميع ديون الشخص والدفعات والكشوف؛ تبقى المبالغ كما هي.");OutlinedTextField(name,{name=it},label={Text("اسم الشخص الجديد")},singleLine=true,modifier=Modifier.fillMaxWidth())}},confirmButton={Button(onClick={val first=g.items("debts").firstOrNull()?.string("id");if(app.mutate("rename_person",JSONObject().put("person_id",g.string("id")).put("name",name.trim()))){personId=summary().items("debts").firstOrNull{it.string("id")==first}?.string("person_id")?:personId;renamePerson=null;app.toast("تم تعديل اسم الحساب")}},enabled=name.isNotBlank()&&name.trim()!=g.string("name")){Text("حفظ الاسم")}},dismissButton={TextButton(onClick={renamePerson=null}){Text("إلغاء")}})
  }
  sharePerson?.let{g->AlertDialog(onDismissRequest={sharePerson=null},title={Text("مشاركة كشف حساب "+g.string("name"))},text={Column(verticalArrangement=Arrangement.spacedBy(8.dp)){Text("سيتم تضمين هذا الحساب فقط، ويمكنك اختيار الشخص الذي سترسل له الملف.");Button(onClick={sharePerson=null;app.requestStatement(g,"image")},modifier=Modifier.fillMaxWidth()){Text("مشاركة صورة الكشف")};OutlinedButton(onClick={sharePerson=null;app.requestStatement(g,"receipt")},modifier=Modifier.fillMaxWidth()){Text("إرفاق صورة التحويل مع الكشف")};OutlinedButton(onClick={sharePerson=null;app.requestStatement(g,"pdf")},modifier=Modifier.fillMaxWidth()){Text("مشاركة ملف PDF")}}},confirmButton={TextButton(onClick={sharePerson=null}){Text("إلغاء")}})}
  if(app.shareBusy)AlertDialog(onDismissRequest={},title={Text("جاري تجهيز كشف الحساب")},text={LinearProgressIndicator(Modifier.fillMaxWidth())},confirmButton={})
  if(app.busy)AlertDialog(onDismissRequest={},title={Text("جاري معالجة النسخة")},text={LinearProgressIndicator(Modifier.fillMaxWidth())},confirmButton={})
 }
}
@Composable private fun PasswordDialog(mode:String,onDismiss:()->Unit,onAccept:(String)->Unit){
 val restore=mode=="restore_password";var pass by remember{mutableStateOf("")};var confirm by remember{mutableStateOf("")}
 AlertDialog(onDismissRequest=onDismiss,title={Text(if(restore)"كلمة مرور النسخة" else "تشفير النسخة الاحتياطية")},text={Column(verticalArrangement=Arrangement.spacedBy(10.dp)){Text(if(restore)"أدخل كلمة مرور النسخة." else "اختر كلمة مرور من 6 أحرف على الأقل، ويفضّل خلط الحروف والأرقام. احتفظ بها في مكان آمن؛ لن نستطيع الاستعادة بدونها.");OutlinedTextField(pass,{pass=it},label={Text("كلمة المرور")},singleLine=true,visualTransformation=PasswordVisualTransformation(),modifier=Modifier.fillMaxWidth());if(!restore)OutlinedTextField(confirm,{confirm=it},label={Text("تأكيد كلمة المرور")},singleLine=true,visualTransformation=PasswordVisualTransformation(),modifier=Modifier.fillMaxWidth())}},confirmButton={Button(enabled=pass.codePointCount(0,pass.length)>=6&&(restore||pass==confirm),onClick={onAccept(pass)}){Text(if(restore)"تحقق"else "متابعة")}},dismissButton={TextButton(onClick=onDismiss){Text("إلغاء")}})
}
