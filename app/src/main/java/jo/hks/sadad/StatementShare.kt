package jo.hks.sadad

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import org.json.JSONObject
import java.io.File
import java.time.LocalDate
import java.util.UUID

/** Exports only the selected person's account. Generated files live in private cache. */
internal object StatementShare {
 private const val W=1120
 private const val H=1600
 private const val LEFT=48
 private const val RIGHT=1072
 private const val TOP=322
 private const val BOTTOM=1515
 private const val GREEN=0xFF0D7C59.toInt()
 private const val INK=0xFF1C2924.toInt()
 private const val MUTED=0xFF527065.toInt()
 private const val LINE=0xFFDDE7E1.toInt()
 private const val PAPER=0xFFFCF9F4.toInt()
 private const val PALE=0xFFEAF5F0.toInt()
 private data class Row(val section:String,val date:String,val note:String,val amount:Long)
 private data class Entry(val row:Row,val height:Int)
 private data class Page(val rows:List<Entry>)
 private class Renderer(val ctx:Context,val account:JSONObject){
  val regular=ResourcesCompat.getFont(ctx,R.font.plex_regular)?:Typeface.DEFAULT
  val bold=ResourcesCompat.getFont(ctx,R.font.plex_bold)?:Typeface.DEFAULT_BOLD
  val paint=Paint(Paint.ANTI_ALIAS_FLAG)
  fun layout(s:String,size:Float,width:Int,heavy:Boolean=false,color:Int=INK,rtl:Boolean=true,lines:Int=3):StaticLayout{
   val p=TextPaint(Paint.ANTI_ALIAS_FLAG).apply{textSize=size;typeface=if(heavy)bold else regular;this.color=color}
   return StaticLayout.Builder.obtain(s,0,s.length,p,width).setAlignment(Layout.Alignment.ALIGN_NORMAL)
    .setTextDirection(if(rtl)TextDirectionHeuristics.RTL else TextDirectionHeuristics.LTR)
    .setIncludePad(false).setMaxLines(lines).setEllipsize(TextUtils.TruncateAt.END).build()
  }
  fun text(c:Canvas,s:String,x:Int,y:Int,width:Int,size:Float,heavy:Boolean=false,color:Int=INK,rtl:Boolean=true,lines:Int=2):Int{
   val l=layout(s,size,width,heavy,color,rtl,lines);c.save();c.translate(x.toFloat(),y.toFloat());l.draw(c);c.restore();return l.height
  }
  fun rect(c:Canvas,l:Int,t:Int,r:Int,b:Int,rad:Float,color:Int){paint.color=color;c.drawRoundRect(RectF(l.toFloat(),t.toFloat(),r.toFloat(),b.toFloat()),rad,rad,paint)}
  fun line(c:Canvas,y:Int){paint.color=LINE;paint.strokeWidth=2f;c.drawLine(LEFT.toFloat(),y.toFloat(),RIGHT.toFloat(),y.toFloat(),paint)}
  fun amount(n:Long)=java.math.BigDecimal.valueOf(n,3).toPlainString()
  fun rows():List<Row>{
   val list=account.items("transactions")
   val debts=list.filter{it.string("kind")!="payment"}.sortedBy{it.string("date")}.map{Row("الديون",it.string("date"),it.string("note").ifBlank{"مبلغ دين"},it.num("amount"))}
   val pays=list.filter{it.string("kind")=="payment"}.sortedWith(compareByDescending<JSONObject>{it.string("date")}.thenByDescending{it.num("recorded_at")}).map{Row("الدفعات",it.string("date"),listOf(it.string("method"),it.string("note")).filter{v->v.isNotBlank()}.joinToString(" • ").ifBlank{"دفعة"},it.num("amount"))}
   return debts+pays
  }
  fun pages():List<Page>{
   val all=rows()
   require(all.size<=1200){"كشف الحساب كبير جدًا؛ اختر فترة أصغر في نسخة مستقبلية."}
   val out=mutableListOf<Page>();var page=mutableListOf<Entry>();var y=TOP;var section=""
   for(row in all){
    val h=maxOf(54,layout(row.note,25f,565,false,INK,true,5).height+22)
    var extra=if(section!=row.section)43 else 0
    if(y+extra+h>BOTTOM&&page.isNotEmpty()){out.add(Page(page));page=mutableListOf();y=TOP;section="";extra=43}
    page.add(Entry(row,h));y+=extra+h;section=row.section
   }
   if(page.isNotEmpty()||out.isEmpty())out.add(Page(page))
   return out
  }
  fun imageHeight(page:Page):Int {
   var y=TOP;var last=""
   for(entry in page.rows){if(last!=entry.row.section){y+=43;last=entry.row.section};y+=entry.height}
   return (y+94).coerceIn(630,H)
  }
  fun draw(c:Canvas,page:Page,index:Int,count:Int,height:Int=H){
   c.drawColor(PAPER)
   rect(c,LEFT,32,RIGHT,133,22f,GREEN)
   text(c,"كشف حساب",450,47,RIGHT-450-20,43f,true,Color.WHITE)
   text(c,account.string("name"),LEFT+22,53,380,30f,true,Color.WHITE,true,1)
   text(c,if(account.string("direction")=="receivable")"دين مستحق لي" else "دين مستحق عليّ",450,96,RIGHT-450-20,22f,false,Color.WHITE)
   text(c,LocalDate.now().toString(),LEFT+22,95,350,23f,false,Color.WHITE,false)
   val cards=listOf(Triple("إجمالي الدين",account.num("amount"),PALE),Triple("تم سداده",account.num("paid"),PALE),Triple("المتبقي",account.num("remaining"),GREEN))
   cards.forEachIndexed{i,(label,n,color)->
    val x=LEFT+i*348;val right=x+328
    rect(c,x,153,right,287,20f,color)
    val foreground=if(color==GREEN)Color.WHITE else INK
    text(c,label,x+14,171,300,25f,true,foreground)
    text(c,amount(n),x+15,209,298,39f,true,foreground,false)
    text(c,"دينار أردني",x+14,261,300,17f,false,foreground)
   }
   var y=TOP;var section="";var sequence=0
   for(entry in page.rows){
    val row=entry.row
    if(section!=row.section){
     section=row.section
     rect(c,LEFT,y,RIGHT,y+38,9f,PALE)
     text(c,section,RIGHT-300,y+5,285,27f,true,GREEN)
     text(c,"التاريخ",244,y+8,208,22f,true,MUTED,true)
     text(c,"المبلغ (د.أ)",LEFT+12,y+8,175,21f,true,MUTED)
     y+=43
    }
    if(sequence%2==0)rect(c,LEFT,y,RIGHT,y+entry.height,7f,Color.WHITE)
    text(c,amount(row.amount),LEFT+12,y+11,177,27f,true,if(section=="الدفعات")GREEN else INK,false)
    text(c,row.date,244,y+14,208,22f,false,MUTED,false)
    text(c,row.note,461,y+10,RIGHT-461-13,25f,false,INK,true,5)
    y+=entry.height;line(c,y);sequence++
   }
   if(page.rows.isEmpty())text(c,"لا توجد حركات مسجلة",LEFT,TOP,RIGHT-LEFT,27f,false,MUTED)
   line(c,height-70);text(c,"سداد • كشف للحساب المحدد فقط",LEFT,height-55,RIGHT-LEFT,21f,false,MUTED)
   text(c,"صفحة "+(index+1)+" / "+count,LEFT,height-55,190,21f,false,MUTED,false)
  }
 }
 fun purgeOld(ctx:Context){
  val root=File(ctx.cacheDir,"statements").apply{mkdirs()}
  val cutoff=System.currentTimeMillis()-24*60*60*1000L
  root.listFiles()?.filter{it.lastModified()<cutoff}?.forEach{it.deleteRecursively()}
 }
 private fun cleanCache(ctx:Context):File{purgeOld(ctx);return File(File(ctx.cacheDir,"statements"),UUID.randomUUID().toString()).apply{mkdirs()}}
 data class Export(val uris:List<Uri>,val mime:String)
 fun export(ctx:Context,account:JSONObject,pdf:Boolean,receipt:Uri?=null):Export{
  require(account.string("id").isNotBlank()){"الحساب غير متاح"}
  val folder=cleanCache(ctx);val renderer=Renderer(ctx,account);val pages=renderer.pages()
  try{
   val files=mutableListOf<File>()
   if(pdf){
    val file=File(folder,"Sadad-Statement.pdf");val doc=PdfDocument()
    try{pages.forEachIndexed{i,page->val p=doc.startPage(PdfDocument.PageInfo.Builder(595,842,i+1).create());p.canvas.scale(595f/W,842f/H);renderer.draw(p.canvas,page,i,pages.size);doc.finishPage(p)};file.outputStream().use{doc.writeTo(it)}}finally{doc.close()}
    files.add(file)
   } else {
    require(pages.size<=15){"الكشف طويل، استخدم صيغة PDF."}
    pages.forEachIndexed{i,page->val file=File(folder,"Sadad-Statement-"+(i+1)+".png");val height=renderer.imageHeight(page);val bitmap=Bitmap.createBitmap(W,height,Bitmap.Config.ARGB_8888)
     try{renderer.draw(Canvas(bitmap),page,i,pages.size,height);file.outputStream().use{check(bitmap.compress(Bitmap.CompressFormat.PNG,100,it))}}finally{bitmap.recycle()};files.add(file)}
   }
   if(receipt!=null){
    val type=ctx.contentResolver.getType(receipt).orEmpty();require(type.startsWith("image/")){"اختر صورة للتحويل"}
    val ext=when(type){"image/jpeg"->"jpg";"image/png"->"png";"image/webp"->"webp";"image/heic"->"heic";"image/heif"->"heif";else->"img"}
    val file=File(folder,"Transfer-Receipt."+ext)
    ctx.contentResolver.openInputStream(receipt)?.use{source->file.outputStream().use{dest->val buffer=ByteArray(32768);var n:Int;var total=0L;while(source.read(buffer).also{n=it}>0){total+=n;require(total<=30L*1024*1024){"صورة التحويل أكبر من 30 ميجا"};dest.write(buffer,0,n)}}}?:throw IllegalArgumentException("تعذر قراءة صورة التحويل")
    require(file.length()>0){"صورة التحويل فارغة"};files.add(file)
   }
   require(files.all{it.length()>0}){"تعذر إنشاء الكشف"}
   return Export(files.map{FileProvider.getUriForFile(ctx,ctx.packageName+".files",it)},if(pdf)"application/pdf"else"image/*")
  }catch(e:Exception){folder.deleteRecursively();throw e}
 }
 fun share(ctx:Context,data:Export,person:String){
  val multiple=data.uris.size>1
  val intent=Intent(if(multiple)Intent.ACTION_SEND_MULTIPLE else Intent.ACTION_SEND).apply{
   type=data.mime
   if(multiple)putParcelableArrayListExtra(Intent.EXTRA_STREAM,ArrayList(data.uris))else putExtra(Intent.EXTRA_STREAM,data.uris.first())
   putExtra(Intent.EXTRA_SUBJECT,"كشف حساب "+person)
   clipData=ClipData.newUri(ctx.contentResolver,"كشف حساب",data.uris.first()).apply{data.uris.drop(1).forEach{addItem(ClipData.Item(it))}}
   addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
  }
  ctx.startActivity(Intent.createChooser(intent,"مشاركة كشف الحساب").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
 }
}
