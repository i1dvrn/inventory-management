//package com.inventory.test;
//
//import com.inventory.dao.BookDAO;
//import com.inventory.model.Book;
//
//import java.util.List;
//
//public class TestBookDAO {
//
//    public static void main(String[] args) {
//
//        BookDAO dao = new BookDAO();
//
//        // إضافة كتاب
//        Book book1 = new Book("B001", "Java Programming", 10);
//        dao.addBook(book1);
//
//        Book book2 = new Book("B002", "Database Systems", 5);
//        dao.addBook(book2);
//
//        // قراءة كل الكتب
//        System.out.println("\n📚 All books:");
//        List<Book> books = dao.getAllBooks();
//        for (Book b : books) {
//            System.out.println(b);
//        }
//
//        // تحديث كمية
//        dao.updateQuantity("B001", 20);
//
//        // قراءة كتاب معين
//        System.out.println("\n🔍 Find book B001:");
//        Book found = dao.getBookByCode("B001");
//        System.out.println(found);
//    }
//}
