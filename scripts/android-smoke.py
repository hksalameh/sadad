# Synthetic, isolated emulator acceptance test; never use a real device.
import os, re, subprocess, time, xml.etree.ElementTree as ET
ADB=os.environ.get("ADB","adb")
def adb(*args): return subprocess.check_output([ADB,*args],text=True,stderr=subprocess.STDOUT).strip()
def snapshot(name=None):
    for tries in range(4):
        try:
            adb("shell","uiautomator","dump","/sdcard/sadad-test.xml")
            xml=adb("shell","cat","/sdcard/sadad-test.xml")
            root=ET.fromstring(xml)
            if name:
                with open(name+".xml","w",encoding="utf-8") as f:f.write(xml)
                with open(name+".png","wb") as f:f.write(subprocess.check_output([ADB,"exec-out","screencap","-p"]))
            return list(root.iter("node"))
        except Exception:
            time.sleep(2)
    raise RuntimeError("UI dump failed")
def center(n):
    x,y,x2,y2=map(int,re.findall(r"\d+",n.attrib["bounds"]))
    return ((x+x2)//2,(y+y2)//2)
def texts(nodes): return [n.attrib.get("text","") for n in nodes if n.attrib.get("text")]
def tap_node(n):
    x,y=center(n);adb("shell","input","tap",str(x),str(y));time.sleep(.8)
def tap(text,scroll=False):
    for _ in range(7 if scroll else 2):
        nodes=snapshot()
        matches=[n for n in nodes if n.attrib.get("text")==text]
        if matches:tap_node(matches[0]);return
        if scroll:adb("shell","input","swipe","540","1870","540","750","450")
        time.sleep(.8)
    print(texts(nodes));raise AssertionError("Control missing: "+text)
def type_field(label, value):
    nodes=snapshot()
    label_nodes=[n for n in nodes if n.attrib.get("text")==label]
    edits=[n for n in nodes if n.attrib.get("class")=="android.widget.EditText"]
    if label_nodes:
        lx,ly=center(label_nodes[0])
        if edits:tap_node(min(edits,key=lambda n:abs(center(n)[1]-ly)))
        else:tap_node(label_nodes[0])
    else:
        print(texts(nodes));raise AssertionError("Field missing: "+label)
    adb("shell","input","text",value.replace(" ","%s"))
    adb("shell","input","keyevent","4")
    time.sleep(.7)
def check(part, name):
    n=snapshot(name);print(name,texts(n));assert any(part in t for t in texts(n)),part

def back():
    adb("shell","input","keyevent","4");time.sleep(.8)
def new_person(person, reason, amount, scheduled=False, existing=False):
    tap("إضافة دين")
    if existing:tap("شخص جديد")
    type_field("اسم الشخص أو الجهة",person)
    type_field("سبب المبلغ (اختياري)",reason)
    type_field("المبلغ الأول (د.أ)",amount)
    if scheduled:tap("دفعة واحدة",scroll=True)
    tap("حفظ الدين",scroll=True)
def advance(amount,note):
    tap("إضافة مبلغ")
    type_field("المبلغ الجديد (د.أ)",amount)
    type_field("السبب أو تفاصيل المبلغ",note)
    tap("إضافة")
def payment(amount,received=False):
    tap("استلام دفعة" if received else "تسجيل دفعة")
    type_field("قيمة الدفعة",amount)
    tap("تسجيل")

# Isolated synthetic account; no real person, receipt, or financial data.
check("إجمالي المتبقي عليّ","sadad-dashboard")
assert "إضافة دين" not in texts(snapshot())
tap("الديون")
new_person("Test Person","Demo item","100")
advance("40","Demo second")
advance("60","Demo third")
payment("37.125")
check("162.875","sadad-statement-account")
check("Test Person","sadad-statement-account")
payment("10")
check("152.875","sadad-statement-account")
tap("تفاصيل الدفعات",scroll=True)
n=snapshot("sadad-payment-order");t=texts(n);print(t)
a=next(i for i,x in enumerate(t) if x.startswith("10.000"))
b=next(i for i,x in enumerate(t) if x.startswith("37.125"))
assert a<b, "latest payment must be first"
back()
tap("تعديل اسم الشخص",scroll=True)
nodes=snapshot()
ed=[n for n in nodes if n.attrib.get("class")=="android.widget.EditText"]
assert ed, "rename field missing"
tap_node(ed[0]);adb("shell","input","keyevent","123");adb("shell","input","keyevent",*(["67"]*len("Test Person")))
adb("shell","input","text","Renamed%sPerson");adb("shell","input","keyevent","4");time.sleep(.8)
tap("حفظ الاسم")
check("Renamed Person","sadad-renamed-person")
check("152.875","sadad-renamed-person")
print("SADAD_RENAME_AND_RECENT_PAYMENT_ORDER_OK")
def chooser_evidence(name):
    for _ in range(8):
        time.sleep(1)
        top=adb("shell","dumpsys","activity","activities")
        resumed=[line for line in top.splitlines() if "mResumedActivity" in line or "topResumedActivity" in line]
        if any("ChooserActivity" in line or "IntentForwarderActivity" in line for line in resumed):
            snapshot(name);print("Chooser shown",name);return
    print(resumed);snapshot(name);raise AssertionError("Share chooser did not open")
tap("مشاركة كشف الحساب",scroll=True)
tap("مشاركة صورة الكشف")
chooser_evidence("sadad-share-image")
back()
tap("مشاركة كشف الحساب",scroll=True)
tap("مشاركة ملف PDF")
chooser_evidence("sadad-share-pdf")
back()
# Seed the emulator with a synthetic image (the fixture screenshot); pick it through DocumentsUI.
adb("push","sadad-dashboard.png","/sdcard/Download/SadadTestReceipt.png")
adb("shell","am","broadcast","-a","android.intent.action.MEDIA_SCANNER_SCAN_FILE","-d","file:///sdcard/Download/SadadTestReceipt.png")
time.sleep(2)
tap("مشاركة كشف الحساب",scroll=True)
tap("إرفاق صورة التحويل مع الكشف")
time.sleep(2)
def pick_receipt():
    for i in range(3):
        ns=snapshot("sadad-receipt-picker")
        match=[n for n in ns if "SadadTestReceipt" in (n.attrib.get("text","")+n.attrib.get("content-desc",""))]
        if match:tap_node(match[0]);return
        # AOSP DocumentsUI: navigation drawer to Downloads if not already visible.
        menu=[n for n in ns if "Show roots" in n.attrib.get("content-desc","") or "Open navigation drawer" in n.attrib.get("content-desc","")]
        if menu:tap_node(menu[0])
        ns=snapshot()
        matches=[n for n in ns if n.attrib.get("text","").lower()=="downloads"]
        if matches:tap_node(matches[0])
        time.sleep(1)
    print(texts(ns));raise AssertionError("Synthetic receipt missing in picker")
pick_receipt()
chooser_evidence("sadad-share-receipt")
back()
# Optional artifact extraction from the isolated userdebug emulator. No real device access.
try:
    paths=adb("shell","su","0","find","/data/user/0/jo.hks.sadad/cache/statements","-type","f").splitlines()
    images=[p for p in paths if "Sadad-Statement-" in p and p.endswith(".png")]
    pdfs=[p for p in paths if p.endswith(".pdf")]
    receipts=[p for p in paths if "Transfer-Receipt." in p]
    if images and pdfs and receipts:
        for p,out,magic in [(images[0],"sadad-exported-statement.png",b"\x89PNG"),(pdfs[0],"sadad-exported-statement.pdf",b"%PDF"),(receipts[0],"sadad-exported-receipt.png",b"\x89PNG")]:
            data=subprocess.check_output([ADB,"exec-out","su","0","cat",p]);assert data.startswith(magic);open(out,"wb").write(data)
        print("SADAD_RENDERED_PNG_PDF_AND_RECEIPT_VERIFIED")
except subprocess.CalledProcessError:
    print("Optional direct file inspection unavailable; Android chooser verified")
print("SADAD_SHARE_STATEMENT_AND_RECEIPT_OK")
