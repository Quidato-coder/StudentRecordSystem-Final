import java.io.*;
import java.net.*;
import java.util.*;

// ============================================================
//  RECORD CLIENT — Module 3: TCP, UDP, HTTP
//  Depends on: StudentRecordSystem.java (models)
//              RecordServer.java         (must be running first)
//
//  Usage:
//    java RecordClient tcp   → connects to TCP server on port 5555
//    java RecordClient udp   → connects to UDP server on port 5556
//    java RecordClient http  → prints curl/browser examples for HTTP
// ============================================================

public class RecordClient {

    static final String HOST      = "localhost";
    static final int    TCP_PORT  = 5555;
    static final int    UDP_PORT  = 5556;
    static final int    HTTP_PORT = 8080;

    // ── Entry point ──────────────────────────────────────────
    public static void main(String[] args) {
        if (args.length == 0) {
            printUsage();
            return;
        }
        switch (args[0].toLowerCase()) {
            case "tcp":  startTCPClient();  break;
            case "udp":  startUDPClient();  break;
            case "http": showHTTPInfo();    break;
            default:
                System.out.println("[ERROR] Unknown mode: " + args[0]);
                printUsage();
        }
    }

    static void printUsage() {
        System.out.println("Usage: java RecordClient <mode>");
        System.out.println("  tcp   → interactive TCP  client (port " + TCP_PORT + ")");
        System.out.println("  udp   → interactive UDP  client (port " + UDP_PORT + ")");
        System.out.println("  http  → show HTTP usage  (port " + HTTP_PORT + ")");
    }

    // ═══════════════════════════════════════════════════════
    //  MODULE 3 — TCP CLIENT
    //  Protocol  : TCP (Transmission Control Protocol)
    //  Feature   : Connection-oriented, reliable, ordered delivery
    //  Transport : java.net.Socket
    //  Port      : 5555
    //
    //  How it works:
    //    1. Socket connects to the TCP server.
    //    2. User picks a command from the menu.
    //    3. Client sends command (+ data if needed) as plain text.
    //    4. Reads lines from server until "END_OF_RESPONSE" sentinel.
    // ═══════════════════════════════════════════════════════
    static void startTCPClient() {
        System.out.println("+======================================+");
        System.out.println("|   RECORD CLIENT — TCP (port 5555)   |");
        System.out.println("|  Connection-oriented, reliable       |");
        System.out.println("+======================================+");

        try (
            Socket socket = new Socket(HOST, TCP_PORT);
            PrintWriter    out = new PrintWriter(socket.getOutputStream(), true);
            BufferedReader in  = new BufferedReader(
                                     new InputStreamReader(socket.getInputStream()));
            Scanner        sc  = new Scanner(System.in)
        ) {
            System.out.println("[TCP] Connected to " + HOST + ":" + TCP_PORT + "\n");

            boolean running = true;
            while (running) {
                printMenu("TCP");
                String choice = sc.nextLine().trim();

                switch (choice) {
                    // ── ADD STUDENT ──────────────────────────
                    case "1": {
                        System.out.println("\n--- ADD STUDENT ---");
                        String data = promptStudent(sc);
                        out.println("ADD_STUDENT");
                        out.println(data);
                        System.out.println("\n[SERVER RESPONSE]");
                        printResponse(in);
                        break;
                    }
                    // ── ADD TEACHER ──────────────────────────
                    case "2": {
                        System.out.println("\n--- ADD TEACHER ---");
                        String data = promptTeacher(sc);
                        out.println("ADD_TEACHER");
                        out.println(data);
                        System.out.println("\n[SERVER RESPONSE]");
                        printResponse(in);
                        break;
                    }
                    // ── VIEW STUDENTS ────────────────────────
                    case "3": {
                        out.println("VIEW_STUDENTS");
                        System.out.println("\n[SERVER RESPONSE — STUDENTS]");
                        printResponse(in);
                        break;
                    }
                    // ── VIEW TEACHERS ────────────────────────
                    case "4": {
                        out.println("VIEW_TEACHERS");
                        System.out.println("\n[SERVER RESPONSE — TEACHERS]");
                        printResponse(in);
                        break;
                    }
                    // ── VIEW ALL ─────────────────────────────
                    case "5": {
                        out.println("VIEW_ALL");
                        System.out.println("\n[SERVER RESPONSE — ALL RECORDS]");
                        printResponse(in);
                        break;
                    }
                    // ── SEARCH ───────────────────────────────
                    case "6": {
                        System.out.print("Enter ID to search: ");
                        String id = sc.nextLine().trim();
                        out.println("SEARCH");
                        out.println(id);
                        System.out.println("\n[SERVER RESPONSE]");
                        printResponse(in);
                        break;
                    }
                    // ── DELETE ───────────────────────────────
                    case "7": {
                        System.out.print("Enter ID to delete: ");
                        String id = sc.nextLine().trim();
                        out.println("DELETE");
                        out.println(id);
                        System.out.println("\n[SERVER RESPONSE]");
                        printResponse(in);
                        break;
                    }
                    // ── EXIT ─────────────────────────────────
                    case "0":
                        running = false;
                        System.out.println("[TCP] Disconnecting...");
                        break;
                    default:
                        System.out.println("[ERROR] Invalid choice. Try again.");
                }
            }
        } catch (ConnectException e) {
            System.out.println("[ERROR] Cannot connect to TCP server on port " + TCP_PORT);
            System.out.println("        Make sure you ran: java RecordServer tcp");
        } catch (Exception e) {
            System.out.println("[TCP ERROR] " + e.getMessage());
        }
    }

