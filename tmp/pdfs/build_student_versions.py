from pathlib import Path
import sys, re, json
sys.path.insert(0, str(Path('tmp/pdfs/python_deps').resolve()))
import arabic_reshaper
from bidi.algorithm import get_display
from reportlab.pdfgen import canvas
from reportlab.pdfbase import pdfmetrics
from reportlab.pdfbase.ttfonts import TTFont
from reportlab.lib.pagesizes import A4
from reportlab.lib.colors import HexColor, white
from PIL import Image
from pypdf import PdfReader, PdfWriter

ROOT = Path('output/pdf/student_versions')
ROOT.mkdir(parents=True, exist_ok=True)
CODE_IMG = Path('C:/Users/monta/AppData/Local/Temp/codex-clipboard-d769e41a-0e8f-46bb-a95f-e682ad1432f1.png')
RUN_IMG = Path('C:/Users/monta/AppData/Local/Temp/codex-clipboard-ef6e66dc-fae9-4fbf-af1f-520130c8712b.png')
SOURCE = Path('output/pdf/StraightLine.java').read_text(encoding='utf-8')
for name, filename in [('Arial','arial.ttf'),('ArialB','arialbd.ttf'),('Tahoma','tahoma.ttf'),('TahomaB','tahomabd.ttf'),('Segoe','segoeui.ttf'),('SegoeB','segoeuib.ttf'),('Times','times.ttf'),('TimesB','timesbd.ttf'),('Code','consola.ttf')]:
    pdfmetrics.registerFont(TTFont(name, 'C:/Windows/Fonts/'+filename))
W,H=A4
INK='#202C3A'
MUTED='#586574'
SOURCES=[('Oracle: AWT', 'https://docs.oracle.com/en/java/javase/25/docs/api/java.desktop/java/awt/package-summary.html'),('Oracle: Swing', 'https://docs.oracle.com/en/java/javase/25/docs/api/java.desktop/javax/swing/package-summary.html'),('Oracle: Custom painting','https://docs.oracle.com/javase/tutorial/uiswing/painting/step2.html')]
outputs=[]

def visual(s):
    # Embed Latin runs so method calls retain their punctuation in Arabic prose.
    s=re.sub(r'\(\d+،\s*\d+\)',lambda m:'\u202a'+m.group().replace('،',',')+'\u202c',s)
    s=re.sub(r'\d+(?:\s*[-=/]\s*\d+)+',lambda m:'\u202a'+m.group()+'\u202c',s)
    s=re.sub(r'[A-Za-z][A-Za-z0-9_., ()=<>/\-]*', lambda m:'\u202a'+m.group().rstrip()+'\u202c'+(' ' if m.group().endswith(' ') else ''),s)
    return get_display(arabic_reshaper.reshape(s),base_dir='R')

