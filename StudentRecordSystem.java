import java.io.*;
import java.net.*;
import java.util.*;
 
// ============================================================
//  STUDENT RECORD SYSTEM — Java Final Project
//  MODULE 1: OOP (Interfaces, Abstraction, Inheritance, Polymorphism)
//  MODULE 2: Java I/O (File reading/writing with BufferedReader/Writer)
//  MODULE 3: TCP, UDP, HTTP Networking
//
//  This file contains shared models and file logic (Modules 1 & 2).
//  Networking (Module 3) is handled by RecordServer.java and RecordClient.java.
//
//  HOW TO RUN:
//    Compile  → javac StudentRecordSystem.java RecordServer.java RecordClient.java
//    TCP      → java RecordServer tcp    |  java RecordClient tcp
//    UDP      → java RecordServer udp    |  java RecordClient udp
//    HTTP     → java RecordServer http   |  open browser: http://localhost:8080
// ============================================================
 
// ─────────────────────────────────────────────
// INTERFACES  (MODULE 1 — Interface)
// ─────────────────────────────────────────────
interface Recordable {
    void saveRecord(Person person) throws Exception;
    List<Person> loadAllRecords() throws Exception;
    boolean deleteRecord(String id) throws Exception;
    Person searchRecord(String id) throws Exception;
    boolean updateRecord(Person person) throws Exception;
}
 
interface Displayable {
    void displayAll() throws Exception;
    void displayOne(String id) throws Exception;
}
 
// ─────────────────────────────────────────────
// ABSTRACT CLASS  (MODULE 1 — Abstraction)
// ─────────────────────────────────────────────
abstract class Person {
    private String id;
    private String name;
    private String email;
    private String contactNumber;
 
    public Person(String id, String name, String email, String contactNumber) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.contactNumber = contactNumber;
    }
 
    // ENCAPSULATION — getters & setters
    public String getId()            { return id; }
    public String getName()          { return name; }
    public String getEmail()         { return email; }
    public String getContactNumber() { return contactNumber; }
 
    public void setId(String id)           { this.id = id; }
    public void setName(String name)       { this.name = name; }
    public void setEmail(String email)     { this.email = email; }
    public void setContactNumber(String c) { this.contactNumber = c; }
 
    // ABSTRACT METHODS — subclasses must implement
    public abstract String getRole();
    public abstract String displayInfo();
    public abstract String toCSV();
 
    @Override
    public String toString() { return displayInfo(); }
}
 
// ─────────────────────────────────────────────
// MODEL: Student  (MODULE 1 — Inheritance)
// ─────────────────────────────────────────────
class Student extends Person {
    private String course;
    private String yearLevel;
    private double gpa;
 
    public Student(String id, String name, String email, String contact,
                   String course, String yearLevel, double gpa) {
        super(id, name, email, contact);
        this.course    = course;
        this.yearLevel = yearLevel;
        this.gpa       = gpa;
    }
 
    public String getCourse()    { return course; }
    public String getYearLevel() { return yearLevel; }
    public double getGpa()       { return gpa; }
 
    // POLYMORPHISM — overriding abstract methods
    @Override public String getRole() { return "STUDENT"; }
 
    @Override
    public String displayInfo() {
        return String.format(
            "+-----------------------------------------+\n" +
            "|  Role    : %-30s|\n" +
            "|  ID      : %-30s|\n" +
            "|  Name    : %-30s|\n" +
            "|  Course  : %-30s|\n" +
            "|  Year    : %-30s|\n" +
            "|  GPA     : %-30s|\n" +
            "|  Email   : %-30s|\n" +
            "|  Contact : %-30s|\n" +
            "+-----------------------------------------+",
            getRole(), getId(), getName(), course, yearLevel,
            String.valueOf(gpa), getEmail(), getContactNumber()
        );
    }
 
    // MODULE 2 — Java I/O: CSV format for file storage
    @Override
    public String toCSV() {
        return String.join(",", getRole(), getId(), getName(),
                getEmail(), getContactNumber(), course, yearLevel, String.valueOf(gpa));
    }
 
    public static Student fromCSV(String line) {
        String[] p = line.split(",");
        return new Student(p[1], p[2], p[3], p[4], p[5], p[6], Double.parseDouble(p[7]));
    }
}
 
// ─────────────────────────────────────────────
// MODEL: Teacher  (MODULE 1 — Inheritance)
// ─────────────────────────────────────────────
class Teacher extends Person {
    private String department;
    private String specialization;
    private String employeeType;
 
    public Teacher(String id, String name, String email, String contact,
                   String department, String specialization, String employeeType) {
        super(id, name, email, contact);
        this.department     = department;
        this.specialization = specialization;
        this.employeeType   = employeeType;
    }
 
    public String getDepartment()     { return department; }
    public String getSpecialization() { return specialization; }
    public String getEmployeeType()   { return employeeType; }
 