    // Read lines from server until END_OF_RESPONSE sentinel
    private static void printResponse(BufferedReader in) throws IOException {
        String line;
        while ((line = in.readLine()) != null) {
            if (line.equals("END_OF_RESPONSE")) break;
            System.out.println(line);
        }
        System.out.println();
    }

    // ═══════════════════════════════════════════════════════
    //  MODULE 3 — UDP CLIENT
    //  Protocol  : UDP (User Datagram Protocol)
    //  Feature   : Connectionless, fast, no guarantee of delivery/order
    //  Transport : java.net.DatagramSocket / DatagramPacket
    //  Port      : 5556
    //
    //  How it works:
    //    1. DatagramSocket created (no connection — just a socket).
    //    2. User picks a command from the menu.
    //    3. Full request packed into one DatagramPacket and sent.
    //    4. Client waits for one response packet (2-second timeout).
    //    5. No persistent connection — each request is independent.
    // ═══════════════════════════════════════════════════════
    static void startUDPClient() {
        System.out.println("+======================================+");
        System.out.println("|   RECORD CLIENT — UDP (port 5556)   |");
        System.out.println("|  Connectionless, lightweight         |");
        System.out.println("+======================================+");

        try (
            DatagramSocket socket = new DatagramSocket();
            Scanner sc = new Scanner(System.in)
        ) {
            socket.setSoTimeout(2000); // 2-second receive timeout
            InetAddress server = InetAddress.getByName(HOST);
            System.out.println("[UDP] Ready to send to " + HOST + ":" + UDP_PORT + "\n");

            boolean running = true;
            while (running) {
                printMenu("UDP");
                String choice = sc.nextLine().trim();
                String request = null;

                switch (choice) {
                    case "1": {
                        System.out.println("\n--- ADD STUDENT ---");
                        request = "ADD_STUDENT\n" + promptStudent(sc);
                        break;
                    }
                    case "2": {
                        System.out.println("\n--- ADD TEACHER ---");
                        request = "ADD_TEACHER\n" + promptTeacher(sc);
                        break;
                    }
                    case "3": request = "VIEW_STUDENTS"; break;
                    case "4": request = "VIEW_TEACHERS"; break;
                    case "5": request = "VIEW_ALL";      break;
                    case "6": {
                        System.out.print("Enter ID to search: ");
                        String id = sc.nextLine().trim();
                        request = "SEARCH\n" + id;
                        break;
                    }
                    case "7": {
                        System.out.print("Enter ID to delete: ");
                        String id = sc.nextLine().trim();
                        request = "DELETE\n" + id;
                        break;
                    }
                    case "0":
                        running = false;
                        System.out.println("[UDP] Closing client...");
                        continue;
                    default:
                        System.out.println("[ERROR] Invalid choice. Try again.");
                        continue;
                }

                if (request != null) {
                    // Send the request as a UDP packet
                    byte[] sendBytes = request.getBytes("UTF-8");
                    DatagramPacket sendPacket = new DatagramPacket(
                        sendBytes, sendBytes.length, server, UDP_PORT);
                    socket.send(sendPacket);
                    System.out.println("[UDP] Packet sent (" + sendBytes.length + " bytes)");

                    // Receive the response
                    try {
                        byte[] recvBuffer = new byte[65507];
                        DatagramPacket recvPacket = new DatagramPacket(recvBuffer, recvBuffer.length);
                        socket.receive(recvPacket);
                        String response = new String(recvPacket.getData(), 0,
                                                     recvPacket.getLength(), "UTF-8");
                        System.out.println("\n[SERVER RESPONSE]");
                        System.out.println(response);
                        System.out.println();
                    } catch (SocketTimeoutException e) {
                        System.out.println("[TIMEOUT] No response from UDP server. Is it running?");
                    }
                }
            }
        } catch (Exception e) {
            System.out.println("[UDP ERROR] " + e.getMessage());
        }
    }

