//package com.inventory.test;
//
//import com.inventory.dao.TransactionDAO;
//import com.inventory.model.Transaction;
//
//import java.time.LocalDate;
//import java.util.List;
//
//public class TestTransactionDAO {
//
//    public static void main(String[] args) {
//
//        TransactionDAO dao = new TransactionDAO();
//
//        // تسجيل عملية توزيع تجريبية
//        Transaction t1 = new Transaction(
//                "B001",      // كود الكتاب
//                1,           // مدرسة Tripoli (ID = 1)
//                3,           // كمية
//                "distribution",
//                LocalDate.now()
//        );
//
//        dao.addTransaction(t1);
//
//        // قراءة كل العمليات
//        System.out.println("\n📜 All transactions:");
//        List<Transaction> list = dao.getAllTransactions();
//        for (Transaction t : list) {
//            System.out.println(t);
//        }
//    }
//}