class Doc:
    def __init__(self,filename,name,number,font,bold,accent,style,pages):
        self.path=ROOT/filename
        self.name,self.number,self.font,self.bold,self.accent,self.style,self.pages=name,number,font,bold,accent,style,pages
        self.c=canvas.Canvas(str(self.path),pagesize=A4)
        self.c.setTitle('AWT and Swing - '+name+' - '+number)
        self.c.setAuthor(name)
        self.page=0
    def rect(self,x,y,w,h,fill,stroke=None,radius=0):
        self.c.setFillColor(HexColor(fill))
        if stroke:self.c.setStrokeColor(HexColor(stroke))
        if radius:self.c.roundRect(x,y,w,h,radius,fill=1,stroke=int(stroke is not None))
        else:self.c.rect(x,y,w,h,fill=1,stroke=int(stroke is not None))
    def line(self,x,y,x2,y2,color='#CBD3DB',width=.6):
        self.c.setStrokeColor(HexColor(color));self.c.setLineWidth(width);self.c.line(x,y,x2,y2)
    def rtl(self,s,x,y,size=12,bold=False,color=INK):
        self.c.setFillColor(HexColor(color));self.c.setFont(self.bold if bold else self.font,size)
        self.c.drawRightString(x,y,visual(s))
    def center(self,s,y,size=16,bold=False,color=INK):
        self.c.setFillColor(HexColor(color));self.c.setFont(self.bold if bold else self.font,size)
        self.c.drawCentredString(W/2,y,visual(s))
    def ltr(self,s,x,y,size=10,color=INK,font='Code'):
        self.c.setFillColor(HexColor(color));self.c.setFont(font,size);self.c.drawString(x,y,s)
    def para(self,s,right,y,width=499,size=12,leading=21,bold=False,color=INK):
        font=self.bold if bold else self.font
        words=s.split();lines=[];line=''
        for word in words:
            test=(line+' '+word).strip()
            if pdfmetrics.stringWidth(visual(test),font,size)>width and line:
                lines.append(line);line=word
            else:line=test
        if line:lines.append(line)
        for line in lines:
            assert pdfmetrics.stringWidth(visual(line),font,size)<width+1,(line,width)
            self.rtl(line,right,y,size,bold,color);y-=leading
        return y
    def image(self,path,x,top,width):
        with Image.open(path) as im: iw,ih=im.size
        hh=width*ih/iw
        assert top-hh>=45,(path,top,hh)
        self.c.drawImage(str(path),x,top-hh,width=width,height=hh)
        return top-hh
    def refs(self,y=70):
        self.rtl('المراجع',W-48,y+17,9,True,MUTED)
        for i,(title,url) in enumerate(SOURCES):
            x=48+i*166
            self.ltr(title,x,y,8,self.accent,'Arial')
            self.c.linkURL(url,(x,y-3,x+155,y+10),relative=0,thickness=0)
    def start(self,title,subtitle=''):
        self.page+=1
        if self.style=='formal':
            self.line(45,H-36,W-45,H-36,self.accent,2)
            self.rtl('واجب برمجة الواجهات الرسومية',W-48,H-59,11,True,self.accent)
            self.ltr('JAVA',48,H-59,10,self.accent)
            self.rtl(self.name+'  |  الرقم الدراسي: '+self.number,W-48,H-84,12)
            self.rtl(title,W-48,H-126,22,True)
            if subtitle:self.rtl(subtitle,W-48,H-152,10,color=MUTED)
            self.line(48,42,W-48,42)
            self.rtl(self.name,W-48,26,9,color=MUTED)
            self.ltr(str(self.page)+' / '+str(self.pages),48,26,9,MUTED)
        elif self.style=='lab':
            self.rect(0,H-112,W,112,self.accent)
            self.rtl(title,W-42,H-42,22,True,'#FFFFFF')
            self.rtl(self.name+'  /  '+self.number,W-42,H-73,12,color='#FFFFFF')
            if subtitle:self.rtl(subtitle,W-42,H-96,10,color='#D9EEE8')
            self.rect(42,26,35,21,self.accent,radius=5)
            self.ltr(str(self.page),55,32,10,'#FFFFFF')
            self.rtl('تطبيق عملي في Java',W-42,32,9,color=MUTED)
        elif self.style=='essay':
            self.rect(0,0,W,H,'#FFFCF6')
            self.rect(W-24,0,24,H,self.accent)
            self.ltr(f'{self.page:02}',42,H-54,22,self.accent,'TimesB')
            self.rtl(self.name+' | '+self.number,W-45,H-52,11,True,self.accent)
            self.rtl(title,W-45,H-97,23,True)
            if subtitle:self.rtl(subtitle,W-45,H-124,10,color=MUTED)
            self.line(42,44,W-45,44,self.accent)
            self.rtl('حل تمرين: المقارنة والرسم',W-45,27,9,color=MUTED)
        else:
            self.center(title,H-48,22,True)
            self.center('الطالب: '+self.name+'     الرقم الدراسي: '+self.number,H-76,13)
            self.line(42,H-91,W-42,H-91,'#222222',.8)
            if subtitle:self.center(subtitle,H-111,11)
            self.center(str(self.page)+' / '+str(self.pages),25,10)
    def end(self):self.c.showPage()
    def finish(self):
        self.c.save()
        reader=PdfReader(str(self.path));assert len(reader.pages)==self.pages
        writer=PdfWriter();writer.clone_document_from_reader(reader)
        writer.add_attachment('StraightLine.java',SOURCE.encode('utf-8'))
        with self.path.open('wb') as f:writer.write(f)
        check=PdfReader(str(self.path))
        assert 'StraightLine.java' in check.attachments
        assert sum(len(p.images) for p in check.pages)>=2
        outputs.append({'path':str(self.path.resolve()),'pages':len(check.pages),'name':self.name,'number':self.number})

