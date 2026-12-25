package jo.hks.sadad

import android.Manifest
import android.app.KeyguardManager
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.biometrics.BiometricPrompt
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.SystemClock
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.time.LocalDate

class MainActivity:ComponentActivity() {
    private lateinit var store:LedgerStore
    private val prefs by lazy{BackupManager.prefs(this)}
    var ledger by mutableStateOf(JSONObject().put("version",1).put("debts",org.json.JSONArray()))
        private set
    var summary by mutableStateOf(JSONObject())
        private set
    var loadError by mutableStateOf<String?>(null)
        private set
    var theme by mutableStateOf("system")
        private set
    var locked by mutableStateOf(false)
        private set
    var lockEnabled by mutableStateOf(false)
        private set
    var busy by mutableStateOf(false)
        private set
    var shareBusy by mutableStateOf(false)
        private set
    var autoBackup by mutableStateOf(false)
        private set
    var backupStatus by mutableStateOf("")
        private set
    var remindersEnabled by mutableStateOf(true)
        private set
    var backupDialog by mutableStateOf<String?>(null)
    var restorePreview by mutableStateOf<JSONObject?>(null)
        private set
    var showReminders by mutableStateOf(false)
    var canUndo by mutableStateOf(false)
        private set
    private var restoreUri:Uri?=null
    private var pendingPassword:String?=null
    private var pendingMode:String?=null
    private var backgroundAt=0L
    private val authLauncher=registerForActivityResult(ActivityResultContracts.StartActivityForResult()){if(it.resultCode==RESULT_OK)locked=false}
    private val picker=registerForActivityResult(ActivityResultContracts.StartActivityForResult()){ result ->
        val mode=pendingMode;val password=pendingPassword;pendingPassword=null;pendingMode=null
        val uri=result.data?.data
        if(result.resultCode!=RESULT_OK||uri==null)return@registerForActivityResult
        when(mode){
            "restore"->{restoreUri=uri;backupDialog="restore_password"}
            "manual"->if(password!=null)runBackground({BackupManager.write(this,uri,BackupManager.encrypted(this,password));Unit},{toast("تم حفظ نسخة مشفرة والتحقق منها")})
            "folder","document"->if(password!=null){
                try{
                    val flags=(result.data?.flags?:0) and (Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
                    require(flags and Intent.FLAG_GRANT_WRITE_URI_PERMISSION!=0){"المجلد لا يسمح بالكتابة"}
                    contentResolver.takePersistableUriPermission(uri,flags)
                    if(mode=="document")BackupManager.chooseDocument(this,uri,password)else BackupManager.chooseFolder(this,uri,password)
                    autoBackup=true
                    runBackground({try{BackupManager.auto(this);Unit}catch(e:Exception){BackupManager.failed(this,e);throw e}},{toast("تم تفعيل النسخ التلقائي وحفظ أول نسخة")})
                }catch(e:Exception){toast(e.message?:"تعذر ربط المجلد")}
            }
        }
    }
    private var pendingStatement:JSONObject?=null
    private val receiptPicker=registerForActivityResult(ActivityResultContracts.OpenDocument()){uri->
        val person=pendingStatement;pendingStatement=null
        if(uri!=null&&person!=null)shareStatement(person,false,uri)
    }
    fun requestStatement(person:JSONObject,mode:String){
        if(loadError!=null||locked||shareBusy)return
        val snapshot=JSONObject(person.toString())
        if(mode=="receipt"){pendingStatement=snapshot;receiptPicker.launch(arrayOf("image/*"))}
        else shareStatement(snapshot,mode=="pdf",null)
    }
    private fun shareStatement(person:JSONObject,pdf:Boolean,receipt:Uri?){
        shareBusy=true
        lifecycleScope.launch{
            try{val out=withContext(Dispatchers.IO){StatementShare.export(this@MainActivity,person,pdf,receipt)}
                StatementShare.share(this@MainActivity,out,person.string("name"))
            }catch(e:Exception){toast(e.message?:"تعذر تجهيز كشف الحساب")}
            finally{shareBusy=false}
        }
    }
    private val notifications=registerForActivityResult(ActivityResultContracts.RequestPermission()){Reminders.schedule(this)}
    override fun onCreate(savedInstanceState:Bundle?){
        super.onCreate(savedInstanceState)
        lifecycleScope.launch(Dispatchers.IO){ runCatching{StatementShare.purgeOld(this@MainActivity)} }
        store=LedgerStore(this);theme=prefs.getString("theme","system")!!;lockEnabled=prefs.getBoolean("lock",false);locked=lockEnabled
        remindersEnabled=Reminders.enabled(this);autoBackup=BackupManager.enabled(this);refreshStatus()
        try{ledger=store.load();recompute();canUndo=store.hasUndo()}catch(e:Exception){loadError="تعذر فتح البيانات المشفرة؛ لن يتم استبدالها تلقائيًا. يمكنك استعادة نسخة سليمة."}
        Reminders.schedule(this);BackupManager.schedule(this);showReminders=intent.getBooleanExtra("reminders",false)
        setContent { SadadApp(this) }
        if(remindersEnabled&&Build.VERSION.SDK_INT>=33&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED&&!prefs.getBoolean("notification_asked",false)){
            prefs.edit().putBoolean("notification_asked",true).apply();notifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    override fun onNewIntent(intent:Intent){super.onNewIntent(intent);if(intent.getBooleanExtra("reminders",false))showReminders=true}
    override fun onStart(){super.onStart();if(lockEnabled&&backgroundAt>0&&SystemClock.elapsedRealtime()-backgroundAt>=60000)locked=true;refreshStatus();runCatching{if(loadError==null)recompute()}}
    override fun onStop(){backgroundAt=SystemClock.elapsedRealtime();super.onStop()}
    private fun recompute(){summary=NativeCore.obj("view",JSONObject().put("ledger",ledger).put("today",LocalDate.now().toString()))}
    fun toast(text:String){Toast.makeText(this,text,Toast.LENGTH_LONG).show()}
    fun mutate(action:String,fields:JSONObject):Boolean{
        if(loadError!=null){toast("استعد بياناتك أولاً؛ لن يتم الكتابة فوقها");return false}
        return try{fields.put("ledger",ledger).put("today",LocalDate.now().toString());val next=NativeCore.obj(action,fields);store.save(next);ledger=next;recompute();true}
        catch(e:Exception){toast(e.message?:"تعذرت العملية");false}
    }
    fun setAppearance(value:String){theme=value;prefs.edit().putString("theme",value).apply()}
    fun toggleLock(enable:Boolean){
        if(enable&&!getSystemService(KeyguardManager::class.java).isDeviceSecure){toast("فعّل قفل شاشة الهاتف أولًا");return}
        lockEnabled=enable;locked=enable;prefs.edit().putBoolean("lock",enable).apply();if(enable)authenticate()
    }
    fun authenticate(){
        if(Build.VERSION.SDK_INT>=30){try{BiometricPrompt.Builder(this).setTitle("فتح سداد").setSubtitle("تحقق ببصمة الإصبع أو قفل الهاتف").setAllowedAuthenticators(android.hardware.biometrics.BiometricManager.Authenticators.BIOMETRIC_STRONG or android.hardware.biometrics.BiometricManager.Authenticators.DEVICE_CREDENTIAL).build().authenticate(CancellationSignal(),mainExecutor,object:BiometricPrompt.AuthenticationCallback(){override fun onAuthenticationSucceeded(result:BiometricPrompt.AuthenticationResult){locked=false}});return}catch(_:Exception){}}
        @Suppress("DEPRECATION") val i=getSystemService(KeyguardManager::class.java).createConfirmDeviceCredentialIntent("فتح سداد","تحقق بقفل الشاشة")
        if(i!=null)authLauncher.launch(i)else toast("لا يوجد قفل جهاز مُعدّ")
    }
    fun toggleReminders(value:Boolean){remindersEnabled=value;prefs.edit().putBoolean("reminders",value).apply();Reminders.schedule(this);if(value&&Build.VERSION.SDK_INT>=33&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)notifications.launch(Manifest.permission.POST_NOTIFICATIONS)}
    fun requestRestore(){pendingMode="restore";picker.launch(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))}
    fun beginBackup(mode:String,password:String){
        if(password.codePointCount(0,password.length)<6){toast("كلمة مرور النسخة لا تقل عن 6 أحرف");return}
        if(loadError!=null){toast("استعد البيانات قبل النسخ");return}
        pendingMode=mode;pendingPassword=password;backupDialog=null
        if(mode=="manual"||mode=="document")picker.launch(Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("application/octet-stream").putExtra(Intent.EXTRA_TITLE,if(mode=="document")"Sadad-Auto.sadad" else "Sadad-"+LocalDate.now()+".sadad").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION))
        else picker.launch(Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).addFlags(Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION or Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_PREFIX_URI_PERMISSION))
    }
    fun restore(password:String){val uri=restoreUri?:return;backupDialog=null;restoreUri=null;runBackground({NativeCore.obj("restore",JSONObject().put("contents",BackupManager.read(this,uri)).put("password",password))},{restorePreview=it})}
    fun confirmRestore(){val next=restorePreview?:return;try{store.replaceFromBackup(next);ledger=next;loadError=null;recompute();canUndo=store.hasUndo();restorePreview=null;toast("تمت الاستعادة؛ النسخة المحلية السابقة محفوظة للتراجع")}catch(e:Exception){toast(e.message?:"تعذرت الاستعادة")}}
    fun cancelRestore(){restorePreview=null}
    fun undoRestore(){try{ledger=store.undoRestore();loadError=null;recompute();canUndo=store.hasUndo();toast("أعيدت النسخة المحلية السابقة")}catch(e:Exception){toast(e.message?:"تعذر التراجع")}}
    fun runAuto(){if(!autoBackup){backupDialog="folder";return};runBackground({BackupManager.auto(this);Unit},{toast("تم حفظ نسخة جديدة والتحقق منها")})}
    fun disableAuto(){BackupManager.disable(this);autoBackup=false;refreshStatus()}
    private fun refreshStatus(){backupStatus=BackupManager.status(this);autoBackup=BackupManager.enabled(this)}
    private fun <T>runBackground(work:()->T,done:(T)->Unit){busy=true;lifecycleScope.launch{try{val result=withContext(Dispatchers.IO){work()};done(result)}catch(e:Exception){toast(e.message?:"تعذرت العملية")}finally{busy=false;refreshStatus()}}}
    override fun onDestroy(){store.close();super.onDestroy()}
}
