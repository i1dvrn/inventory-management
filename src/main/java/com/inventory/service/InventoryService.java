package com.inventory.service;

import com.inventory.dao.BookDAO;
import com.inventory.dao.SchoolDAO;
import com.inventory.dao.TransactionDAO;
import com.inventory.model.Book;
import com.inventory.model.School;
import com.inventory.model.Transaction;

import java.time.LocalDate;
import java.util.List;

/**
 * InventoryService — النسخة المصحّحة.
 *
 * ★ الخلل في النسخة السابقة ★
 * كلٌّ من distributeBook و receiveBook كانت تنفّذ عمليتين غير مترابطتين:
 *
 *     bookDAO.updateQuantity(bookId, newQuantity);   // اتصال أول: المخزون
 *     transactionDAO.addTransaction(t);              // اتصال ثانٍ: السجل
 *
 * فإذا فشل الثاني تغيّر المخزون بلا سجل يفسّره — وهذه إحدى الطرق التي
 * يفترق بها الرصيد عن سجل الحركات. كما كانتا ترجعان void، فلا تعرف
 * الواجهة المستدعية إن نجحت العملية أم لا.
 *
 * ★ ما تغيّر ★
 *  - كل العمليات تمرّ عبر recordReceiptOrder / recordDistributionOrder
 *    الذرّيتين: إما يتغيّر المخزون ويُسجَّل الأثر معاً، أو لا يتغيّر شيء.
 *  - رقم الإذن يُحجز داخل المعاملة من عدّاد مستقل لكل نوع.
 *  - الدوال تُعيد رقم الإذن (أو -1) بدل void.
 */
public class InventoryService {

    private final BookDAO        bookDAO        = new BookDAO();
    private final SchoolDAO      schoolDAO      = new SchoolDAO();
    private final TransactionDAO transactionDAO = new TransactionDAO();

    // =========================================================================
    //  الصرف
    // =========================================================================

    /**
     * صرف كتاب واحد إلى مدرسة، في إذن صرف مستقل.
     * @return رقم إذن الصرف، أو -1 عند الفشل (ولا يتغيّر المخزون).
     */
    public long distributeBook(int bookId, int schoolId, int quantity) {
        Book book = bookDAO.getBookById(bookId);
        if (book == null) {
            System.err.println("❌ الكتاب غير موجود: id=" + bookId);
            return -1L;
        }
        School school = schoolDAO.getSchoolById(schoolId);
        if (school == null) {
            System.err.println("❌ المدرسة غير موجودة: id=" + schoolId);
            return -1L;
        }
        if (quantity <= 0) {
            System.err.println("❌ كمية غير صالحة: " + quantity);
            return -1L;
        }

        Transaction t = new Transaction(bookId, schoolId, quantity,
                TransactionDAO.OP_DISTRIBUTION, LocalDate.now(), 0L);
        t.setBookName(book.getBookName());
        t.setSchoolName(school.getSchoolName());

        long orderId = transactionDAO.recordDistributionOrder(List.of(t), LocalDate.now());
        if (orderId < 0) {
            // التحقق من الرصيد يتم داخل المعاملة نفسها، لا قبلها
            System.err.println("❌ فشل الصرف — الرصيد غير كافٍ أو خطأ في القاعدة. "
                             + "لم يتغيّر المخزون. (المتاح وقت القراءة: "
                             + book.getQuantity() + ")");
            return -1L;
        }
        System.out.println("✅ صُرفت " + quantity + " نسخة من [" + book.getBookName()
                + "] إلى مدرسة " + school.getSchoolName()
                + " — إذن صرف رقم " + orderId);
        return orderId;
    }

    /**
     * صرف عدة أصناف إلى مدرسة واحدة في إذن صرف واحد.
     * إما تنجح كل الأصناف أو لا يُصرف شيء.
     */
    public long distributeOrder(List<Transaction> lines) {
        return transactionDAO.recordDistributionOrder(lines, LocalDate.now());
    }

    // =========================================================================
    //  الاستلام
    // =========================================================================

    /**
     * استلام كتاب واحد إلى المخزن، في إذن استلام مستقل.
     * @return رقم إذن الاستلام، أو -1 عند الفشل (ولا يتغيّر المخزون).
     */
    public long receiveBook(int bookId, int quantity) {
        Book book = bookDAO.getBookById(bookId);
        if (book == null) {
            System.err.println("❌ الكتاب غير موجود: id=" + bookId);
            return -1L;
        }
        if (quantity <= 0) {
            System.err.println("❌ كمية غير صالحة: " + quantity);
            return -1L;
        }

        Transaction t = new Transaction(bookId, null, quantity,
                TransactionDAO.OP_RECEIPT, LocalDate.now(), 0L);
        t.setBookName(book.getBookName());

        long orderId = transactionDAO.recordReceiptOrder(List.of(t), LocalDate.now());
        if (orderId < 0) {
            System.err.println("❌ فشل الاستلام — لم يتغيّر المخزون.");
            return -1L;
        }
        System.out.println("✅ استُلمت " + quantity + " نسخة من [" + book.getBookName()
                + "] — إذن استلام رقم " + orderId);
        return orderId;
    }

    /** استلام عدة أصناف في إذن استلام واحد. */
    public long receiveOrder(List<Transaction> lines) {
        return transactionDAO.recordReceiptOrder(lines, LocalDate.now());
    }

    // =========================================================================
    //  الإلغاء
    // =========================================================================

    public boolean cancelDistributionOrder(long orderId, String reason) {
        return transactionDAO.cancelDistributionOrder(orderId, reason);
    }

    public boolean cancelReceiptOrder(long orderId, String reason) {
        return transactionDAO.cancelReceiptOrder(orderId, reason);
    }

    // =========================================================================
    //  التوافق مع النداءات القديمة
    // =========================================================================

    /**
     * @deprecated رقم الإذن لم يعد يُمرَّر من الخارج — يُحجز داخل المعاملة.
     *             هذه النسخة تتجاهل orderId وتستدعي المسار الآمن.
     */
    @Deprecated
    public void distributeBook(int bookId, int schoolId, int quantity, long orderId) {
        distributeBook(bookId, schoolId, quantity);
    }

    /** @deprecated انظر distributeBook(int,int,int,long). */
    @Deprecated
    public void receiveBook(int bookId, int quantity, long orderId) {
        receiveBook(bookId, quantity);
    }

    /**
     * @deprecated كانت تُعيد MAX(order_id)+1 لأذونات الصرف فقط، فتمنح
     *             الاستلام والصرف أرقاماً متصادمة وتعيد استخدام الأرقام الملغاة.
     *             استخدم transactionDAO.peekNextOrderId(String) للعرض فقط.
     */
    @Deprecated
    public long generateNextOrderId() {
        return transactionDAO.peekNextOrderId(TransactionDAO.OP_DISTRIBUTION);
    }
}
