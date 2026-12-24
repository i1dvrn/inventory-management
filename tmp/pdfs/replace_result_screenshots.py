from pathlib import Path
from io import BytesIO
import hashlib
from PIL import Image
from reportlab.pdfgen import canvas
from pypdf import PdfReader, PdfWriter
from pypdf.generic import ContentStream, NameObject, FloatObject

folder = Path('output/pdf/student_versions')
new_path = Path('C:/Users/monta/AppData/Local/Temp/codex-clipboard-17c19c69-8f0f-4a56-bf38-f3927a86ed69.png')
mont = folder / 'المنتصر بالله علي_6588.pdf'
mont_before = hashlib.sha256(mont.read_bytes()).digest()
new_image = Image.open(new_path)
new_w, new_h = new_image.size
expected_image = hashlib.sha256(new_image.convert('RGB').tobytes()).digest()

# Import the supplied PNG directly as a PDF image without editing its pixels.
image_pdf = BytesIO()
c = canvas.Canvas(image_pdf, pagesize=(new_w, new_h))
c.drawImage(str(new_path), 0, 0, width=new_w, height=new_h)
c.save()
template = PdfReader(image_pdf)
image_resources = template.pages[0]['/Resources']['/XObject']
image_key = next(iter(image_resources))

for number in ('6571', '6587', '6553'):
    path = next(folder.glob('*_' + number + '.pdf'))
    before = path.read_bytes()
    reader = PdfReader(BytesIO(before))
    original_text = [page.extract_text() for page in reader.pages]
    original_source = reader.attachments['StraightLine.java'][0]
    writer = PdfWriter()
    writer.clone_document_from_reader(reader)
    replacements = 0
    for page in writer.pages:
        target_images = [im for im in page.images if im.image.size == (1468, 757)]
        if not target_images:
            continue
        assert len(target_images) == 1
        target_name = '/' + target_images[0].name.rsplit('.', 1)[0]
        stream = ContentStream(page.get_contents(), writer)
        for i, (args, op) in enumerate(stream.operations):
            if op != b'Do' or str(args[0]) != target_name:
                continue
            matrix_args, matrix_op = stream.operations[i - 1]
            assert matrix_op == b'cm'
            w, b, c, h, x, y = map(float, matrix_args)
            assert b == 0 and c == 0
            scale = min(w / new_w, h / new_h)
            fit_w, fit_h = new_w * scale, new_h * scale
            matrix = [fit_w, 0, 0, fit_h, x + (w-fit_w)/2, y + (h-fit_h)/2]
            stream.operations[i - 1] = ([FloatObject(v) for v in matrix], b'cm')
            replacements += 1
        page['/Resources']['/XObject'][NameObject(target_name)] = image_resources.raw_get(image_key).clone(writer)
        page.replace_contents(stream)
    assert replacements == 1
    out = BytesIO()
    writer.write(out)
    after = PdfReader(BytesIO(out.getvalue()))
    assert [page.extract_text() for page in after.pages] == original_text
    assert after.attachments['StraightLine.java'][0] == original_source
    assert any(hashlib.sha256(im.image.convert('RGB').tobytes()).digest() == expected_image for page in after.pages for im in page.images)
    Path('tmp/pdfs/before_image_update_' + number + '.pdf').write_bytes(before)
    path.write_bytes(out.getvalue())
    print(number + ': replaced one image, preserved text and Java attachment')

assert hashlib.sha256(mont.read_bytes()).digest() == mont_before
print('6588: unchanged, verified by SHA-256')
