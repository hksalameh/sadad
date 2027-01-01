package jo.hks.sadad
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONObject
@Composable private fun SettingRow(title:String,description:String,onClick:()->Unit){Panel(Modifier.fillMaxWidth().clickable(onClick=onClick)){Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text(title,fontWeight=FontWeight.SemiBold);Text(description,fontSize=12.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)};Text("‹",fontSize=25.sp,color=MaterialTheme.colorScheme.primary)}}}
@Composable private fun ToggleRow(title:String,description:String,value:Boolean,onChange:(Boolean)->Unit){Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text(title,fontWeight=FontWeight.SemiBold);Text(description,fontSize=12.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)};Switch(checked=value,onCheckedChange=onChange)}}
@Composable internal fun SettingsScreen(app:MainActivity,onReminders:()->Unit,onBackup:()->Unit){
 LazyColumn(Modifier.fillMaxSize().padding(horizontal=16.dp),verticalArrangement=Arrangement.spacedBy(12.dp),contentPadding=PaddingValues(vertical=12.dp)){
 item{Section("الإعدادات");Text("خصص تجربتك وحافظ على بياناتك",color=MaterialTheme.colorScheme.onSurfaceVariant)}
 item{Panel{Section("المظهر");Row(horizontalArrangement=Arrangement.spacedBy(5.dp)){listOf("system" to "تلقائي","light" to "نهاري","dark" to "ليلي").forEach{(v,l)->FilterChip(app.theme==v,{app.setAppearance(v)},label={Text(l,fontSize=12.sp)})}};HorizontalDivider();Text("العملة");Text("الدينار الأردني (JOD) • ثلاثة منازل عشرية",fontSize=13.sp)}}
 item{Panel{Section("الأمان والخصوصية");ToggleRow("قفل التطبيق","بصمة الإصبع أو قفل الهاتف بعد دقيقة بالخلفية",app.lockEnabled,app::toggleLock);Text("البيانات المالية مشفرة على جهازك.",fontSize=13.sp)}}
 item{SettingRow("النسخ الاحتياطي والاستعادة","حفظ نسخة مشفرة واختيار Google Drive أو مزود ملفات",onBackup)}
 item{SettingRow("التنبيهات والتذكيرات","متابعة الاستحقاقات وضبط التنبيه اليومي",onReminders)}
 item{Panel{Section("حول سداد");val version=remember(app){runCatching{app.packageManager.getPackageInfo(app.packageName,0).versionName}.getOrNull().orEmpty().ifBlank{"غير معروف"}};Text("الإصدار "+version);Text("Haitham Salameh | 2027",fontSize=13.sp,color=MaterialTheme.colorScheme.onSurfaceVariant);Text("لا حساب إجباري ولا خادم للبيانات المالية. النسخ الاحتياطي اختياري ومشفر.",fontSize=13.sp)}}
 }}
@Composable internal fun BackupScreen(app:MainActivity){
 var period by remember{mutableStateOf(BackupManager.prefs(app).getString("backup_period","daily")?:"daily")}
 var wifi by remember{mutableStateOf(BackupManager.prefs(app).getBoolean("backup_wifi",true))}
 fun update(){BackupManager.prefs(app).edit().putString("backup_period",period).putBoolean("backup_wifi",wifi).apply();BackupManager.schedule(app)}
 LazyColumn(Modifier.fillMaxSize().padding(horizontal=16.dp),verticalArrangement=Arrangement.spacedBy(12.dp),contentPadding=PaddingValues(vertical=12.dp)){
 item{Panel{Section("حالة النسخ الاحتياطي");ChipText(if(app.autoBackup)"تلقائي مفعّل"else"يدوي",neutral=!app.autoBackup);Text(app.backupStatus,fontWeight=FontWeight.SemiBold);Text("AES-256-GCM • "+app.ledger.items("debts").size+" التزام",fontSize=13.sp);Text("الملف المشفر لا يمكن فتحه دون كلمة مرور النسخة.",fontSize=13.sp)}}
 item{Panel{Section("النسخ الاحتياطي");Button(onClick={app.backupDialog="manual"},enabled=app.loadError==null,modifier=Modifier.fillMaxWidth()){Text("إنشاء نسخة الآن")};Text("اختر Google Drive من نافذة حفظ الملفات إن كان متاحًا على جهازك.",fontSize=12.sp);ToggleRow("نسخ تلقائي","يُحدث ملفًا مشفرًا أو ينشئ نسخًا في مجلد",app.autoBackup){if(it)app.backupDialog="document"else app.disableAuto()};if(!app.autoBackup){OutlinedButton(onClick={app.backupDialog="document"},modifier=Modifier.fillMaxWidth()){Text("ربط ملف النسخ التلقائي (Google Drive)")};OutlinedButton(onClick={app.backupDialog="folder"},modifier=Modifier.fillMaxWidth()){Text("اختيار مجلد لنسخ متعددة")}};Text("التكرار");Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){listOf("daily" to "يومي","weekly" to "أسبوعي","monthly" to "شهري").forEach{(v,l)->FilterChip(period==v,{period=v;update()},label={Text(l,fontSize=12.sp)})}};ToggleRow("عبر شبكة غير محدودة فقط","يفضل Wi-Fi لتوفير بيانات الهاتف",wifi){wifi=it;update()};if(app.autoBackup)OutlinedButton(onClick=app::runAuto,modifier=Modifier.fillMaxWidth()){Text("نسخ إلى المجلد المحدد الآن")}}}
 item{Panel{Section("استعادة البيانات");Text("اختر نسخة سداد المشفرة. تُعرض معاينة قبل استبدال البيانات، وتبقى النسخة السابقة محليًا للتراجع.",fontSize=13.sp);OutlinedButton(onClick=app::requestRestore,modifier=Modifier.fillMaxWidth()){Text("استعادة نسخة")};if(app.canUndo)TextButton(onClick=app::undoRestore){Text("التراجع عن آخر استعادة")}}}
 }}