    // POLYMORPHISM — overriding abstract methods
    @Override public String getRole() { return "TEACHER"; }
 
    @Override
    public String displayInfo() {
        return String.format(
            "+-----------------------------------------+\n" +
            "|  Role           : %-22s|\n" +
            "|  ID             : %-22s|\n" +
            "|  Name           : %-22s|\n" +
            "|  Department     : %-22s|\n" +
            "|  Specialization : %-22s|\n" +
            "|  Employee Type  : %-22s|\n" +
            "|  Email          : %-22s|\n" +
            "|  Contact        : %-22s|\n" +
            "+-----------------------------------------+",
            getRole(), getId(), getName(), department,
            specialization, employeeType, getEmail(), getContactNumber()
        );
    }
 
    // MODULE 2 — Java I/O: CSV format for file storage
    @Override
    public String toCSV() {
        return String.join(",", getRole(), getId(), getName(),
                getEmail(), getContactNumber(), department, specialization, employeeType);
    }
 
    public static Teacher fromCSV(String line) {
        String[] p = line.split(",");
        return new Teacher(p[1], p[2], p[3], p[4], p[5], p[6], p[7]);
    }
}
 
// ─────────────────────────────────────────────
// FILE MANAGER  (MODULE 2 — Java I/O + MODULE 1 — Interface)
// ─────────────────────────────────────────────
class FileManager implements Recordable, Displayable {
 
    private static final String DATA_DIR     = "data/";
    private static final String RECORDS_FILE = DATA_DIR + "records.txt";
 
    public FileManager() {
        // MODULE 2 — Java I/O: create folder/file if missing
        File dir = new File(DATA_DIR);
        if (!dir.exists()) dir.mkdirs();
        File file = new File(RECORDS_FILE);
        try { if (!file.exists()) file.createNewFile(); }
        catch (IOException e) { System.out.println("[ERROR] " + e.getMessage()); }
    }
 
    // MODULE 2 — Java I/O: append record to file
    @Override
    public void saveRecord(Person person) throws Exception {
        if (searchRecord(person.getId()) != null)
            throw new Exception("ID " + person.getId() + " already exists!");
        try (BufferedWriter w = new BufferedWriter(new FileWriter(RECORDS_FILE, true))) {
            w.write(person.toCSV());
            w.newLine();
        }
    }
 
    // MODULE 2 — Java I/O: read all records from file
    @Override
    public List<Person> loadAllRecords() throws Exception {
        List<Person> list = new ArrayList<>();
        try (BufferedReader r = new BufferedReader(new FileReader(RECORDS_FILE))) {
            String line;
            while ((line = r.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) continue;
                // POLYMORPHISM — create correct subtype based on CSV prefix
                if (line.startsWith("STUDENT"))      list.add(Student.fromCSV(line));
                else if (line.startsWith("TEACHER")) list.add(Teacher.fromCSV(line));
            }
        }
        return list;
    }
 
    // MODULE 2 — Java I/O: rewrite file without deleted record
    @Override
    public boolean deleteRecord(String id) throws Exception {
        List<Person> all = loadAllRecords();
        boolean removed  = all.removeIf(p -> p.getId().equalsIgnoreCase(id));
        if (removed) rewriteFile(all);
        return removed;
    }
 
    @Override
    public Person searchRecord(String id) throws Exception {
        for (Person p : loadAllRecords())
            if (p.getId().equalsIgnoreCase(id)) return p;
        return null;
    }
 
    @Override
    public boolean updateRecord(Person updated) throws Exception {
        List<Person> all = loadAllRecords();
        boolean found = false;
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).getId().equalsIgnoreCase(updated.getId())) {
                all.set(i, updated);
                found = true;
                break;
            }
        }
        if (found) rewriteFile(all);
        return found;
    }
 
    @Override
    public void displayAll() throws Exception {
        List<Person> all = loadAllRecords();
        if (all.isEmpty()) { System.out.println("[INFO] No records found."); return; }
        for (Person p : all) System.out.println(p.displayInfo() + "\n");
    }
 
    @Override
    public void displayOne(String id) throws Exception {
        Person p = searchRecord(id);
        if (p != null) System.out.println(p.displayInfo());
        else System.out.println("[NOT FOUND] No record with ID: " + id);
    }
 
    public List<Person> loadByRole(String role) throws Exception {
        List<Person> result = new ArrayList<>();
        for (Person p : loadAllRecords())
            if (p.getRole().equals(role)) result.add(p);
        return result;
    }
 
    private void rewriteFile(List<Person> list) throws Exception {
        try (BufferedWriter w = new BufferedWriter(new FileWriter(RECORDS_FILE, false))) {
            for (Person p : list) { w.write(p.toCSV()); w.newLine(); }
        }
    }
}
 
