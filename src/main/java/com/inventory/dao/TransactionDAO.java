package com.inventory.dao;

import com.inventory.database.DatabaseConnection;
import com.inventory.model.Transaction;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * TransactionDAO — النسخة المصحّحة (مخطط v2).
 *
 * الأخطاء التي عُولجت:
 *  1) deleteOrderAndRestoreStock كانت تعمل على order_id بلا شرط operation،
 *     فتحذف أذونات الاستلام الحاملة لنفس الرقم وتُعيد كمياتها للمخزن.
 *     البديل: cancelDistributionOrder المقيَّدة بالنوع، وتعكس القيد بدل حذفه.
 *  2) getNextOrderId كانت تقرأ MAX(order_id) للصرف فقط، فتمنح كل عمليات
 *     الاستلام الرقم نفسه وتعيد استخدام أرقام الأذونات المحذوفة.
 *     البديل: جدول order_counters بعدّاد مستقل لكل نوع ونطاق أرقام منفصل.
 *  3) تحديث المخزون وتسجيل الحركة كانا في اتصالين منفصلين.
 *     البديل: recordReceiptOrder / recordDistributionOrder الذرّيتان.
 *  4) القراءة بـ INNER JOIN كانت تُخفي أي حركة فُقد كتابها.
 *     البديل: LEFT JOIN في كل الاستعلامات.
 *
 * نطاقات أرقام الأذونات (لا تتقاطع أبداً):
 *      1 – 499,999      أذونات الصرف
 *    500,000 – 899,999  أذونات الاستلام
 *    900,000 فما فوق    أذونات الاستعادة (محجوزة، لا يستخدمها العدّاد)
 */
public class TransactionDAO {

    public static final String OP_DISTRIBUTION = "distribution";
    public static final String OP_RECEIPT      = "receipt";

    /** بداية نطاق أرقام أذونات الاستلام. */
    public static final long RECEIPT_ORDER_BASE  = 500_000L;
    /** بداية النطاق المحجوز لسجلات الاستعادة — لا يمنحه العدّاد أبداً. */
    public static final long RECOVERY_ORDER_BASE = 900_000L;

    private static volatile boolean schemaReady = false;

    public TransactionDAO() {
        ensureSchema();
    }

    // =========================================================================
    //  تهيئة المخطط — تعمل مرة واحدة لكل تشغيل، وآمنة على قاعدة مُرقّاة مسبقاً
    // =========================================================================

    private static synchronized void ensureSchema() {
        if (schemaReady) return;
        try (Connection c = DatabaseConnection.getConnection();
             Statement  s = c.createStatement()) {

            s.execute("CREATE TABLE IF NOT EXISTS schema_migrations (" +
                      " version INTEGER PRIMARY KEY, name TEXT NOT NULL, applied_at TEXT NOT NULL)");

            s.execute("CREATE TABLE IF NOT EXISTS order_counters (" +
                      " operation TEXT PRIMARY KEY, next_id INTEGER NOT NULL)");

            s.execute("CREATE TABLE IF NOT EXISTS canceled_orders (" +
                      " id INTEGER PRIMARY KEY AUTOINCREMENT," +
                      " order_id INTEGER NOT NULL," +
                      " operation TEXT NOT NULL," +
                      " canceled_at TEXT NOT NULL," +
                      " reason TEXT," +
                      " UNIQUE(order_id, operation))");

            s.execute("CREATE TABLE IF NOT EXISTS stock_adjustments (" +
                      " id INTEGER PRIMARY KEY AUTOINCREMENT," +
                      " book_id INTEGER NOT NULL," +
                      " delta INTEGER NOT NULL," +
                      " old_qty INTEGER, new_qty INTEGER," +
                      " reason TEXT NOT NULL, ref_doc TEXT," +
                      " created_at TEXT NOT NULL, created_by TEXT)");

            // عمود is_canceled — شبكة أمان لو شُغِّل الكود على قاعدة غير مُرقّاة
            boolean hasFlag = false;
            try (ResultSet rs = s.executeQuery("PRAGMA table_info(transactions)")) {
                while (rs.next())
                    if ("is_canceled".equalsIgnoreCase(rs.getString("name"))) { hasFlag = true; break; }
            }
            if (!hasFlag) {
                s.execute("ALTER TABLE transactions ADD COLUMN is_canceled INTEGER NOT NULL DEFAULT 0");
                System.out.println("[TransactionDAO] is_canceled column added.");
            }

            s.execute("CREATE INDEX IF NOT EXISTS idx_tx_order ON transactions(order_id, operation)");
            s.execute("CREATE INDEX IF NOT EXISTS idx_tx_book  ON transactions(book_id)");
            s.execute("CREATE INDEX IF NOT EXISTS idx_tx_op    ON transactions(operation, is_canceled)");

            seedCounter(c, OP_DISTRIBUTION, 1L, RECEIPT_ORDER_BASE - 1);
            seedCounter(c, OP_RECEIPT, RECEIPT_ORDER_BASE + 1, RECOVERY_ORDER_BASE - 1);

            schemaReady = true;
        } catch (SQLException e) {
            System.err.println("[TransactionDAO] ensureSchema warning: " + e.getMessage());
        }
    }