@Composable internal fun ReminderScreen(data:JSONObject,enabled:Boolean,onToggle:(Boolean)->Unit,onOpen:(String)->Unit){
 val due=data.items("upcoming"); val late=due.filter{it.string("state")=="overdue"};val upcoming=due.filter{it.string("state")!="overdue"}
 LazyColumn(Modifier.fillMaxSize().padding(horizontal=16.dp),verticalArrangement=Arrangement.spacedBy(12.dp),contentPadding=PaddingValues(vertical=12.dp)){
 item{Panel{ToggleRow("التذكيرات اليومية","تنبيه عند وجود أقساط متأخرة أو خلال 3 أيام، حوالي التاسعة صباحًا",enabled,onToggle)}}
 item{Section("الدفعات المتأخرة ("+late.size+")")};if(late.isEmpty())item{EmptyState("لا توجد دفعات متأخرة","ستظهر الاستحقاقات المتأخرة هنا.")};items(late){DueCard(it,{onOpen(it.string("debt_id"))})}
 item{Section("الاستحقاقات القادمة")};if(upcoming.isEmpty())item{EmptyState("لا توجد استحقاقات قادمة","أضف التزاماتك لتظهر مواعيدها.")};items(upcoming){DueCard(it,{onOpen(it.string("debt_id"))})}
 }}
@Composable internal fun Reports(data:JSONObject){
 var range by remember{mutableIntStateOf(6)};var selected by remember{mutableStateOf("")}
 val months=data.items("months").takeLast(range);val max=months.maxOfOrNull{it.num("paid")}?.coerceAtLeast(1)?:1L;val total=data.num("remaining"); val debts=data.items("people").filter{it.num("remaining")>0}.sortedByDescending{it.num("remaining")}
 LazyColumn(Modifier.fillMaxSize().padding(horizontal=16.dp),verticalArrangement=Arrangement.spacedBy(12.dp),contentPadding=PaddingValues(vertical=12.dp)){
 item{Section("التقارير");Text("تابع سدادك وتوزيع التزاماتك",color=MaterialTheme.colorScheme.onSurfaceVariant);Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){FilterChip(range==6,{range=6;selected=""},label={Text("٦ أشهر")});FilterChip(range==12,{range=12;selected=""},label={Text("سنة")})}}
 item{Row(horizontalArrangement=Arrangement.spacedBy(10.dp)){Metric("تم سداده",data.num("paid"),"من جميع الديون",Modifier.weight(1f),true);Metric("المتبقي",total,"الرصيد الحالي",Modifier.weight(1f))}}
 item{Panel{Section("الدفعات الشهرية");Text(selected.takeIf{it.isNotEmpty()}?.let{s->months.firstOrNull{it.string("month")==s}?.let{it.string("month")+" • "+money(it.num("paid"))}}?:"إجمالي الفترة: "+money(months.sumOf{it.num("paid")}),fontWeight=FontWeight.Bold);Row(Modifier.fillMaxWidth().height(155.dp),horizontalArrangement=Arrangement.spacedBy(3.dp),verticalAlignment=Alignment.Bottom){months.forEach{m->Column(Modifier.weight(1f).clickable{selected=m.string("month")},horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Bottom){Box(Modifier.fillMaxWidth(.72f).height((110f*m.num("paid").toFloat()/max.toFloat()).coerceAtLeast(3f).dp).background(if(selected==m.string("month"))MaterialTheme.colorScheme.primary else emerald.copy(alpha=.65f),RoundedCornerShape(topStart=6.dp,topEnd=6.dp)));Text(m.string("month").takeLast(2),fontSize=10.sp)}}}}}
 item{Section("توزيع الرصيد المتبقي")};if(debts.isEmpty())item{EmptyState("لا يوجد رصيد متبقٍ","ستظهر هنا الالتزامات النشطة.")};items(debts){d->Panel{Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text(d.string("name"),modifier=Modifier.weight(1f),fontWeight=FontWeight.SemiBold);Text(money(d.num("remaining")))};Progress((d.num("remaining").toDouble()/total.coerceAtLeast(1)).toFloat())}}
 item{Section("آخر الدفعات")};val history=data.items("history").take(20);if(history.isEmpty())item{EmptyState("لا توجد دفعات مسجلة","ابدأ بتسجيل أول دفعة.")};items(history){p->Panel{Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text(p.string("name"),modifier=Modifier.weight(1f));Text(money(p.num("amount")),fontWeight=FontWeight.Bold)};Text(p.string("date")+" • "+p.string("method"),fontSize=13.sp)}}
 }}
