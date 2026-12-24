package com.inventory.test;

import com.inventory.dao.SchoolDAO;
import com.inventory.model.School;

import java.util.List;

public class TestSchoolDAO {

    public static void main(String[] args) {

        SchoolDAO dao = new SchoolDAO();

        // إضافة مدارس
        dao.addSchool(new School("Tripoli School"));
        dao.addSchool(new School("Benghazi School"));

        // قراءة كل المدارس
        System.out.println("\n🏫 All schools:");
        List<School> schools = dao.getAllSchools();
        for (School s : schools) {
            System.out.println(s);
        }
    }
}
