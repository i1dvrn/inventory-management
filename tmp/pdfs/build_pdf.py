import sys
from pathlib import Path
sys.path.insert(0, str(Path('tmp/pdfs/python_deps').resolve()))
import arabic_reshaper
from bidi.algorithm import get_display
from reportlab.pdfgen import canvas
from reportlab.pdfbase import pdfmetrics
from reportlab.pdfbase.ttfonts import TTFont
from reportlab.lib.colors import HexColor, white
from reportlab.lib.pagesizes import A4
from pypdf import PdfReader

OUT = Path('output/pdf/Swing_AWT_Straight_Line.pdf')
pdfmetrics.registerFont(TTFont('Arabic', 'C:/Windows/Fonts/arial.ttf'))
pdfmetrics.registerFont(TTFont('ArabicBold', 'C:/Windows/Fonts/arialbd.ttf'))
pdfmetrics.registerFont(TTFont('Code', 'C:/Windows/Fonts/consola.ttf'))
W, H = A4
c = canvas.Canvas(str(OUT), pagesize=A4)
c.setTitle('Swing & AWT - Comparison and Straight Line in Java')
c.setAuthor('Java Learning Notes')
NAVY = HexColor('#15304D')
BLUE = HexColor('#195AAA')
GRAY = HexColor('#526171')

def ar(text):
    for token in ['paintComponent(Graphics g)', 'paint(Graphics g)',
                  'drawLine(60, 150, 460, 150)', 'BasicStroke(3)',
                  'super.paintComponent(g)']:
        text = text.replace(token, '\u202a' + token + '\u202c')
    return get_display(arabic_reshaper.reshape(text), base_dir='R')

def rtl(text, x, y, size=12, bold=False, color=NAVY):
    c.setFillColor(color)
    c.setFont('ArabicBold' if bold else 'Arabic', size)
    c.drawRightString(x, y, ar(text))

def ltr(text, x, y, size=10, font='Code', color=NAVY):
    c.setFillColor(color)
    c.setFont(font, size)
    c.drawString(x, y, text)

def start(n, title, sub):
    c.setFillColor(BLUE)
    c.rect(0, H-12, W, 12, fill=1, stroke=0)
    ltr('JAVA / GUI', 42, H-44, 10, 'Code', BLUE)
    rtl(title, W-42, H-88, 24, True)
    rtl(sub, W-42, H-115, 11, color=GRAY)
    c.setStrokeColor(HexColor('#D6E0EB'))
    c.line(42, 44, W-42, 44)
    rtl('مقارنة ورسم خط مستقيم بلغة Java', W-42, 27, 9, color=GRAY)
    ltr(f'{n} / 3', 42, 27, 9, color=GRAY)

start(1, 'مقارنة بين Swing وAWT', 'واجهات المستخدم الرسومية في Java')
rtl('AWT اختصار لـ Abstract Window Toolkit، وتوفّر أدوات للواجهات والرسم.', W-42, 690, 12)
rtl('Swing مبنية فوق AWT، وتضيف مكوّنات أغنى وإمكانات تخصيص أوسع.', W-42, 668, 12)

# Table columns read right to left: criterion, AWT, Swing.
xs = [42, 235, 428, W-42]
top = 636
header_h = 34
c.setFillColor(NAVY)
c.rect(42, top-header_h, W-84, header_h, fill=1, stroke=0)
rtl('وجه المقارنة', xs[3]-10, top-22, 11, True, white)
rtl('AWT', xs[2]-10, top-22, 12, True, white)
rtl('Swing', xs[1]-10, top-22, 12, True, white)
rows = [
 ('الحزمة الأساسية', ['java.awt'], ['javax.swing']),
 ('طريقة التنفيذ', ['المكوّنات التقليدية مثل Button', 'تعتمد على نظير أصلي بالنظام', '(Heavyweight).'], ['معظم المكوّنات خفيفة الوزن', '(Lightweight) وتُرسم بواسطة Java.']),
 ('المظهر', ['يرتبط غالبا بمظهر نظام التشغيل.'], ['مظهر قابل للتبديل والتخصيص', 'عبر Look and Feel.']),
 ('المكوّنات', ['Button, Label, TextField', 'ومكوّنات أساسية أخرى.'], ['JButton, JLabel, JTextField', 'ومكوّنات مثل JTable وJTree.']),
 ('الرسم المخصّص', ['غالبا داخل paint(Graphics g)', 'في مكوّن مثل Canvas.'], ['داخل paintComponent(Graphics g)', 'في مكوّن مثل JPanel.']),
 ('العلاقة بينهما', ['توفّر أساس الرسم والأحداث', 'ومديري التخطيط.'], ['تستخدم أساس AWT، ومنها', 'Graphics وColor وLayoutManager.']),
 ('الأداء', ['يتأثر بنوع المكوّن والمنصّة', 'وطريقة تنفيذ التطبيق.'], ['يتأثر بتعقيد الواجهة والرسم؛', 'لا توجد أفضلية مطلقة في السرعة.']),
]
y = top-header_h
for idx, (label, awt, swing) in enumerate(rows):
    height = 64 if idx == 1 else 54
    c.setFillColor(HexColor('#F0F5FA') if idx % 2 == 0 else white)
    c.rect(42, y-height, W-84, height, fill=1, stroke=0)
    rtl(label, xs[3]-10, y-25, 10.5, True)
    for col, lines in [(2, awt), (1, swing)]:
        for j, line in enumerate(lines):
            rtl(line, xs[col]-10, y-20-j*15, 10.2)
    c.setStrokeColor(HexColor('#D6E0EB'))
    c.line(42, y-height, W-42, y-height)
    y -= height
