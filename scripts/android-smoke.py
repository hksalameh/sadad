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
    adb("shell","input","text",value)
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
check("إجمالي المتبقي عليّ","sadad-dashboard")
assert "إضافة دين" not in texts(snapshot()), "Add debt must not be on the home screen"
tap("الديون")
new_person("PersonA","First","100")
check("المتبقي عليك لـ PersonA","sadad-person-a")
advance("40","Second")
advance("60","Third")
check("200.000","sadad-multiple-advances")
payment("125.125")
check("74.875","sadad-person-a-paid")
tap("تفاصيل الديون")
n=snapshot("sadad-debt-only");t=texts(n);print(t);assert "مجموع الديون" in t and any("200.000" in x for x in t) and not any("125.125" in x for x in t)
back()
tap("تفاصيل الدفعات")
n=snapshot("sadad-payment-only");t=texts(n);print(t);assert "مجموع الدفعات" in t and any("125.125" in x for x in t) and not any("200.000" in x for x in t)
back()
back()
new_person("PersonB","Another","200",existing=True)
check("المتبقي عليك لـ PersonB","sadad-person-b")
payment("20")
check("180.000","sadad-person-b-paid")
back()
tap("الرئيسية")
n=snapshot("sadad-payable-overview");print(texts(n));assert any("254.875" in t for t in texts(n))
tap("ديون إليّ")
tap("الديون")
new_person("PersonA","Loan","50")
check("المتبقي إلك عند PersonA","sadad-receivable-a")
payment("10",received=True)
check("40.000","sadad-receivable-a-paid")
back()
tap("ديون عليّ")
new_person("PersonC","Scheduled","80",scheduled=True,existing=True)
check("80.000","sadad-scheduled-person")
payment("80")
check("0.000","sadad-scheduled-paid")
adb("shell","am","force-stop","jo.hks.sadad")
adb("shell","am","start","-W","-n","jo.hks.sadad/.MainActivity")
time.sleep(3)
n=snapshot("sadad-person-reopened");t=texts(n);print(t);assert any("254.875" in a for a in t)
tap("ديون إليّ")
check("40.000","sadad-receivable-reopened")
print("SADAD_PERSON_ACCOUNTS_DIRECTION_AND_PERSISTENCE_OK")

# Check the six-character password dialog advances to the actual system file picker.
tap("الإعدادات")
tap("النسخ الاحتياطي والاستعادة",scroll=True)
tap("إنشاء نسخة الآن",scroll=True)
type_field("كلمة المرور","Ab7xQ2")
type_field("تأكيد كلمة المرور","Ab7xQ2")
tap("متابعة")
time.sleep(2)
activities=adb("shell","dumpsys","activity","activities")
assert "documentsui" in activities.lower(), "six-character password did not launch document picker"
snapshot("sadad-six-character-picker")
back()
print("SADAD_SIMPLIFIED_NAVIGATION_AND_SIX_CHAR_PASSWORD_OK")