def commands(d,top,right=W-48):
    d.rtl('أوامر الترجمة والتشغيل',right,top,12,True)
    d.ltr('javac StraightLine.java',52,top-26,11)
    d.ltr('java StraightLine',52,top-47,11)

def full_code(d,top,bg='#F4F6F8'):
    lines=SOURCE.splitlines();height=len(lines)*13.1+25
    d.rect(43,top-height,W-86,height,bg,radius=5)
    for i,line in enumerate(lines):
        d.ltr(line,55,top-20-i*13.1,9.2)
    return top-height

# 1. Conventional report: table, readable source code, then photographic evidence.
d=Doc('المنتصر بالله علي_6588.pdf','المنتصر بالله علي','6588','Arial','ArialB','#1C4269','formal',3)
d.start('مقارنة AWT وSwing','السؤال الأول: المقارنة بين مكتبتَي الواجهات في Java')
y=d.para('تُستخدم AWT وSwing لإنشاء واجهات المستخدم الرسومية. تُعد AWT الأساس الذي يوفّر النوافذ والرسم والأحداث، بينما تضيف Swing مجموعة أوسع من المكوّنات وتسمح بتخصيص مظهرها.',W-48,657,size=12)
top=584;col=[48,238,428,W-48]
d.rect(48,top-30,W-96,30,d.accent)
for label,x in [('Swing',col[1]-10),('AWT',col[2]-10),('وجه المقارنة',col[3]-10)]:d.rtl(label,x,top-20,11,True,'#FFFFFF')
rows=[('الحزمة','java.awt','javax.swing'),('المكوّنات','Button وLabel وTextField','JButton وJLabel وJTable'),('آلية العرض','المكوّنات التقليدية تعتمد على نظائر أصلية في النظام.','معظم المكوّنات تُرسم بواسطة Java دون نظير أصلي مستقل.'),('المظهر','يرتبط عادة بمظهر نظام التشغيل.','قابل للتبديل من خلال Look and Feel.'),('الرسم','يُستخدم paint في Canvas مثلا.','يُستخدم paintComponent في JPanel.'),('التخصيص','يوفّر عناصر واجهة أساسية.','يوفّر خيارات أوسع ومكوّنات أكثر تنوعا.')]
y=top-30
for i,(label,a,b) in enumerate(rows):
    hh=48 if i in [0,1] else 62
    if i%2==0:d.rect(48,y-hh,W-96,hh,'#F0F4F8')
    d.para(label,col[3]-8,y-20,width=100,size=10.5,bold=True,leading=16)
    d.para(a,col[2]-10,y-19,width=170,size=10.3,leading=16)
    d.para(b,col[1]-10,y-19,width=170,size=10.3,leading=16)
    d.line(48,y-hh,W-48,y-hh);y-=hh
d.para('معظم عناصر Swing خفيفة الوزن، لكن النوافذ العليا مثل JFrame ليست كذلك. ولا يعني اعتماد AWT على النظام أن برامجها لا يمكن نقلها بين الأنظمة.',W-48,195,size=11,leading=19)
d.para('في التطبيق استُخدمت JFrame للنافذة وJPanel للرسم، مع Color وGraphics2D من AWT للتحكّم في الخط.',W-48,130,size=11,leading=19)
d.refs(62);d.end()
d.start('رسم خط مستقيم','السؤال الثاني: الكود الكامل للبرنامج - StraightLine.java')
bottom=full_code(d,668)
d.para('يرسم الأمر drawLine(60, 150, 460, 150) خطا أفقيا؛ لأن قيمة y متساوية عند الطرفين. ويبلغ طوله الهندسي 400 وحدة إحداثية.',W-48,bottom-25,size=11,leading=19)
d.para('تضبط BasicStroke(3) السُّمك، وتُنشأ النافذة عبر invokeLater على مسار أحداث Swing.',W-48,bottom-74,size=10.7,leading=18)
d.end()
# A compact header leaves the entire original screenshots readable on one page.
d.page+=1
d.rtl('صور الكود ونتيجة التشغيل',W-48,H-43,20,True,d.accent)
d.rtl(d.name+' | '+d.number,W-48,H-66,11)
d.rtl('صورة الكود',W-48,752,10,True)
bottom=d.image(CODE_IMG,48,740,W-96)
d.rtl('صورة تشغيل البرنامج وظهور الخط',W-48,bottom-20,10,True)
d.image(RUN_IMG,48,bottom-31,W-96)
d.line(48,42,W-48,42)
d.ltr('3 / 3',48,26,9,MUTED)
d.end();d.finish()