    // ═══════════════════════════════════════════════════════
    //  MODULE 3 — HTTP INFO
    //  The HTTP server is accessible via any web browser.
    //  This just prints the available endpoints for reference.
    // ═══════════════════════════════════════════════════════
    static void showHTTPInfo() {
        System.out.println("+==========================================+");
        System.out.println("|  RECORD CLIENT — HTTP (port 8080)        |");
        System.out.println("|  Browser-accessible HTTP endpoints       |");
        System.out.println("+==========================================+");
        System.out.println();
        System.out.println("  Open your browser and go to:");
        System.out.println();
        System.out.println("  GET  http://localhost:8080/           → Home page");
        System.out.println("  GET  http://localhost:8080/students   → View all students");
        System.out.println("  GET  http://localhost:8080/teachers   → View all teachers");
        System.out.println("  GET  http://localhost:8080/all        → View all records");
        System.out.println("  GET  http://localhost:8080/search?id=S001  → Search by ID");
        System.out.println("  GET  http://localhost:8080/addform    → Add record form");
        System.out.println();
        System.out.println("  Or use curl from terminal:");
        System.out.println("    curl http://localhost:8080/students");
        System.out.println("    curl \"http://localhost:8080/search?id=S001\"");
        System.out.println();
        System.out.println("  NOTE: Start the HTTP server first:");
        System.out.println("    java RecordServer http");
        System.out.println();
    }

    // ── Shared Menu ──────────────────────────────────────────
    static void printMenu(String protocol) {
        System.out.println("╔══════════════════════════════════════╗");
        System.out.println("║   STUDENT RECORD SYSTEM — " + protocol + " Client  ║");
        System.out.println("╠══════════════════════════════════════╣");
        System.out.println("║  [1] Add Student                     ║");
        System.out.println("║  [2] Add Teacher                     ║");
        System.out.println("║  [3] View All Students               ║");
        System.out.println("║  [4] View All Teachers               ║");
        System.out.println("║  [5] View All Records                ║");
        System.out.println("║  [6] Search by ID                    ║");
        System.out.println("║  [7] Delete by ID                    ║");
        System.out.println("║  [0] Exit                            ║");
        System.out.println("╚══════════════════════════════════════╝");
        System.out.print("Enter choice: ");
    }

    // ── Input Prompts ─────────────────────────────────────────
    // Returns pipe-delimited data string: id|name|email|contact|course|year|gpa
    static String promptStudent(Scanner sc) {
        System.out.print("Student ID    : "); String id      = sc.nextLine().trim();
        System.out.print("Full Name     : "); String name    = sc.nextLine().trim();
        System.out.print("Email         : "); String email   = sc.nextLine().trim();
        System.out.print("Contact No.   : "); String contact = sc.nextLine().trim();
        System.out.print("Course        : "); String course  = sc.nextLine().trim();
        System.out.print("Year Level    : "); String year    = sc.nextLine().trim();
        System.out.print("GPA (e.g 1.75): "); String gpa    = sc.nextLine().trim();
        return String.join("|", id, name, email, contact, course, year, gpa);
    }

    // Returns pipe-delimited data string: id|name|email|contact|dept|spec|emptype
    static String promptTeacher(Scanner sc) {
        System.out.print("Teacher ID        : "); String id      = sc.nextLine().trim();
        System.out.print("Full Name         : "); String name    = sc.nextLine().trim();
        System.out.print("Email             : "); String email   = sc.nextLine().trim();
        System.out.print("Contact No.       : "); String contact = sc.nextLine().trim();
        System.out.print("Department        : "); String dept    = sc.nextLine().trim();
        System.out.print("Specialization    : "); String spec    = sc.nextLine().trim();
        System.out.print("Type (Full/Part)  : "); String type    = sc.nextLine().trim();
        return String.join("|", id, name, email, contact, dept, spec, type);
    }
}
