from pathlib import Path
from io import BytesIO
import hashlib
from PIL import Image
from reportlab.pdfgen import canvas
from pypdf import PdfReader, PdfWriter
from pypdf.generic import ContentStream, NameObject, FloatObject

folder = Path('output/pdf/student_versions')
path = folder / 'المنتصر بالله علي_6588.pdf'
others = {p:hashlib.sha256(p.read_bytes()).digest() for p in folder.glob('*.pdf') if p != path}
new_path = Path('C:/Users/monta/AppData/Local/Temp/codex-clipboard-3676f9d0-0056-4b7c-bfb1-0983e5042be6.png')
im = Image.open(new_path)
nw, nh = im.size
buf = BytesIO()
c = canvas.Canvas(buf, pagesize=(nw,nh))
c.drawImage(str(new_path),0,0,width=nw,height=nh)
c.save()
template = PdfReader(buf)
resources = template.pages[0]['/Resources']['/XObject']
key = next(iter(resources))
before = path.read_bytes()
reader = PdfReader(BytesIO(before))
texts = [p.extract_text() for p in reader.pages]
source = reader.attachments['StraightLine.java'][0]
writer = PdfWriter()
writer.clone_document_from_reader(reader)
count = 0
for page in writer.pages:
    targets = [image for image in page.images if image.image.size == (1090,797)]
    if not targets: continue
    assert len(targets)==1
    name = '/' + targets[0].name.rsplit('.',1)[0]
    content = ContentStream(page.get_contents(),writer)
    for i,(args,op) in enumerate(content.operations):
        if op == b'Do' and str(args[0]) == name:
            matrix,operation = content.operations[i-1]
            assert operation==b'cm'
            w,b,c,h,x,y = map(float,matrix)
            assert b==c==0
            scale=min(w/nw,h/nh)
            fw,fh=nw*scale,nh*scale
            content.operations[i-1]=([FloatObject(v) for v in [fw,0,0,fh,x+(w-fw)/2,y+(h-fh)/2]],b'cm')
            count+=1
    page['/Resources']['/XObject'][NameObject(name)]=resources.raw_get(key).clone(writer)
    page.replace_contents(content)
assert count==1
out=BytesIO()
writer.write(out)
check=PdfReader(BytesIO(out.getvalue()))
assert texts==[p.extract_text() for p in check.pages]
assert source==check.attachments['StraightLine.java'][0]
assert any(image.image.size==(1468,757) for p in check.pages for image in p.images)
expected=hashlib.sha256(im.convert('RGB').tobytes()).digest()
assert any(hashlib.sha256(image.image.convert('RGB').tobytes()).digest()==expected for p in check.pages for image in p.images)
Path('tmp/pdfs/before_mont_code_update.pdf').write_bytes(before)
path.write_bytes(out.getvalue())
assert all(hashlib.sha256(p.read_bytes()).digest()==digest for p,digest in others.items())
print('Replaced code screenshot; text, output screenshot, attachment and other PDFs preserved.')