rtl('ملاحظة: النوافذ العليا في Swing مثل JFrame ليست خفيفة الوزن.', W-42, 180, 11, True)
rtl('كلاهما يعمل عبر منصّات Java المدعومة؛ الاعتماد على مكوّنات النظام', W-42, 154, 11)
rtl('في AWT لا يعني أن شيفرة البرنامج لا يمكن نقلها بين الأنظمة.', W-42, 135, 11)
rtl('في المثال التالي نستخدم Swing للنافذة وAWT لأدوات الرسم.', W-42, 102, 12, True, BLUE)
c.showPage()

start(2, 'كود رسم خط مستقيم', 'مثال كامل باستخدام Swing؛ احفظه باسم StraightLine.java')
code = Path('output/pdf/StraightLine.java').read_text(encoding='utf-8').splitlines()
c.setFillColor(HexColor('#F2F5F9'))
c.roundRect(42, 203, W-84, 497, 8, fill=1, stroke=0)
for i, line in enumerate(code):
    ltr(line, 55, 681-i*13.7, 9.5)
rtl('طريقة التشغيل', W-42, 174, 14, True)
ltr('javac StraightLine.java', 55, 145, 11)
ltr('java StraightLine', 55, 124, 11)
rtl('يتطلّب JDK وبيئة سطح مكتب رسومية. تم اختبار الرسم باستخدام JDK 22.', W-42, 84, 10.5, color=GRAY)
c.showPage()

start(3, 'صورة النتيجة وشرحها', 'خط أفقي أزرق بين نقطتين داخل لوحة بيضاء')
c.setStrokeColor(HexColor('#C5D2E0'))
c.rect(42, 392, W-84, (W-84)*300/520, stroke=1, fill=0)
c.drawImage('output/pdf/straight_line_result.png', 44, 394, width=W-88, height=(W-84)*300/520-4)
rtl('صورة فعلية لمحتوى JPanel، رُسمت من الكود نفسه وحُفظت بصيغة PNG.', W-42, 371, 10, color=GRAY)
rtl('تم تصدير اللوحة مباشرة؛ لذلك لا يظهر إطار النافذة أو شريط عنوانها.', W-42, 353, 10, color=GRAY)
rtl('كيف يعمل الرسم؟', W-42, 318, 15, True)
notes = [
 'تستدعي drawLine(60, 150, 460, 150) الرسم من النقطة الأولى إلى الثانية.',
 'تساوي إحداثيي y يجعل الخط أفقيا، وطوله الهندسي 400 وحدة إحداثية.',
 'نقطة الأصل أعلى يسار اللوحة؛ يزداد x يمينا ويزداد y إلى الأسفل.',
 'يحدّد BasicStroke(3) سُمك الخط، وتضبط setColor لون الرسم.',
 'تمسح super.paintComponent(g) الخلفية قبل إعادة الرسم.',
 'تُنشأ الواجهة على مسار أحداث Swing باستخدام invokeLater.',
]
for i, line in enumerate(notes):
    rtl(line, W-42, 289-i*23, 11.5)
rtl('مراجع Oracle الرسمية', W-42, 126, 12, True)
refs = [
 ('AWT package', 'https://docs.oracle.com/en/java/javase/25/docs/api/java.desktop/java/awt/package-summary.html'),
 ('Swing package', 'https://docs.oracle.com/en/java/javase/25/docs/api/java.desktop/javax/swing/package-summary.html'),
 ('Custom painting', 'https://docs.oracle.com/javase/tutorial/uiswing/painting/step2.html'),
 ('Graphics / drawLine', 'https://docs.oracle.com/en/java/javase/25/docs/api/java.desktop/java/awt/Graphics.html#drawLine(int,int,int,int)'),
]
for i, (label,url) in enumerate(refs):
    x=42+(i%2)*260
    yy=103-(i//2)*22
    ltr(label, x, yy, 10, 'Arabic', BLUE)
    c.linkURL(url, (x,yy-3,x+220,yy+12), relative=0, thickness=0)
c.save()
reader = PdfReader(str(OUT))
assert len(reader.pages) == 3
assert 'g2.drawLine(60, 150, 460, 150);' in reader.pages[1].extract_text()
print(f'Created {OUT.resolve()} ({len(reader.pages)} pages)')