# 2. Laboratory record: outcome first, comparison cards, annotated source image.
d=Doc('عادل سالم_6571.pdf','عادل سالم','6571','Tahoma','TahomaB','#276957','lab',3)
d.start('تجربة رسم خط مستقيم','الموضوع: الواجهات الرسومية باستخدام Java')
d.rtl('الهدف من التطبيق',W-42,694,15,True,d.accent)
y=d.para('إنشاء نافذة تعرض خطا أزرق على خلفية بيضاء، ثم توضيح دور كل من Swing وAWT في تنفيذ الرسم.',W-42,666,width=W-84,size=12,leading=22)
d.rtl('فكرة التنفيذ',W-42,y-15,15,True,d.accent)
y=d.para('يتكوّن البرنامج من نافذة JFrame ولوحة JPanel. عند رسم اللوحة تُستدعى paintComponent، وفي داخلها تُضبط خصائص القلم ثم يُرسم الخط وتُكتب إحداثيات طرفيه.',W-42,y-43,width=W-84,size=12,leading=22)
d.image(RUN_IMG,42,480,W-84)
d.rtl('النتيجة الظاهرة في صورة التشغيل',W-42,190,14,True,d.accent)
d.para('يمتد الخط من (60، 150) إلى (460، 150). ثبات الإحداثي الرأسي يجعل اتجاهه أفقيا، بينما يحدّد الفرق بين الإحداثيين الأفقيين طوله: 400 وحدة.',W-42,163,width=W-84,size=11.5,leading=22)
d.end()
d.start('ما الفرق بين AWT وSwing؟','السؤال النظري')
cards=[('1. أساس المكتبة','AWT: مجموعة الأدوات الأصلية للواجهات في Java، وحزمتها java.awt.','Swing: طبقة مبنية فوق AWT، وتوجد مكوّناتها الأساسية في javax.swing.'),('2. طريقة ظهور العناصر','AWT: العناصر التقليدية مثل Button تستخدم مكوّنات أصلية للنظام.','Swing: معظم العناصر خفيفة الوزن وتتولى Java رسمها.'),('3. الشكل والتعديل','AWT: مظهر العناصر يرتبط غالبا بالنظام المستخدم.','Swing: يمكن تبديل المظهر وتخصيصه عبر Look and Feel.'),('4. أمثلة على العناصر','AWT: من أمثلتها Frame وButton وTextField.','Swing: تشمل JFrame وJButton، وكذلك JTable وJTree.'),('5. مكان كتابة الرسم','AWT: يمكن كتابة الرسم داخل paint في Canvas.','Swing: يكون الرسم المخصّص داخل paintComponent في JPanel.')]
top=700
for title,a,b in cards:
    d.rtl(title,W-42,top,12,True,d.accent)
    d.rect(42,top-99,W-84,84,'#F0F7F3',radius=6)
    d.para(a,W-55,top-35,width=228,size=10.2,leading=18)
    d.para(b,282,top-35,width=226,size=10.2,leading=18)
    d.line(296,top-87,296,top-27,'#C5DCD2')
    top-=115
d.para('ملحوظة: JFrame من النوافذ الثقيلة الوزن. كما أن Swing تستعمل أدوات AWT؛ لذلك تظهر الحزمتان معا في أوامر الاستيراد.',W-42,112,width=W-84,size=10.2,leading=18)
d.refs(58);d.end()
d.start('الكود وخطوات التشغيل','السؤال العملي')
d.image(CODE_IMG,42,698,W-84)
d.rtl('ترتيب العمل داخل دالة الرسم',W-42,296,14,True,d.accent)
d.para('تُرسم الخلفية أولا باستدعاء الدالة الأصلية، ثم تُجهّز نسخة Graphics2D. بعد تحديد اللون والسُّمك يُرسم الخط، وتُضاف الكتابة أسفله، ثم تُحرّر نسخة أداة الرسم.',W-42,267,width=W-84,size=11.5,leading=21)
d.rect(42,98,W-84,90,'#F0F7F3',radius=6)
commands(d,170,W-55)
d.para('يُحفظ الكود باسم StraightLine.java، وتُنفّذ الأوامر من المجلد الذي يحتويه.',W-42,77,width=W-84,size=10,leading=17)
d.end();d.finish()