// ─────────────────────────────────────────────
// COMMAND PROCESSOR
// Shared logic used by TCP, UDP, and HTTP servers.
// Accepts a plain-text request and returns a plain-text response.
// Format: first line = COMMAND, second line = data (if needed)
// ─────────────────────────────────────────────
class CommandProcessor {
 
    private static final FileManager fm = new FileManager();
 
    public static String process(String fullRequest) {
        try {
            String[] lines = fullRequest.trim().split("\n");
            String cmd = lines[0].trim().toUpperCase();
 
            switch (cmd) {
                case "ADD_STUDENT": {
                    if (lines.length < 2) return "[ERROR] Missing student data.";
                    String[] p = lines[1].split("\\|");
                    fm.saveRecord(new Student(
                        p[0], p[1], p[2], p[3], p[4], p[5], Double.parseDouble(p[6])));
                    return "[SUCCESS] Student added: " + p[1];
                }
                case "ADD_TEACHER": {
                    if (lines.length < 2) return "[ERROR] Missing teacher data.";
                    String[] p = lines[1].split("\\|");
                    fm.saveRecord(new Teacher(p[0], p[1], p[2], p[3], p[4], p[5], p[6]));
                    return "[SUCCESS] Teacher added: " + p[1];
                }
                case "VIEW_STUDENTS": {
                    List<Person> list = fm.loadByRole("STUDENT");
                    if (list.isEmpty()) return "[INFO] No students found.";
                    StringBuilder sb = new StringBuilder();
                    for (Person p : list) sb.append(p.displayInfo()).append("\n");
                    return sb.toString();
                }
                case "VIEW_TEACHERS": {
                    List<Person> list = fm.loadByRole("TEACHER");
                    if (list.isEmpty()) return "[INFO] No teachers found.";
                    StringBuilder sb = new StringBuilder();
                    for (Person p : list) sb.append(p.displayInfo()).append("\n");
                    return sb.toString();
                }
                case "VIEW_ALL": {
                    List<Person> list = fm.loadAllRecords();
                    if (list.isEmpty()) return "[INFO] No records found.";
                    StringBuilder sb = new StringBuilder();
                    for (Person p : list) sb.append(p.displayInfo()).append("\n");
                    return sb.toString();
                }
                case "SEARCH": {
                    if (lines.length < 2) return "[ERROR] Missing ID.";
                    String id    = lines[1].trim();
                    Person found = fm.searchRecord(id);
                    return found != null
                        ? found.displayInfo()
                        : "[NOT FOUND] No record with ID: " + id;
                }
                case "DELETE": {
                    if (lines.length < 2) return "[ERROR] Missing ID.";
                    String id = lines[1].trim();
                    return fm.deleteRecord(id)
                        ? "[SUCCESS] Record deleted: " + id
                        : "[NOT FOUND] No record with ID: " + id;
                }
                default:
                    return "[ERROR] Unknown command: " + cmd;
            }
        } catch (Exception e) {
            return "[ERROR] " + e.getMessage();
        }
    }
}
 
// ─────────────────────────────────────────────
// MAIN — standalone demo for Modules 1 & 2
// ─────────────────────────────────────────────
public class StudentRecordSystem {
    public static void main(String[] args) {
        System.out.println("+================================================+");
        System.out.println("|        STUDENT RECORD SYSTEM                    |");
        System.out.println("|  Module 1: OOP  |  Module 2: Java I/O           |");
        System.out.println("|  Module 3: See RecordServer & RecordClient       |");
        System.out.println("+================================================+");
        System.out.println();
        System.out.println("  Compile all files:");
        System.out.println("    javac StudentRecordSystem.java RecordServer.java RecordClient.java");
        System.out.println();
        System.out.println("  Run Module 3 networking:");
        System.out.println("    TCP  -> java RecordServer tcp    |  java RecordClient tcp");
        System.out.println("    UDP  -> java RecordServer udp    |  java RecordClient udp");
        System.out.println("    HTTP -> java RecordServer http   |  open http://localhost:8080");
        System.out.println();
        System.out.println("  [DEMO] Testing OOP + File I/O...");
 
        FileManager fm = new FileManager();
        try {
            Student s = new Student("S001", "Juan Dela Cruz", "juan@email.com",
                                    "09171234567", "BSIT", "3rd Year", 1.75);
            fm.saveRecord(s);
            System.out.println("\n[DEMO] Student added:");
            System.out.println(s.displayInfo());
 
            Teacher t = new Teacher("T001", "Maria Santos", "maria@email.com",
                                    "09181234567", "IT Department", "Networks", "Full-time");
            fm.saveRecord(t);
            System.out.println("\n[DEMO] Teacher added:");
            System.out.println(t.displayInfo());
 
            System.out.println("\n[DEMO] Records saved to data/records.txt");
        } catch (Exception e) {
            System.out.println("[NOTE] " + e.getMessage());
        }
    }
}