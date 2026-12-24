package com.inventory.dao;

import com.inventory.database.DatabaseConnection;
import com.inventory.model.Book;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * BookDAO — طبقة الوصول إلى بيانات الكتب.
 *
 * التغيير الجوهري (نظام الصفوف المتعددة):
 *  - جدول book_grades (book_id, grade) هو المصدر الحقيقي لصفوف كل كتاب.
 *  - جميع الاستعلامات تجلب الصفوف عبر GROUP_CONCAT subquery.
 *  - getBooksByGrades(List) تُعيد كتباً DISTINCT بدون تكرار.
 */
public class BookDAO {

    // =========================================================================
    //  ضمان وجود الجدول — يُنفَّذ مرة واحدة فقط لكل تشغيل
    // =========================================================================

    private static volatile boolean schemaReady = false;

    /**
     * كل خطوة في try-catch مستقل تماماً.
     * الخطوة الوحيدة التي تُوقف البقية هي فشل CREATE TABLE نفسه.
     */
    private static synchronized void ensureSchema() {
        if (schemaReady) return;

        // ── الخطوة 1: عمود is_canceled ──────────────────────────────────────
        try (Connection c = DatabaseConnection.getConnection();
             Statement  s = c.createStatement()) {
            boolean found = false;
            try (ResultSet rs = s.executeQuery("PRAGMA table_info(books)")) {
                while (rs.next()) {
                    if ("is_canceled".equalsIgnoreCase(rs.getString("name"))) {
                        found = true;
                        break;
                    }
                }
            }
            if (!found) {
                s.execute("ALTER TABLE books ADD COLUMN is_canceled INTEGER NOT NULL DEFAULT 0");
                System.out.println("[BookDAO] is_canceled column added.");
            }
        } catch (SQLException ex) {
            System.err.println("[BookDAO] is_canceled step warning: " + ex.getMessage());
        }

        
        // ── الخطوة 1.5: عمود is_reserved ──────────────────────────────────────
        try (Connection c = DatabaseConnection.getConnection();
             Statement  s = c.createStatement()) {
            boolean found = false;
            try (ResultSet rs = s.executeQuery("PRAGMA table_info(books)")) {
                while (rs.next()) {
                    if ("is_reserved".equalsIgnoreCase(rs.getString("name"))) {
                        found = true;
                        break;
                    }
                }
            }
            if (!found) {
                s.execute("ALTER TABLE books ADD COLUMN is_reserved INTEGER NOT NULL DEFAULT 0");
                System.out.println("[BookDAO] is_reserved column added.");
            }
        } catch (SQLException ex) {
            System.err.println("[BookDAO] is_reserved step warning: " + ex.getMessage());
        }



        // ── الخطوة 2: إنشاء book_grades ─────────────────────────────────────
        // بدون REFERENCES/CASCADE لضمان التوافق مع أي إعداد SQLite
        try (Connection c = DatabaseConnection.getConnection();
             Statement  s = c.createStatement()) {
            s.execute(
                "CREATE TABLE IF NOT EXISTS book_grades (" +
                "  book_id INTEGER NOT NULL, " +
                "  grade   INTEGER NOT NULL, " +
                "  PRIMARY KEY (book_id, grade)" +
                ")"
            );
            System.out.println("[BookDAO] book_grades table ready.");
        } catch (SQLException ex) {
            System.err.println("[BookDAO] FATAL - cannot create book_grades: " + ex.getMessage());
            ex.printStackTrace();
            return; // لا فائدة من المتابعة إذا فشل الإنشاء
        }

        // ── الخطوة 3: ترحيل الصفوف الفردية 1-14 ────────────────────────────
        try (Connection c = DatabaseConnection.getConnection();
             Statement  s = c.createStatement()) {
            s.execute(
                "INSERT OR IGNORE INTO book_grades (book_id, grade) " +
                "SELECT id, grade FROM books WHERE grade BETWEEN 1 AND 14"
            );
            System.out.println("[BookDAO] Migrated individual grades 1-14.");
        } catch (SQLException ex) {
            System.err.println("[BookDAO] migrate 1-14 warning: " + ex.getMessage());
        }

        // ── الخطوة 4: ترحيل الكود 101 → صفوف 1-6 ───────────────────────────
        try (Connection c = DatabaseConnection.getConnection();
             Statement  s = c.createStatement()) {
            s.execute(
                "INSERT OR IGNORE INTO book_grades (book_id, grade) " +
                "SELECT b.id, g.grade FROM books b " +
                "CROSS JOIN (SELECT 1 AS grade UNION SELECT 2 UNION SELECT 3 " +
                "            UNION SELECT 4 UNION SELECT 5 UNION SELECT 6) g " +
                "WHERE b.grade = 101"
            );
        } catch (SQLException ex) {
            System.err.println("[BookDAO] migrate 101 warning: " + ex.getMessage());
        }

        // ── الخطوة 5: ترحيل الكود 102 → صفوف 7-9 ───────────────────────────
        try (Connection c = DatabaseConnection.getConnection();
             Statement  s = c.createStatement()) {
            s.execute(
                "INSERT OR IGNORE INTO book_grades (book_id, grade) " +
                "SELECT b.id, g.grade FROM books b " +
                "CROSS JOIN (SELECT 7 AS grade UNION SELECT 8 UNION SELECT 9) g " +
                "WHERE b.grade = 102"
            );
        } catch (SQLException ex) {
            System.err.println("[BookDAO] migrate 102 warning: " + ex.getMessage());
        }

        // ── الخطوة 6: ترحيل الكود 103 → صفوف 1-9 ───────────────────────────
        try (Connection c = DatabaseConnection.getConnection();
             Statement  s = c.createStatement()) {
            s.execute(
                "INSERT OR IGNORE INTO book_grades (book_id, grade) " +
                "SELECT b.id, g.grade FROM books b " +
                "CROSS JOIN (SELECT 1 AS grade UNION SELECT 2 UNION SELECT 3 " +
                "            UNION SELECT 4 UNION SELECT 5 UNION SELECT 6 " +
                "            UNION SELECT 7 UNION SELECT 8 UNION SELECT 9) g " +
                "WHERE b.grade = 103"
            );
        } catch (SQLException ex) {
            System.err.println("[BookDAO] migrate 103 warning: " + ex.getMessage());
        }

        // ── الخطوة 7: ترحيل الكود 104 → صفوف 10-14 ─────────────────────────
        try (Connection c = DatabaseConnection.getConnection();
             Statement  s = c.createStatement()) {
            s.execute(
                "INSERT OR IGNORE INTO book_grades (book_id, grade) " +
                "SELECT b.id, g.grade FROM books b " +
                "CROSS JOIN (SELECT 10 AS grade UNION SELECT 11 UNION SELECT 12 " +
                "            UNION SELECT 13 UNION SELECT 14) g " +
                "WHERE b.grade = 104"
            );
        } catch (SQLException ex) {
            System.err.println("[BookDAO] migrate 104 warning: " + ex.getMessage());
        }

        // ── الخطوة 7.5: جدول تتبع الترحيلات ─────────────────────────────────
        // بدونه كانت خطوة الدمج أدناه تُنفَّذ عند كل تشغيل للبرنامج.
        try (Connection c = DatabaseConnection.getConnection();
             Statement  s = c.createStatement()) {
            s.execute("CREATE TABLE IF NOT EXISTS schema_migrations (" +
                      " version INTEGER PRIMARY KEY, name TEXT NOT NULL, applied_at TEXT NOT NULL)");
            s.execute("CREATE TABLE IF NOT EXISTS stock_adjustments (" +
                      " id INTEGER PRIMARY KEY AUTOINCREMENT, book_id INTEGER NOT NULL," +
                      " delta INTEGER NOT NULL, old_qty INTEGER, new_qty INTEGER," +
                      " reason TEXT NOT NULL, ref_doc TEXT," +
                      " created_at TEXT NOT NULL, created_by TEXT)");
        } catch (SQLException ex) {
            System.err.println("[BookDAO] audit tables warning: " + ex.getMessage());
        }

        // ── الخطوة 8: دمج الكتب المكررة (نفس الاسم + نفس الصفوف) ─────────────
        //
        //  ★ هذه الخطوة كانت من أخطر ما في الملف ★
        //  الأخطاء التي عُولجت:
        //   (أ) كانت تُنفَّذ عند كل تشغيل للبرنامج لا مرة واحدة — الآن محروسة
        //       بجدول schema_migrations (النسخة 4).
        //   (ب) كانت تحذف سجل الكتاب المكرر بينما المفتاح الأجنبي كان معرَّفاً
        //       ON DELETE CASCADE، فتسقط معه كل حركاته بما فيها أذونات
        //       الاستلام — الآن تُنقل الحركات إلى الكتاب المُبقى قبل الحذف.
        //   (ج) كانت تجمع الكميات دون أي أثر — الآن كل دمج يُسجَّل في stock_adjustments.
        if (migrationApplied(4)) {
            System.out.println("[BookDAO] merge step already applied (migration 4) — skipped.");
        } else
        try (Connection c = DatabaseConnection.getConnection()) {
            // جلب جميع الكتب غير الملغاة وغير الاحتياط
            java.util.Map<String, int[]> merged = new java.util.LinkedHashMap<>(); // key=name||gradesKey → [keepId, mergeId, qty, newerCode]
            java.util.Map<Integer, String> idToCode = new java.util.HashMap<>();

            try (Statement s = c.createStatement();
                 ResultSet rs = s.executeQuery(
                     "SELECT b.id, b.book_code, b.book_name, b.quantity, " +
                     "  (SELECT GROUP_CONCAT(bg.grade ORDER BY bg.grade) FROM book_grades bg WHERE bg.book_id = b.id) AS grades_key " +
                     "FROM books b WHERE b.is_canceled = 0 AND b.is_reserved = 0 ORDER BY b.id")) {

                java.util.Map<String, Integer> keepIdMap   = new java.util.LinkedHashMap<>();
                java.util.Map<String, Integer> keepQtyMap  = new java.util.LinkedHashMap<>();
                java.util.Map<String, String>  keepCodeMap = new java.util.LinkedHashMap<>();
                // المفتاح = معرّف الكتاب المحذوف، القيمة = معرّف الكتاب المُبقى
                java.util.Map<Integer, Integer> toDelete = new java.util.LinkedHashMap<>();

                while (rs.next()) {
                    int    id       = rs.getInt("id");
                    String code     = rs.getString("book_code");
                    String name     = rs.getString("book_name");
                    int    qty      = rs.getInt("quantity");
                    String gradesKey = rs.getString("grades_key");
                    if (gradesKey == null) gradesKey = "";

                    String key = name.trim() + "||" + gradesKey;

                    if (!keepIdMap.containsKey(key)) {
                        keepIdMap.put(key, id);
                        keepQtyMap.put(key, qty);
                        keepCodeMap.put(key, code);
                    } else {
                        // دمج: أجمع الكميات
                        keepQtyMap.put(key, keepQtyMap.get(key) + qty);
                        // احتفظ بالكود الأحدث (الأكبر رقمياً)
                        String existingCode = keepCodeMap.get(key);
                        try {
                            if (Long.parseLong(code) > Long.parseLong(existingCode))
                                keepCodeMap.put(key, code);
                        } catch (NumberFormatException e2) {
                            if (code.compareTo(existingCode) > 0) keepCodeMap.put(key, code);
                        }
                        toDelete.put(id, keepIdMap.get(key));
                    }
                }

                c.setAutoCommit(false);
                try {
                    // تحديث السجلات المحتفظ بها
                    for (java.util.Map.Entry<String, Integer> e : keepIdMap.entrySet()) {
                        String key = e.getKey();
                        int    keepId  = e.getValue();
                        int    newQty  = keepQtyMap.get(key);
                        String newCode = keepCodeMap.get(key);
                        try (PreparedStatement ps = c.prepareStatement(
                                "UPDATE books SET book_code = ?, quantity = ?, edition_year = '' WHERE id = ?")) {
                            ps.setString(1, newCode);
                            ps.setInt(2, newQty);
                            ps.setInt(3, keepId);
                            ps.executeUpdate();
                        }
                    }
                    // حذف المكررات — بعد نقل كل ما يعتمد عليها
                    for (java.util.Map.Entry<Integer, Integer> del : toDelete.entrySet()) {
                        int delId  = del.getKey();
                        int keepId = del.getValue();

                        // (1) نقل الحركات أولاً — هذا ما يمنع ضياع التاريخ
                        int moved = 0;
                        try (PreparedStatement ps = c.prepareStatement(
                                "UPDATE transactions SET book_id = ? WHERE book_id = ?")) {
                            ps.setInt(1, keepId); ps.setInt(2, delId);
                            moved = ps.executeUpdate();
                        }
                        if (moved > 0)
                            System.out.println("[BookDAO] نُقلت " + moved
                                + " حركة من الكتاب " + delId + " إلى " + keepId);

                        // (2) توثيق الدمج قبل إتلاف السجل
                        try (PreparedStatement ps = c.prepareStatement(
                                "INSERT INTO stock_adjustments " +
                                "(book_id, delta, reason, ref_doc, created_at, created_by) " +
                                "VALUES (?, 0, ?, ?, date('now'), 'BookDAO.ensureSchema')")) {
                            ps.setInt(1, keepId);
                            ps.setString(2, "دمج كتاب مكرر: نُقل الكتاب " + delId
                                + " (وعددها " + moved + " حركة) إلى الكتاب " + keepId);
                            ps.setString(3, "merge/book-" + delId);
                            ps.executeUpdate();
                        } catch (SQLException ignore) { }

                        // (3) الآن فقط يُحذف السجل المكرر
                        try (PreparedStatement ps = c.prepareStatement("DELETE FROM book_grades WHERE book_id = ?")) {
                            ps.setInt(1, delId); ps.executeUpdate();
                        }
                        try (PreparedStatement ps = c.prepareStatement("DELETE FROM books WHERE id = ?")) {
                            ps.setInt(1, delId); ps.executeUpdate();
                        }
                    }
                    // تصفير edition_year لكل الكتب
                    try (Statement s2 = c.createStatement()) {
                        s2.execute("UPDATE books SET edition_year = '' WHERE edition_year IS NOT NULL");
                    }
                    try (PreparedStatement ps = c.prepareStatement(
                            "INSERT OR REPLACE INTO schema_migrations (version, name, applied_at) " +
                            "VALUES (4, 'merge duplicate books (transaction-preserving)', date('now'))")) {
                        ps.executeUpdate();
                    }
                    c.commit();
                    if (!toDelete.isEmpty())
                        System.out.println("[BookDAO] Merged " + toDelete.size() + " duplicate book(s).");
                } catch (SQLException ex) {
                    c.rollback();
                    System.err.println("[BookDAO] merge step error: " + ex.getMessage());
                } finally {
                    c.setAutoCommit(true);
                }
            }
        } catch (SQLException ex) {
            System.err.println("[BookDAO] merge step warning: " + ex.getMessage());
        }

        schemaReady = true;
        System.out.println("[BookDAO] ensureSchema complete.");
    }