# 3. Essay-style numbered answers, with a warm page and a narrow side rail.
d=Doc('أنس مصطفى_6587.pdf','أنس مصطفى','6587','Segoe','SegoeB','#855020','essay',3)
d.start('إجابة أسئلة الواجهات','السؤال الأول: أوجه المقارنة')
sections=[('01  التعريف والعلاقة','AWT هي اختصار Abstract Window Toolkit، وتوفّر أدوات الواجهات والرسم. أما Swing فتعتمد عليها وتوسّع إمكاناتها، لذلك لا تُعد المكتبتان منفصلتين تماما.'),('02  بناء المكوّنات','تعتمد مكوّنات AWT التقليدية على نظائر أصلية في نظام التشغيل. في المقابل، معظم مكوّنات Swing خفيفة الوزن وتُرسم بواسطة Java؛ وتُستثنى النوافذ العليا مثل JFrame.'),('03  المظهر المتاح','يكون مظهر عناصر AWT مرتبطا عادة بالنظام، بينما تسمح Swing بتغيير شكل الواجهة عن طريق Look and Feel، مع إمكانات أكبر للتخصيص.'),('04  الحزم والأمثلة','توجد Button وLabel وTextField في java.awt. وفي javax.swing توجد بدائل مثل JButton وJLabel وJTextField، إضافة إلى عناصر أخرى كالجداول والأشجار.'),('05  رسم محتوى مخصّص','يمكن الرسم في Canvas باستخدام paint ضمن AWT. وعند استخدام JPanel من Swing تُخصّص دالة paintComponent وتُرسم الخلفية أولا باستدعاء super.paintComponent(g).')]
y=677
for title,body in sections:
    d.rtl(title,W-48,y,13,True,d.accent)
    y=d.para(body,W-48,y-27,width=W-96,size=11.7,leading=22)-27
d.para('وبناء على ذلك، يناسب Swing هذا التمرين لإنشاء اللوحة والنافذة، مع الاستفادة من أدوات AWT عند الرسم.',W-48,y+6,width=W-96,size=11.7,leading=22)
d.refs(65);d.end()
d.start('تنفيذ الخط داخل لوحة','السؤال الثاني: البرنامج المستخدم')
d.para('تعتمد الفكرة على إنشاء كلاس يرث من JPanel ويحدّد ما يُرسم بداخله. ثم تُضاف هذه اللوحة إلى نافذة JFrame لإظهارها.',W-48,680,width=W-96,size=12,leading=22)
bottom=d.image(CODE_IMG,48,613,W-96)
d.rtl('موضع الرسم في البرنامج',W-48,bottom-34,14,True,d.accent)
d.para('السطر المسؤول مباشرة عن الخط هو الآتي، وتُمثّل أول قيمتين نقطة البداية وآخر قيمتين نقطة النهاية:',W-48,bottom-62,width=W-96,size=11.5,leading=21)
d.ltr('g2.drawLine(60, 150, 460, 150);',55,bottom-120,12,d.accent)
d.para('ضُبطت خلفية اللوحة على الأبيض، ولون الخط على الأزرق، وسُمكه على ثلاث وحدات رسم.',W-48,bottom-151,width=W-96,size=11.3,leading=20)
d.end()
d.start('النتيجة وتفسيرها','السؤال الثالث: صورة التشغيل')
bottom=d.image(RUN_IMG,48,683,W-96)
d.rtl('قراءة الإحداثيات',W-48,bottom-35,15,True,d.accent)
y=d.para('تبدأ الإحداثيات من أعلى يسار اللوحة. تزداد قيمة x بالتحرّك إلى اليمين، وتزداد قيمة y بالاتجاه إلى الأسفل. في هذا المثال تقع النقطتان على الارتفاع نفسه، ولذلك يظهر خط أفقي.',W-48,bottom-64,width=W-96,size=12,leading=23)
d.rect(48,y-78,W-96,58,'#F5EBDD')
d.center('البداية: (60، 150)     النهاية: (460، 150)',y-45,12,True,d.accent)
d.center('الطول = 460 - 60 = 400 وحدة إحداثية',y-66,11)
commands(d,y-111)
d.para('بعد الترجمة يُشغّل الكلاس بدون كتابة الامتداد .java. وتُظهر الصورة النافذة الناتجة مع أسماء إحداثيات الطرفين أسفل الخط.',W-48,y-183,width=W-96,size=10.8,leading=20)
d.end();d.finish()