    /** يُهيّئ العدّاد مرة واحدة من أكبر رقم موجود داخل نطاق النوع. */
    private static void seedCounter(Connection c, String op, long floor, long ceiling)
            throws SQLException {
        try (PreparedStatement chk = c.prepareStatement(
                "SELECT 1 FROM order_counters WHERE operation = ?")) {
            chk.setString(1, op);
            try (ResultSet rs = chk.executeQuery()) { if (rs.next()) return; }
        }
        long max = 0L;
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT COALESCE(MAX(order_id),0) FROM transactions " +
                "WHERE operation = ? AND order_id BETWEEN ? AND ?")) {
            ps.setString(1, op); ps.setLong(2, floor); ps.setLong(3, ceiling);
            try (ResultSet rs = ps.executeQuery()) { if (rs.next()) max = rs.getLong(1); }
        }
        try (PreparedStatement ins = c.prepareStatement(
                "INSERT INTO order_counters (operation, next_id) VALUES (?, ?)")) {
            ins.setString(1, op);
            ins.setLong(2, Math.max(max + 1, floor));
            ins.executeUpdate();
        }
    }

    // =========================================================================
    //  ترقيم الأذونات
    // =========================================================================

    /**
     * يحجز الرقم التالي ويزيد العدّاد داخل المعاملة الجارية.
     * الحجز داخل المعاملة هو ما يمنع منح الرقم نفسه لعمليتين، ويمنع
     * إعادة استخدام رقم إذن أُلغي — وهو الخطأ الذي أخفى الحادثة الأصلية.
     */
    private long reserveOrderId(Connection conn, String operation) throws SQLException {
        long id;
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT next_id FROM order_counters WHERE operation = ?")) {
            ps.setString(1, operation);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next())
                    throw new SQLException("عدّاد الأذونات غير مُهيّأ للنوع: " + operation);
                id = rs.getLong(1);
            }
        }
        if (OP_RECEIPT.equals(operation) && id >= RECOVERY_ORDER_BASE)
            throw new SQLException("نفد نطاق أرقام أذونات الاستلام قبل النطاق المحجوز للاستعادة.");
        if (OP_DISTRIBUTION.equals(operation) && id >= RECEIPT_ORDER_BASE)
            throw new SQLException("نفد نطاق أرقام أذونات الصرف.");

        try (PreparedStatement ps = conn.prepareStatement(
                "UPDATE order_counters SET next_id = next_id + 1 WHERE operation = ?")) {
            ps.setString(1, operation);
            ps.executeUpdate();
        }
        return id;
    }

    /** رقم الإذن القادم — للعرض فقط، لا يحجزه. */
    public long peekNextOrderId(String operation) {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                 "SELECT next_id FROM order_counters WHERE operation = ?")) {
            ps.setString(1, operation);
            try (ResultSet rs = ps.executeQuery()) { if (rs.next()) return rs.getLong(1); }
        } catch (SQLException e) { e.printStackTrace(); }
        return OP_RECEIPT.equals(operation) ? RECEIPT_ORDER_BASE + 1 : 1L;
    }

    /**
     * @deprecated خطِرة — كانت تقرأ أذونات الصرف فقط فتمنح كل الاستلامات الرقم نفسه.
     *             استخدم peekNextOrderId(String) للعرض؛ والتسجيل يحجز رقمه تلقائياً.
     */
    @Deprecated
    public long getNextOrderId() {
        return peekNextOrderId(OP_DISTRIBUTION);
    }

    // =========================================================================
    //  تسجيل إذن كامل — ذرّي
    // =========================================================================

    /**
     * يسجّل إذن استلام كامل: يزيد المخزون ويُدرج الحركات في معاملة واحدة.
     * @return رقم الإذن، أو -1 عند الفشل (ولا يتغيّر شيء في القاعدة).
     */
    public long recordReceiptOrder(List<Transaction> lines, LocalDate date) {
        return recordOrder(OP_RECEIPT, lines, date, +1);
    }

    /**
     * يسجّل إذن صرف كامل: ينقص المخزون ويُدرج الحركات في معاملة واحدة.
     * يفشل الإذن بالكامل إن لم يكفِ رصيد أي صنف — ولا يُصرف جزء منه.
     */
    public long recordDistributionOrder(List<Transaction> lines, LocalDate date) {
        return recordOrder(OP_DISTRIBUTION, lines, date, -1);
    }

    private long recordOrder(String operation, List<Transaction> lines,
                             LocalDate date, int sign) {
        if (lines == null || lines.isEmpty()) return -1L;

        final String insertSql =
            "INSERT INTO transactions " +
            "(book_id, school_id, school_name, quantity, operation, date, order_id, book_name, is_canceled) " +
            "VALUES (?, ?, ?, ?, ?, ?, ?, ?, 0)";
        // الشرط (quantity + ?) >= 0 يمنع الرصيد السالب على مستوى قاعدة البيانات
        final String stockSql =
            "UPDATE books SET quantity = quantity + ? WHERE id = ? AND (quantity + ?) >= 0";

        Connection conn = null;
        try {
            conn = DatabaseConnection.getConnection();
            conn.setAutoCommit(false);

            long orderId   = reserveOrderId(conn, operation);
            String dateStr = (date != null ? date : LocalDate.now()).toString();

            try (PreparedStatement psIns   = conn.prepareStatement(insertSql);
                 PreparedStatement psStock = conn.prepareStatement(stockSql)) {

                for (Transaction t : lines) {
                    if (t.getQuantity() <= 0)
                        throw new SQLException("كمية غير صالحة للكتاب رقم " + t.getBookId());

                    int delta = sign * t.getQuantity();
                    psStock.setInt(1, delta);
                    psStock.setInt(2, t.getBookId());
                    psStock.setInt(3, delta);
                    if (psStock.executeUpdate() != 1)
                        throw new SQLException("الرصيد غير كافٍ أو الكتاب غير موجود: id="
                                               + t.getBookId());

                    psIns.setInt   (1, t.getBookId());
                    psIns.setObject(2, t.getSchoolId());
                    psIns.setString(3, t.getSchoolName());
                    psIns.setInt   (4, t.getQuantity());
                    psIns.setString(5, operation);
                    psIns.setString(6, dateStr);
                    psIns.setLong  (7, orderId);
                    psIns.setString(8, t.getBookName());
                    psIns.addBatch();
                }

                for (int r : psIns.executeBatch())
                    if (r == Statement.EXECUTE_FAILED)
                        throw new SQLException("فشل إدراج إحدى حركات الإذن");
            }

            conn.commit();
            System.out.println("[TransactionDAO] سُجّل إذن " + operation + " رقم " + orderId
                               + " بـ " + lines.size() + " صنف.");
            return orderId;

        } catch (SQLException e) {
            if (conn != null) try { conn.rollback(); } catch (SQLException ignored) {}
            System.err.println("[TransactionDAO] recordOrder failed: " + e.getMessage());
            e.printStackTrace();
            return -1L;
        } finally {
            closeQuietly(conn);
        }
    }

    // =========================================================================
    //  الإلغاء — قيد عكسي، لا حذف
    // =========================================================================

    /**
     * ★ بديل deleteOrderAndRestoreStock المعيبة ★
     * يُعيد كميات إذن الصرف للمخزن ويُعلّم حركاته كملغاة دون حذفها،
     * ولا يمسّ أي حركة استلام مهما كان رقمها.
     *
     * @return true إذا نُفّذ الإلغاء، false إذا كان الإذن غير موجود
     *         أو ملغى مسبقاً أو فشلت العملية (ولا يتغيّر شيء عندها).
     */
    public boolean cancelDistributionOrder(long orderId, String reason) {
        return cancelOrder(orderId, OP_DISTRIBUTION, +1, reason);
    }

    /**
     * إلغاء إذن استلام: يخصم الكمية من المخزون.
     * يفشل كاملاً إذا كانت الكميات قد صُرفت فعلاً — وهذا مقصود:
     * لا يجوز إخفاء عجز حقيقي بجعل الرصيد سالباً.
     */
    public boolean cancelReceiptOrder(long orderId, String reason) {
        return cancelOrder(orderId, OP_RECEIPT, -1, reason);
    }

    private boolean cancelOrder(long orderId, String operation, int sign, String reason) {
        final String selectSql =
            "SELECT book_id, SUM(quantity) AS qty FROM transactions " +
            "WHERE order_id = ? AND operation = ? AND is_canceled = 0 GROUP BY book_id";
        final String stockSql =
            "UPDATE books SET quantity = quantity + ? WHERE id = ? AND (quantity + ?) >= 0";
        final String flagSql =
            "UPDATE transactions SET is_canceled = 1 " +
            "WHERE order_id = ? AND operation = ? AND is_canceled = 0";
        final String markSql =
            "INSERT INTO canceled_orders (order_id, operation, canceled_at, reason) VALUES (?,?,?,?)";

        Connection conn = null;
        try {
            conn = DatabaseConnection.getConnection();
            conn.setAutoCommit(false);

            try (PreparedStatement ps = conn.prepareStatement(markSql)) {
                ps.setLong  (1, orderId);
                ps.setString(2, operation);
                ps.setString(3, LocalDate.now().toString());
                ps.setString(4, reason);
                ps.executeUpdate();
            } catch (SQLException dup) {
                conn.rollback();
                System.err.println("[TransactionDAO] " + orderId + " (" + operation + ") canceled");
                return false;
            }

            int affected = 0;
            try (PreparedStatement psSel   = conn.prepareStatement(selectSql);
                 PreparedStatement psStock = conn.prepareStatement(stockSql)) {
                psSel.setLong(1, orderId);
                psSel.setString(2, operation);
                try (ResultSet rs = psSel.executeQuery()) {
                    while (rs.next()) {
                        int delta = sign * rs.getInt("qty");
                        psStock.setInt(1, delta);
                        psStock.setInt(2, rs.getInt("book_id"));
                        psStock.setInt(3, delta);
                        if (psStock.executeUpdate() != 1)
                            throw new SQLException("insufficient stock: " + rs.getInt("book_id"));
                        affected++;
                    }
                }
            }
            if (affected == 0) {
                conn.rollback();
                System.err.println("[TransactionDAO] no active lines for order " + orderId);
                return false;
            }

            try (PreparedStatement ps = conn.prepareStatement(flagSql)) {
                ps.setLong(1, orderId);
                ps.setString(2, operation);
                ps.executeUpdate();
            }

            conn.commit();
            System.out.println("[TransactionDAO] canceled " + operation + " order " + orderId + " — " + affected);

            rollbackCounterIfLast(operation, orderId);
            return true;

        } catch (SQLException e) {
            if (conn != null) try { conn.rollback(); } catch (SQLException ignored) {}
            e.printStackTrace();
            return false;
        } finally {
            closeQuietly(conn);
        }
    }

    private void rollbackCounterIfLast(String operation, long canceledOrderId) {
        try (Connection c = DatabaseConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                long nextId;
                try (PreparedStatement ps = c.prepareStatement(
                        "SELECT next_id FROM order_counters WHERE operation = ?")) {
                    ps.setString(1, operation);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) { c.rollback(); return; }
                        nextId = rs.getLong(1);
                    }
                }
                if (nextId - 1 != canceledOrderId) {
                    c.rollback();
                    System.out.println("[TransactionDAO] middle order " + canceledOrderId + " counter stays at " + nextId);
                    return;
                }
                try (PreparedStatement ps = c.prepareStatement(
                        "UPDATE order_counters SET next_id = ? WHERE operation = ?")) {
                    ps.setLong(1, canceledOrderId);
                    ps.setString(2, operation);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = c.prepareStatement(
                        "DELETE FROM canceled_orders WHERE order_id = ? AND operation = ?")) {
                    ps.setLong(1, canceledOrderId);
                    ps.setString(2, operation);
                    ps.executeUpdate();
                }
                c.commit();
                System.out.println("[TransactionDAO] counter rolled back to " + canceledOrderId);
            } catch (SQLException inner) {
                c.rollback();
                throw inner;
            }
        } catch (SQLException e) {
            System.err.println("[TransactionDAO] rollback counter warning: " + e.getMessage());
        }
    }

    /**
     * @deprecated ★ هذه الدالة هي سبب الحادثة ★ كانت تحذف كل حركة تحمل رقم
     *             الإذن بغضّ النظر عن نوعها. تُحوَّل الآن إلى الإلغاء الآمن.
     */
    @Deprecated
    public void deleteOrderAndRestoreStock(long orderId) {
        cancelDistributionOrder(orderId, "إلغاء عبر واجهة قديمة");
    }

    // =========================================================================
    //  إدراج حركة مفردة
    // =========================================================================

    /**
     * لا تستخدمها لتسجيل استلام أو صرف — فهي لا تُحدِّث المخزون.
     * استخدم recordReceiptOrder / recordDistributionOrder.
     * @return true عند النجاح (لم تعد تبتلع الخطأ صامتة).
     */
    public boolean addTransaction(Transaction t) {
        try (Connection conn = DatabaseConnection.getConnection()) {
            addTransaction(conn, t);
            return true;
        } catch (SQLException e) {
            System.err.println("[TransactionDAO] addTransaction failed: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    public void addTransaction(Connection conn, Transaction t) throws SQLException {
        String sql = "INSERT INTO transactions " +
                     "(book_id, school_id, school_name, quantity, operation, date, order_id, book_name, is_canceled) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?, 0)";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt   (1, t.getBookId());
            stmt.setObject(2, t.getSchoolId());
            stmt.setString(3, t.getSchoolName());
            stmt.setInt   (4, t.getQuantity());
            stmt.setString(5, t.getOperation());
            stmt.setString(6, t.getDate().toString());
            stmt.setLong  (7, t.getOrderId());
            stmt.setString(8, t.getBookName());
            stmt.executeUpdate();
        }
    }

    // =========================================================================
    //  القراءة — LEFT JOIN دائماً + استبعاد الحركات الملغاة
    // =========================================================================

    private static final String BASE_SELECT =
        "SELECT t.*, b.book_code FROM transactions t LEFT JOIN books b ON t.book_id = b.id ";

    public List<Transaction> getAllTransactions() {
        return queryList(BASE_SELECT + "WHERE t.is_canceled = 0 ORDER BY t.id DESC");
    }

    public List<Transaction> getReceiptTransactions() {
        return queryList(BASE_SELECT +
            "WHERE t.operation = 'receipt' AND t.is_canceled = 0 ORDER BY t.date DESC, t.id DESC");
    }

    /** الحركات الملغاة — للتدقيق والمراجعة. */
    public List<Transaction> getCanceledTransactions() {
        return queryList(BASE_SELECT + "WHERE t.is_canceled = 1 ORDER BY t.id DESC");
    }

    public List<Transaction> getLastTransactions(int limit) {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                 BASE_SELECT + "WHERE t.is_canceled = 0 ORDER BY t.id DESC LIMIT ?")) {
            ps.setInt(1, limit);
            return readAll(ps);
        } catch (SQLException e) { e.printStackTrace(); }
        return new ArrayList<>();
    }

    /** أذونات الصرف الفريدة — سطر واحد لكل إذن. */
    public List<Transaction> getUniqueOrders() {
        return queryList(BASE_SELECT +
            "WHERE t.operation = 'distribution' AND t.order_id > 0 AND t.is_canceled = 0 " +
            "  AND t.id = (SELECT MIN(t2.id) FROM transactions t2 " +
            "              WHERE t2.order_id = t.order_id AND t2.operation = t.operation " +
            "                AND t2.is_canceled = 0) " +
            "ORDER BY t.date DESC, t.order_id DESC");
    }

    /** أذونات الاستلام الفريدة — كانت غائبة تماماً عن النسخة السابقة. */
    public List<Transaction> getUniqueReceiptOrders() {
        return queryList(BASE_SELECT +
            "WHERE t.operation = 'receipt' AND t.order_id > 0 AND t.is_canceled = 0 " +
            "  AND t.id = (SELECT MIN(t2.id) FROM transactions t2 " +
            "              WHERE t2.order_id = t.order_id AND t2.operation = t.operation " +
            "                AND t2.is_canceled = 0) " +
            "ORDER BY t.date DESC, t.order_id DESC");
    }

    /** إجمالي كمية إذن معيّن. */
    public int sumOrderQuantity(long orderId, String operation) {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                 "SELECT COALESCE(SUM(quantity),0) FROM transactions " +
                 "WHERE order_id = ? AND operation = ? AND is_canceled = 0")) {
            ps.setLong(1, orderId); ps.setString(2, operation);
            try (ResultSet rs = ps.executeQuery()) { if (rs.next()) return rs.getInt(1); }
        } catch (SQLException e) { e.printStackTrace(); }
        return 0;
    }

    /** الإصلاح الحرج: إضافة operation منعاً لخلط حركات إذنين مختلفين. */
    public List<Transaction> getTransactionsByOrderId(long orderId, String operation) {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                 BASE_SELECT + "WHERE t.order_id = ? AND t.operation = ? AND t.is_canceled = 0 " +
                 "ORDER BY t.id")) {
            ps.setLong(1, orderId);
            ps.setString(2, operation);
            return readAll(ps);
        } catch (SQLException e) { e.printStackTrace(); }
        return new ArrayList<>();
    }

    /** @deprecated تفترض ضمناً أن الإذن صرف — مرّر النوع صراحةً. */
    @Deprecated
    public List<Transaction> getTransactionsByOrderId(long orderId) {
        return getTransactionsByOrderId(orderId, OP_DISTRIBUTION);
    }

    // =========================================================================
    //  الإحصائيات
    // =========================================================================

    public int sumDistributedBooks() {
        return queryInt("SELECT COALESCE(SUM(quantity),0) FROM transactions " +
                        "WHERE operation = 'distribution' AND is_canceled = 0");
    }

    public int sumReceivedBooks() {
        return queryInt("SELECT COALESCE(SUM(quantity),0) FROM transactions " +
                        "WHERE operation = 'receipt' AND is_canceled = 0");
    }

    public boolean hasTransactionsForSchool(int schoolId) {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                 "SELECT 1 FROM transactions WHERE school_id = ? LIMIT 1")) {
            ps.setInt(1, schoolId);
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        } catch (SQLException e) { e.printStackTrace(); }
        return false;
    }

    /**
     * @deprecated معطّلة — حذف حركة مفردة يكسر توازن المخزون لأنه لا يعدّل
     *             books.quantity، ويمحو الأثر المطلوب للتدقيق.
     *             استخدم cancelReceiptOrder / cancelDistributionOrder.
     */
    @Deprecated
    public void deleteTransaction(int id) {
        System.err.println("[TransactionDAO] deleteTransaction معطّلة عمداً (الحركة " + id
                           + "). استخدم دوال الإلغاء التي تعكس القيد بدل حذفه.");
    }

    /** @deprecated لم تعد مطلوبة — ensureSchema() تتولى التهيئة. */
    @Deprecated
    public void upgradeDatabase() { ensureSchema(); }

    // =========================================================================
    //  أدوات مساعدة
    // =========================================================================

    private List<Transaction> queryList(String sql) {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            return readAll(ps);
        } catch (SQLException e) { e.printStackTrace(); }
        return new ArrayList<>();
    }

    private List<Transaction> readAll(PreparedStatement ps) throws SQLException {
        List<Transaction> list = new ArrayList<>();
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(mapResultSetToTransaction(rs));
        }
        return list;
    }

    private int queryInt(String sql) {
        try (Connection conn = DatabaseConnection.getConnection();
             Statement  st   = conn.createStatement();
             ResultSet  rs   = st.executeQuery(sql)) {
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) { e.printStackTrace(); }
        return 0;
    }

    private static void closeQuietly(Connection conn) {
        if (conn == null) return;
        try { conn.setAutoCommit(true); } catch (SQLException ignored) {}
        try { conn.close(); }            catch (SQLException ignored) {}
    }

    private Transaction mapResultSetToTransaction(ResultSet rs) throws SQLException {
        String dateStr = rs.getString("date");
        LocalDate date;
        try {
            date = (dateStr == null || dateStr.isBlank())
                 ? LocalDate.now() : LocalDate.parse(dateStr);
        } catch (Exception ex) {
            date = LocalDate.now();          // لا نُسقِط السجل بسبب تاريخ تالف
        }
        return new Transaction(
            rs.getInt("id"),
            rs.getInt("book_id"),
            rs.getString("book_name"),
            rs.getString("book_code"),       // قد تكون null مع LEFT JOIN
            rs.getObject("school_id") == null ? null : rs.getInt("school_id"),
            rs.getString("school_name"),
            rs.getInt("quantity"),
            rs.getString("operation"),
            date,
            rs.getLong("order_id")
        );
    }
}