    /** كل instance يضمن جاهزية الـ schema قبل أي استعلام */
    public BookDAO() {
        ensureSchema();
    }

    // =========================================================================
    //  دوال الترقية اليدوية (للتوافق مع MainView القديم — تستدعي ensureSchema)
    // =========================================================================

    public void upgradeDatabaseAddCanceledColumn() { ensureSchema(); }
    public void upgradeDatabaseAddGradesTable()    { ensureSchema(); }

    // =========================================================================
    //  جزء SQL المشترك
    // =========================================================================

    private static final String BASE_SELECT =
        "SELECT b.*, " +
        "  (SELECT GROUP_CONCAT(bg.grade) FROM book_grades bg WHERE bg.book_id = b.id) AS grades_str " +
        "FROM books b ";

    // =========================================================================
    //  1. الإضافة
    // =========================================================================

    public boolean addBook(Book book) {
        final String sqlBook =
            "INSERT INTO books (book_code, book_name, quantity, grade, edition_year) " +
            "VALUES (?, ?, ?, 0, '')";

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement ps =
                         conn.prepareStatement(sqlBook, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, book.getBookCode());
                    ps.setString(2, book.getBookName());
                    ps.setInt   (3, book.getQuantity());
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (keys.next()) book.setId(keys.getInt(1));
                    }
                }
                insertGrades(conn, book.getId(), book.getGrades());
                // رصيد افتتاحي عند إنشاء الكتاب = دخول كمية للمخزن بلا إذن استلام.
                // مشروع، لكنه يجب أن يترك أثراً حتى لا يختلط بالاستلام الحقيقي.
                if (book.getQuantity() > 0) {
                    logAdjustment(conn, book.getId(), book.getQuantity(), 0, book.getQuantity(),
                        "رصيد افتتاحي عند إنشاء الكتاب (ليس إذن استلام)", "BookView.addBook");
                }
                conn.commit();
                System.out.println("[BookDAO] Added book ID=" + book.getId());
                return true;
            } catch (SQLException e) {
                conn.rollback();
                System.err.println("[BookDAO] addBook failed: " + e.getMessage());
                e.printStackTrace();
                return false;
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    // =========================================================================
    //  2. القراءة
    // =========================================================================

    public List<Book> getAllBooks() {
        return queryBooks(BASE_SELECT +
            "WHERE b.is_canceled = 0 AND b.is_reserved = 0 ORDER BY b.book_name");
    }

    
    public List<Book> getReservedBooks() {
        return queryBooks(BASE_SELECT +
            "WHERE b.is_reserved = 1 ORDER BY b.book_name");
    }

    public boolean reserveBook(int id) {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                 "UPDATE books SET is_reserved = 1, is_canceled = 0 WHERE id = ?")) {
            ps.setInt(1, id);
            boolean ok = ps.executeUpdate() > 0;
            if (ok) System.out.println("[BookDAO] Reserved book ID=" + id);
            return ok;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }


    public List<Book> getCanceledBooks() {
        return queryBooks(BASE_SELECT +
            "WHERE b.is_canceled = 1 ORDER BY b.book_name");
    }

    public Book getBookById(int id) {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(BASE_SELECT + "WHERE b.id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapResultSetToBook(rs);
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return null;
    }

    public List<Book> getBooksByCode(String bookCode) {
        final String sql = BASE_SELECT +
            "WHERE b.book_code = ? AND b.is_canceled = 0 AND b.is_reserved = 0 ORDER BY b.book_name";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, bookCode);
            try (ResultSet rs = ps.executeQuery()) { return mapResultSetToList(rs); }
        } catch (SQLException e) { e.printStackTrace(); }
        return new ArrayList<>();
    }

    public List<Book> getBooksByGrade(int grade) {
        final String sql = BASE_SELECT +
            "WHERE b.is_canceled = 0 AND b.is_reserved = 0 " +
            "  AND EXISTS (SELECT 1 FROM book_grades bg WHERE bg.book_id = b.id AND bg.grade = ?) " +
            "ORDER BY b.book_name";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, grade);
            try (ResultSet rs = ps.executeQuery()) { return mapResultSetToList(rs); }
        } catch (SQLException e) { e.printStackTrace(); }
        return new ArrayList<>();
    }

    /**
     * ★ الدالة الجوهرية الجديدة ★
     * كتب أيٍّ من الصفوف المُحدَّدة — بدون تكرار (EXISTS لا JOIN).
     */
    public List<Book> getBooksByGrades(List<Integer> grades) {
        if (grades == null || grades.isEmpty()) return new ArrayList<>();
        String placeholders = grades.stream().map(g -> "?").collect(Collectors.joining(", "));
        final String sql = BASE_SELECT +
            "WHERE b.is_canceled = 0 AND b.is_reserved = 0 " +
            "  AND EXISTS (" +
            "      SELECT 1 FROM book_grades bg " +
            "      WHERE bg.book_id = b.id AND bg.grade IN (" + placeholders + ")" +
            "  ) " +
            "ORDER BY b.book_name";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < grades.size(); i++) ps.setInt(i + 1, grades.get(i));
            try (ResultSet rs = ps.executeQuery()) { return mapResultSetToList(rs); }
        } catch (SQLException e) { e.printStackTrace(); }
        return new ArrayList<>();
    }

    public List<Book> getBooksByStage(String stage) {
        String rangeCondition = (stage.equals("أساسي") || stage.equalsIgnoreCase("BASIC"))
            ? "bg.grade BETWEEN 1 AND 9"
            : "bg.grade BETWEEN 10 AND 14";
        final String sql = BASE_SELECT +
            "WHERE b.is_canceled = 0 AND b.is_reserved = 0 " +
            "  AND EXISTS (SELECT 1 FROM book_grades bg WHERE bg.book_id = b.id AND " + rangeCondition + ") " +
            "ORDER BY b.book_name";
        return queryBooks(sql);
    }

    public List<Book> searchByName(String keyword) {
        final String sql = BASE_SELECT +
            "WHERE b.book_name LIKE ? AND b.is_canceled = 0 AND b.is_reserved = 0 ORDER BY b.book_name";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, "%" + keyword.trim() + "%");
            try (ResultSet rs = ps.executeQuery()) { return mapResultSetToList(rs); }
        } catch (SQLException e) { e.printStackTrace(); }
        return new ArrayList<>();
    }

    public List<Book> getBooksWithLowStock(int threshold) {
        final String sql = BASE_SELECT +
            "WHERE b.quantity <= ? AND b.is_canceled = 0 AND b.is_reserved = 0 ORDER BY b.quantity, b.book_name";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, threshold);
            try (ResultSet rs = ps.executeQuery()) { return mapResultSetToList(rs); }
        } catch (SQLException e) { e.printStackTrace(); }
        return new ArrayList<>();
    }

    /** @deprecated تمت إزالة ميزة الطبعة. تُعيد دائماً قائمة فارغة. */
    @Deprecated
    public List<String> getDistinctEditionYears() {
        return new ArrayList<>();
    }

    public List<String> getDistinctBookCodes() {
        List<String> codes = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             Statement  stmt = conn.createStatement();
             ResultSet  rs   = stmt.executeQuery(
                 "SELECT DISTINCT book_code FROM books WHERE is_canceled = 0 AND is_reserved = 0 ORDER BY book_code")) {
            while (rs.next()) codes.add(rs.getString("book_code"));
        } catch (SQLException e) { e.printStackTrace(); }
        return codes;
    }

    // =========================================================================
    //  3. التحديث
    // =========================================================================

    public boolean updateBook(Book book) {
        final String sqlBook =
            "UPDATE books SET book_code = ?, book_name = ?, quantity = ?, edition_year = '' WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                // قراءة الرصيد القديم قبل الكتابة لتسجيل الفرق
                int oldQty = -1;
                try (PreparedStatement ps = conn.prepareStatement(
                        "SELECT quantity FROM books WHERE id = ?")) {
                    ps.setInt(1, book.getId());
                    try (ResultSet rs = ps.executeQuery()) { if (rs.next()) oldQty = rs.getInt(1); }
                }
                try (PreparedStatement ps = conn.prepareStatement(sqlBook)) {
                    ps.setString(1, book.getBookCode());
                    ps.setString(2, book.getBookName());
                    ps.setInt   (3, book.getQuantity());
                    ps.setInt   (4, book.getId());
                    ps.executeUpdate();
                }
                // أي تغيير في الرصيد من شاشة تعديل الكتاب يُسجَّل — لا تعديل صامت
                if (oldQty >= 0 && oldQty != book.getQuantity()) {
                    logAdjustment(conn, book.getId(), book.getQuantity() - oldQty,
                                  oldQty, book.getQuantity(),
                                  "تعديل يدوي للرصيد من شاشة الكتب", "BookView.updateBook");
                }
                try (PreparedStatement psDel = conn.prepareStatement(
                        "DELETE FROM book_grades WHERE book_id = ?")) {
                    psDel.setInt(1, book.getId());
                    psDel.executeUpdate();
                }
                insertGrades(conn, book.getId(), book.getGrades());
                conn.commit();
                System.out.println("[BookDAO] Updated book ID=" + book.getId());
                return true;
            } catch (SQLException e) {
                conn.rollback();
                e.printStackTrace();
                return false;
            }
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    /**
     * @deprecated لا تستخدمها لتسجيل استلام أو صرف — فهي تُعدّل المخزون دون
     *             إنشاء حركة مقابلة، وهذا هو ما جعل الرصيد يفترق عن السجل.
     *             استخدم TransactionDAO.recordReceiptOrder / recordDistributionOrder.
     *             بقيت للتوافق فقط، وكل استدعاء لها يُسجَّل في stock_adjustments.
     */
    @Deprecated
    public boolean updateQuantity(int id, int newQuantity) {
        return updateQuantity(id, newQuantity, "تعديل مباشر للرصيد (واجهة قديمة)", null);
    }

    /**
     * تعديل مباشر للرصيد مع تسجيل إلزامي للسبب.
     * كل تغيير في books.quantity لا يقابله إذن يجب أن يمرّ من هنا.
     */
    public boolean updateQuantity(int id, int newQuantity, String reason, String refDoc) {
        if (newQuantity < 0) {
            System.err.println("[BookDAO] رُفض تعديل الرصيد: القيمة سالبة (" + newQuantity + ")");
            return false;
        }
        Connection conn = null;
        try {
            conn = DatabaseConnection.getConnection();
            conn.setAutoCommit(false);

            int oldQty;
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT quantity FROM books WHERE id = ?")) {
                ps.setInt(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) { conn.rollback(); return false; }
                    oldQty = rs.getInt(1);
                }
            }
            if (oldQty == newQuantity) { conn.rollback(); return true; }

            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE books SET quantity = ? WHERE id = ?")) {
                ps.setInt(1, newQuantity); ps.setInt(2, id);
                if (ps.executeUpdate() == 0) { conn.rollback(); return false; }
            }
            logAdjustment(conn, id, newQuantity - oldQty, oldQty, newQuantity, reason, refDoc);
            conn.commit();
            return true;
        } catch (SQLException e) {
            if (conn != null) try { conn.rollback(); } catch (SQLException ignored) {}
            e.printStackTrace();
            return false;
        } finally {
            if (conn != null) {
                try { conn.setAutoCommit(true); } catch (SQLException ignored) {}
                try { conn.close(); }            catch (SQLException ignored) {}
            }
        }
    }

    public int adjustQuantity(int id, int delta) {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                 "UPDATE books SET quantity = quantity + ? WHERE id = ? AND (quantity + ?) >= 0")) {
            ps.setInt(1, delta); ps.setInt(2, id); ps.setInt(3, delta);
            return ps.executeUpdate();
        } catch (SQLException e) { e.printStackTrace(); return 0; }
    }

    // =========================================================================
    //  4. الإلغاء والاستعادة
    // =========================================================================

    public boolean cancelBook(int id) {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                 "UPDATE books SET is_canceled = 1 WHERE id = ?")) {
            ps.setInt(1, id);
            boolean ok = ps.executeUpdate() > 0;
            if (ok) System.out.println("[BookDAO] Canceled book ID=" + id);
            return ok;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    public boolean restoreBook(int id) {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                 "UPDATE books SET is_canceled = 0, is_reserved = 0 WHERE id = ?")) {
            ps.setInt(1, id);
            boolean ok = ps.executeUpdate() > 0;
            if (ok) System.out.println("[BookDAO] Restored book ID=" + id);
            return ok;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    // =========================================================================
    //  5. الحذف النهائي
    // =========================================================================

    /**
     * حذف نهائي — مرفوض إذا كان للكتاب أي حركة مسجَّلة.
     * حذف كتاب له تاريخ يمحو أذونات استلام وصرف حقيقية، وهو ما حدث فعلاً.
     */
    public boolean deleteBook(int id) {
        if (hasTransactions(id)) {
            System.err.println("[BookDAO] رُفض حذف الكتاب " + id
                + ": له حركات مسجَّلة. استخدم الإلغاء أو الاحتياط بدل الحذف.");
            return false;
        }
        // نحذف book_grades يدوياً أولاً (CASCADE غير مُفعَّل في SQLite بدون PRAGMA)
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = conn.prepareStatement(
                        "DELETE FROM book_grades WHERE book_id = ?")) {
                    ps.setInt(1, id); ps.executeUpdate();
                }
                try (PreparedStatement ps = conn.prepareStatement(
                        "DELETE FROM books WHERE id = ?")) {
                    ps.setInt(1, id); ps.executeUpdate();
                }
                conn.commit();
                System.out.println("[BookDAO] Deleted book ID=" + id);
                return true;
            } catch (SQLException e) {
                conn.rollback(); e.printStackTrace(); return false;
            }
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    // =========================================================================
    //  6. الإحصائيات
    // =========================================================================

    public int countBooks() {
        return queryInt("SELECT COUNT(*) FROM books WHERE is_canceled = 0 AND is_reserved = 0");
    }

    public int sumQuantities() {
        return queryInt("SELECT COALESCE(SUM(quantity), 0) FROM books WHERE is_canceled = 0 AND is_reserved = 0");
    }

    public int countBooksByGrade(int grade) {
        final String sql =
            "SELECT COUNT(DISTINCT b.id) FROM books b " +
            "JOIN book_grades bg ON b.id = bg.book_id " +
            "WHERE bg.grade = ? AND b.is_canceled = 0 AND b.is_reserved = 0";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, grade);
            try (ResultSet rs = ps.executeQuery()) { if (rs.next()) return rs.getInt(1); }
        } catch (SQLException e) { e.printStackTrace(); }
        return 0;
    }

    public int sumQuantitiesByGrade(int grade) {
        final String sql =
            "SELECT COALESCE(SUM(b.quantity), 0) FROM books b " +
            "JOIN book_grades bg ON b.id = bg.book_id " +
            "WHERE bg.grade = ? AND b.is_canceled = 0 AND b.is_reserved = 0";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, grade);
            try (ResultSet rs = ps.executeQuery()) { if (rs.next()) return rs.getInt(1); }
        } catch (SQLException e) { e.printStackTrace(); }
        return 0;
    }

    // =========================================================================
    //  7. التحقق
    // =========================================================================

    public boolean exists(String bookCode) {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                 "SELECT 1 FROM books WHERE book_code = ? AND is_canceled = 0 AND is_reserved = 0")) {
            ps.setString(1, bookCode);
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    /** @deprecated استخدم exists(String bookCode) بدلاً */
    @Deprecated
    public boolean exists(String bookCode, String editionYear) {
        return exists(bookCode);
    }

    public boolean existsExcluding(String bookCode, int excludeId) {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                 "SELECT 1 FROM books WHERE book_code = ? " +
                 "AND id != ? AND is_canceled = 0 AND is_reserved = 0")) {
            ps.setString(1, bookCode); ps.setInt(2, excludeId);
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    /** @deprecated استخدم existsExcluding(String, int) بدلاً */
    @Deprecated
    public boolean existsExcluding(String bookCode, String editionYear, int excludeId) {
        return existsExcluding(bookCode, excludeId);
    }

    public boolean hasTransactions(int bookId) {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                 "SELECT 1 FROM transactions WHERE book_id = ? LIMIT 1")) {
            ps.setInt(1, bookId);
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    // =========================================================================
    //  دوال مساعدة خاصة
    // =========================================================================

    private void insertGrades(Connection conn, int bookId, List<Integer> grades) throws SQLException {
        if (grades == null || grades.isEmpty()) return;
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT OR IGNORE INTO book_grades (book_id, grade) VALUES (?, ?)")) {
            for (int grade : grades) {
                ps.setInt(1, bookId);
                ps.setInt(2, grade);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private Book mapResultSetToBook(ResultSet rs) throws SQLException {
        List<Integer> grades = new ArrayList<>();
        String gradesStr = rs.getString("grades_str");
        if (gradesStr != null && !gradesStr.isBlank()) {
            for (String part : gradesStr.split(",")) {
                try { grades.add(Integer.parseInt(part.trim())); }
                catch (NumberFormatException ignored) {}
            }
        }
        return new Book(
            rs.getInt   ("id"),
            rs.getString("book_code"),
            rs.getString("book_name"),
            rs.getInt   ("quantity"),
            grades
        );
    }

    private List<Book> mapResultSetToList(ResultSet rs) throws SQLException {
        List<Book> list = new ArrayList<>();
        while (rs.next()) list.add(mapResultSetToBook(rs));
        return list;
    }

    private List<Book> queryBooks(String sql) {
        try (Connection conn = DatabaseConnection.getConnection();
             Statement  stmt = conn.createStatement();
             ResultSet  rs   = stmt.executeQuery(sql)) {
            return mapResultSetToList(rs);
        } catch (SQLException e) { e.printStackTrace(); }
        return new ArrayList<>();
    }

    private int queryInt(String sql) {
        try (Connection conn = DatabaseConnection.getConnection();
             Statement  stmt = conn.createStatement();
             ResultSet  rs   = stmt.executeQuery(sql)) {
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) { e.printStackTrace(); }
        return 0;
    }
    
    /**
     * حذف كل الكتب الملغاة — باستثناء أي كتاب له حركات.
     * النسخة السابقة كانت تحذف بلا شرط، فتُسقط تاريخ الحركات معها.
     * @return true إذا تمت العملية (حتى لو أُبقي بعض الكتب لأن لها حركات).
     */
    public boolean deleteAllCanceledBooks() {
        return deleteFlaggedBooks("is_canceled", "الملغاة") >= 0;
    }

    /** عدد الكتب الملغاة التي لا يمكن حذفها لأن لها حركات مسجَّلة. */
    public int countCanceledBlockedByHistory() {
        return countBlockedByHistory("is_canceled");
    }

    /**
     * حذف كل كتب الاحتياط — باستثناء أي كتاب له حركات.
     * @return true إذا تمت العملية (حتى لو أُبقي بعض الكتب لأن لها حركات).
     */
    public boolean deleteAllReservedBooks() {
        return deleteFlaggedBooks("is_reserved", "الاحتياط") >= 0;
    }

    /** عدد كتب الاحتياط التي لا يمكن حذفها لأن لها حركات مسجَّلة. */
    public int countReservedBlockedByHistory() {
        return countBlockedByHistory("is_reserved");
    }

    private int countBlockedByHistory(String flagColumn) {
        return queryInt("SELECT COUNT(*) FROM books b WHERE b." + flagColumn + " = 1 " +
                        "AND EXISTS (SELECT 1 FROM transactions t WHERE t.book_id = b.id)");
    }

    /** ينفّذ الحذف الجماعي مع حارس الحركات، ويُبقي ما له تاريخ. */
    private int deleteFlaggedBooks(String flagColumn, String label) {
        final String selectSql =
            "SELECT id FROM books b WHERE b." + flagColumn + " = 1 " +
            "  AND NOT EXISTS (SELECT 1 FROM transactions t WHERE t.book_id = b.id)";
        final String keptSql =
            "SELECT COUNT(*) FROM books b WHERE b." + flagColumn + " = 1 " +
            "  AND EXISTS (SELECT 1 FROM transactions t WHERE t.book_id = b.id)";

        Connection conn = null;
        try {
            conn = DatabaseConnection.getConnection();
            conn.setAutoCommit(false);

            java.util.List<Integer> ids = new ArrayList<>();
            try (Statement st = conn.createStatement();
                 ResultSet rs = st.executeQuery(selectSql)) {
                while (rs.next()) ids.add(rs.getInt(1));
            }
            int kept = 0;
            try (Statement st = conn.createStatement();
                 ResultSet rs = st.executeQuery(keptSql)) {
                if (rs.next()) kept = rs.getInt(1);
            }

            try (PreparedStatement psG = conn.prepareStatement("DELETE FROM book_grades WHERE book_id = ?");
                 PreparedStatement psB = conn.prepareStatement("DELETE FROM books WHERE id = ?")) {
                for (int id : ids) {
                    psG.setInt(1, id); psG.addBatch();
                    psB.setInt(1, id); psB.addBatch();
                }
                psG.executeBatch();
                psB.executeBatch();
            }
            conn.commit();
            System.out.println("[BookDAO] حُذف " + ids.size() + " من كتب " + label
                + (kept > 0 ? "، وأُبقي " + kept + " كتاباً لأن له حركات مسجَّلة." : "."));
            return ids.size();
        } catch (SQLException e) {
            if (conn != null) try { conn.rollback(); } catch (SQLException ignored) {}
            e.printStackTrace();
            return -1;
        } finally {
            if (conn != null) {
                try { conn.setAutoCommit(true); } catch (SQLException ignored) {}
                try { conn.close(); }            catch (SQLException ignored) {}
            }
        }
    }

    // =========================================================================
    //  أدوات التدقيق والترحيل
    // =========================================================================

    /** هل طُبِّق ترحيل بهذا الرقم من قبل؟ */
    private static boolean migrationApplied(int version) {
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(
                 "SELECT 1 FROM schema_migrations WHERE version = ?")) {
            ps.setInt(1, version);
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        } catch (SQLException e) { return false; }
    }

    /** يسجّل أي تغيير في books.quantity داخل المعاملة الجارية. */
    private void logAdjustment(Connection conn, int bookId, int delta,
                               int oldQty, int newQty, String reason, String refDoc)
            throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO stock_adjustments " +
                "(book_id, delta, old_qty, new_qty, reason, ref_doc, created_at, created_by) " +
                "VALUES (?, ?, ?, ?, ?, ?, date('now'), 'BookDAO')")) {
            ps.setInt(1, bookId);
            ps.setInt(2, delta);
            ps.setInt(3, oldQty);
            ps.setInt(4, newQty);
            ps.setString(5, reason);
            ps.setString(6, refDoc);
            ps.executeUpdate();
        }
    }
}