# 4. A short monochrome submission: two pages and a compact comparison.
d=Doc('همام جبر_6553.pdf','همام جبر','6553','Times','TimesB','#222222','compact',2)
d.start('واجب Java: المقارنة والرسم','1. المقارنة بين Swing وAWT')
d.para('توفّر المكتبتان أدوات لإنشاء واجهة رسومية. الفرق الأساسي أن AWT تستخدم في عناصرها التقليدية مكوّنات النظام، بينما ترسم Java معظم عناصر Swing.',W-44,706,width=W-88,size=13,leading=21)
top=637
d.line(44,top,W-44,top,'#222222',1)
d.rtl('Swing',236,top-21,13,True);d.rtl('AWT',432,top-21,13,True);d.rtl('المقارنة',W-47,top-21,12,True)
y=top-31
for label,a,b in [('الحزمة','java.awt','javax.swing'),('أمثلة','Frame / Button / Label','JFrame / JButton / JLabel'),('المظهر','يتبع النظام غالبا.','يمكن اختيار مظهر مختلف.'),('المكوّنات','تقليدية وثقيلة الوزن غالبا.','معظمها خفيف الوزن.'),('الرسم','paint داخل Canvas','paintComponent داخل JPanel')]:
    d.line(44,y,W-44,y,'#777777',.4)
    d.rtl(label,W-47,y-23,11.5,True)
    d.para(a,432,y-22,width=182,size=11.5,leading=16)
    d.para(b,236,y-22,width=182,size=11.5,leading=16)
    y-=40
d.line(44,y,W-44,y,'#222222',1)
d.para('ملاحظة: Swing مبنية على AWT، وJFrame ليست مكوّنا خفيف الوزن. لا يمكن الحكم بأن إحدى المكتبتين أسرع دائما؛ فذلك يتوقف على التطبيق.',W-44,y-22,width=W-88,size=11.7,leading=19)
d.rtl('2. رسم خط مستقيم - صورة الناتج',W-44,332,14,True)
d.image(RUN_IMG,44,314,W-88)
d.end()
d.start('الكود المستخدم وشرح مختصر','ملف البرنامج: StraightLine.java')
bottom=d.image(CODE_IMG,44,704,W-88)
d.rtl('الفكرة الحسابية',W-44,bottom-26,14,True)
y=d.para('يصل الخط بين نقطتين لهما قيمة y تساوي 150. تتغيّر قيمة x من 60 إلى 460، فينتج خط أفقي بطول 400 وحدة إحداثية.',W-44,bottom-49,width=W-88,size=12.5,leading=21)
d.rtl('الخطوات الأساسية',W-44,y-14,14,True)
y=d.para('تُجهّز لوحة بيضاء، ثم يُختار اللون والسُّمك وتُستدعى drawLine. بعد ذلك تُكتب الإحداثيات تحت الطرفين وتُعرض اللوحة داخل النافذة.',W-44,y-37,width=W-88,size=12.5,leading=21)
d.ltr('javac StraightLine.java',48,y-22,10.5)
d.ltr('java StraightLine',48,y-43,10.5)
d.rtl('الترجمة ثم التشغيل من مجلد الملف:',W-44,y-23,12)
d.refs(59);d.end();d.finish()

Path('tmp/pdfs/student_versions_manifest.json').write_text(json.dumps(outputs,ensure_ascii=False,indent=2),encoding='utf-8')
for out in outputs:print(out['number'],out['pages'],Path(out['path']).stat().st_size)
