import java.io.*;
import java.net.*;
import java.util.*;
 
// ============================================================
//  RECORD SERVER — Module 3: TCP, UDP, HTTP
//  Depends on: StudentRecordSystem.java (CommandProcessor, models)
//
//  Usage:
//    java RecordServer tcp    → starts TCP server  on port 5555
//    java RecordServer udp    → starts UDP server  on port 5556
//    java RecordServer http   → starts HTTP server on port 8080
//    java RecordServer all    → starts all three servers at once
// ============================================================
 
public class RecordServer {
 
    // ── Port constants ──────────────────────────────────────
    static final int TCP_PORT  = 5555;
    static final int UDP_PORT  = 5556;
    static final int HTTP_PORT = 8080;
 
    // ── Entry point ─────────────────────────────────────────
    public static void main(String[] args) {
        if (args.length == 0) {
            printUsage();
            return;
        }
        switch (args[0].toLowerCase()) {
            case "tcp":  startTCP();  break;
            case "udp":  startUDP();  break;
            case "http": startHTTP(); break;
            case "all":
                // Start all three servers in separate threads
                new Thread(RecordServer::startTCP,  "TCP-Server").start();
                new Thread(RecordServer::startUDP,  "UDP-Server").start();
                new Thread(RecordServer::startHTTP, "HTTP-Server").start();
                System.out.println("[ALL] TCP:" + TCP_PORT
                    + "  UDP:" + UDP_PORT + "  HTTP:" + HTTP_PORT + " started.");
                break;
            default:
                System.out.println("[ERROR] Unknown mode: " + args[0]);
                printUsage();
        }
    }
 
    static void printUsage() {
        System.out.println("Usage: java RecordServer <mode>");
        System.out.println("  tcp   → TCP  server on port " + TCP_PORT);
        System.out.println("  udp   → UDP  server on port " + UDP_PORT);
        System.out.println("  http  → HTTP server on port " + HTTP_PORT);
        System.out.println("  all   → start all three servers");
    }
 
    // ═══════════════════════════════════════════════════════
    //  MODULE 3 — TCP SERVER
    //  Protocol  : TCP (Transmission Control Protocol)
    //  Feature   : Connection-oriented, reliable, ordered delivery
    //  Transport : java.net.ServerSocket / Socket
    //  Port      : 5555
    //
    //  How it works:
    //    1. ServerSocket.accept() blocks until a client connects.
    //    2. Each client gets its own Thread to handle commands.
    //    3. Commands sent as plain text lines (PrintWriter / BufferedReader).
    //    4. Server responds and ends each response with "END_OF_RESPONSE".
    // ═══════════════════════════════════════════════════════
    static void startTCP() {
        System.out.println("+======================================+");
        System.out.println("|   RECORD SERVER — TCP (port 5555)   |");
        System.out.println("|  Connection-oriented, reliable       |");
        System.out.println("+======================================+");
 
        try (ServerSocket serverSocket = new ServerSocket(TCP_PORT)) {
            System.out.println("[TCP] Listening on port " + TCP_PORT + "...\n");
 
            while (true) {
                Socket client = serverSocket.accept();
                System.out.println("[TCP] Client connected: "
                    + client.getInetAddress().getHostAddress());
 
                // Handle each client in a new thread (supports multiple clients)
                new Thread(() -> handleTCPClient(client), "TCP-Client").start();
            }
        } catch (IOException e) {
            System.out.println("[TCP ERROR] " + e.getMessage());
        }
    }
 
    private static void handleTCPClient(Socket socket) {
        try (
            BufferedReader in  = new BufferedReader(
                                     new InputStreamReader(socket.getInputStream()));
            PrintWriter    out = new PrintWriter(socket.getOutputStream(), true)
        ) {
            String cmd;
            // Keep reading commands until the client disconnects
            while ((cmd = in.readLine()) != null) {
                System.out.println("[TCP] Command: " + cmd);
 
                // Build the full request (command + optional data line)
                StringBuilder request = new StringBuilder(cmd);
                // Commands that carry a second line of data:
                if (cmd.equalsIgnoreCase("ADD_STUDENT")
                 || cmd.equalsIgnoreCase("ADD_TEACHER")
                 || cmd.equalsIgnoreCase("SEARCH")
                 || cmd.equalsIgnoreCase("DELETE")) {
                    String data = in.readLine();
                    if (data != null) request.append("\n").append(data);
                }
 
                // Process and send response line-by-line
                String response = CommandProcessor.process(request.toString());
                for (String line : response.split("\n")) out.println(line);
                out.println("END_OF_RESPONSE");   // sentinel so client knows when to stop
            }
        } catch (Exception e) {
            System.out.println("[TCP] Client disconnected: " + e.getMessage());
        }
    }
 
    // ═══════════════════════════════════════════════════════
    //  MODULE 3 — UDP SERVER
    //  Protocol  : UDP (User Datagram Protocol)
    //  Feature   : Connectionless, fast, no guarantee of delivery/order
    //  Transport : java.net.DatagramSocket / DatagramPacket
    //  Port      : 5556
    //
    //  How it works:
    //    1. DatagramSocket.receive() blocks for incoming packets.
    //    2. Each packet contains the full request as a UTF-8 string.
    //    3. Server processes and sends the response back as one packet.
    //    4. No persistent connection — every request is independent.
    //
    //  Limitation: max packet size = 64 KB; large record lists are chunked.
    // ═══════════════════════════════════════════════════════
    static void startUDP() {
        System.out.println("+======================================+");
        System.out.println("|   RECORD SERVER — UDP (port 5556)   |");
        System.out.println("|  Connectionless, lightweight         |");
        System.out.println("+======================================+");
 
        try (DatagramSocket socket = new DatagramSocket(UDP_PORT)) {
            System.out.println("[UDP] Listening on port " + UDP_PORT + "...\n");
 
            byte[] buffer = new byte[65507]; // max UDP payload
 
            while (true) {
                DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
                socket.receive(packet);
 
                String request = new String(packet.getData(), 0,
                                            packet.getLength(), "UTF-8");
                System.out.println("[UDP] Request from "
                    + packet.getAddress().getHostAddress()
                    + ":" + packet.getPort()
                    + " → " + request.split("\n")[0].trim());
 
                String response = CommandProcessor.process(request);
 
                // Send response back to the sender
                byte[] responseBytes = response.getBytes("UTF-8");
                // Chunk if too large (>60 KB)
                if (responseBytes.length > 60000) {
                    response = response.substring(0, 60000) + "\n[INFO] Response truncated.";
                    responseBytes = response.getBytes("UTF-8");
                }
                DatagramPacket reply = new DatagramPacket(
                    responseBytes, responseBytes.length,
                    packet.getAddress(), packet.getPort());
                socket.send(reply);
            }
        } catch (IOException e) {
            System.out.println("[UDP ERROR] " + e.getMessage());
        }
    }
 
    // ═══════════════════════════════════════════════════════
    //  MODULE 3 — HTTP SERVER  (raw implementation)
    //  Protocol  : HTTP/1.1 over TCP
    //  Feature   : Text-based request/response; browser-accessible
    //  Transport : java.net.ServerSocket (same as TCP but speaks HTTP)
    //  Port      : 8080
    //
    //  Supported endpoints:
    //    GET  /                  → home page with navigation links
    //    GET  /students          → view all students (HTML table)
    //    GET  /teachers          → view all teachers (HTML table)
    //    GET  /all               → view all records  (HTML table)
    //    GET  /search?id=<ID>    → search by ID
    //    POST /add               → add student or teacher (form submit)
    //    POST /delete            → delete a record (form submit)
    //
    //  How it works:
    //    1. Accept TCP connection (HTTP is built on TCP).
    //    2. Read the HTTP request line and headers.
    //    3. Parse the URL path / query string / POST body.
    //    4. Call CommandProcessor and wrap result in HTML.
    //    5. Write an HTTP/1.1 200 OK response with the HTML body.
    // ═══════════════════════════════════════════════════════
    static void startHTTP() {
        System.out.println("+==========================================+");
        System.out.println("|  RECORD SERVER — HTTP (port 8080)        |");
        System.out.println("|  Open: http://localhost:8080             |");
        System.out.println("+==========================================+");
 
        try (ServerSocket serverSocket = new ServerSocket(HTTP_PORT)) {
            System.out.println("[HTTP] Listening on port " + HTTP_PORT + "...\n");
 
            while (true) {
                Socket client = serverSocket.accept();
                new Thread(() -> handleHTTPClient(client), "HTTP-Client").start();
            }
        } catch (IOException e) {
            System.out.println("[HTTP ERROR] " + e.getMessage());
        }
    }
 
    private static void handleHTTPClient(Socket socket) {
        try (
            BufferedReader  in  = new BufferedReader(
                                      new InputStreamReader(socket.getInputStream()));
            OutputStream    raw = socket.getOutputStream();
            PrintWriter     out = new PrintWriter(raw, true)
        ) {
            // ── Parse HTTP request line ──────────────────────
            String requestLine = in.readLine();
            if (requestLine == null || requestLine.isEmpty()) return;
 
            System.out.println("[HTTP] " + requestLine);
 
            String[] parts  = requestLine.split(" ");
            String   method = parts.length > 0 ? parts[0] : "GET";
            String   fullPath = parts.length > 1 ? parts[1] : "/";
 
            // ── Read headers ─────────────────────────────────
            Map<String, String> headers = new LinkedHashMap<>();
            String headerLine;
            int contentLength = 0;
            while ((headerLine = in.readLine()) != null && !headerLine.isEmpty()) {
                int colon = headerLine.indexOf(':');
                if (colon > 0) {
                    String key = headerLine.substring(0, colon).trim().toLowerCase();
                    String val = headerLine.substring(colon + 1).trim();
                    headers.put(key, val);
                    if (key.equals("content-length"))
                        contentLength = Integer.parseInt(val);
                }
            }
 
            // ── Read POST body ────────────────────────────────
            String body = "";
            if (method.equalsIgnoreCase("POST") && contentLength > 0) {
                char[] buf = new char[contentLength];
                in.read(buf, 0, contentLength);
                body = new String(buf);
            }
 
            // ── Route request ─────────────────────────────────
            String path  = fullPath.contains("?") ? fullPath.substring(0, fullPath.indexOf('?')) : fullPath;
            String query = fullPath.contains("?") ? fullPath.substring(fullPath.indexOf('?') + 1) : "";
 
            String htmlBody;
            switch (path) {
                case "/":          htmlBody = buildHomePage();                      break;
                case "/students":  htmlBody = buildRecordPage("VIEW_STUDENTS", "Students");  break;
                case "/teachers":  htmlBody = buildRecordPage("VIEW_TEACHERS", "Teachers");  break;
                case "/all":       htmlBody = buildRecordPage("VIEW_ALL",      "All Records"); break;
                case "/search":    htmlBody = buildSearchPage(query);              break;
                case "/add":       htmlBody = handleAddPost(body);                 break;
                case "/delete":    htmlBody = handleDeletePost(body);              break;
                case "/addform":   htmlBody = buildAddForm();                      break;
                default:           htmlBody = buildErrorPage("404 Not Found", path); break;
            }
 
            String httpResponse =
                "HTTP/1.1 200 OK\r\n" +
                "Content-Type: text/html; charset=UTF-8\r\n" +
                "Content-Length: " + htmlBody.getBytes("UTF-8").length + "\r\n" +
                "Connection: close\r\n" +
                "\r\n" +
                htmlBody;
 
            raw.write(httpResponse.getBytes("UTF-8"));
            raw.flush();
 
        } catch (Exception e) {
            System.out.println("[HTTP] Error: " + e.getMessage());
        }
    }
 
    // ── HTML Page Builders ───────────────────────────────────
 
    private static String buildHomePage() {
        return html("Student Record System",
            "<h1>&#127979; Student Record System</h1>" +
            "<p>Module 3 &mdash; TCP, UDP, HTTP</p>" +
            "<div class='nav'>" +
            "  <a href='/students'>&#128100; View Students</a>" +
            "  <a href='/teachers'>&#128104;&#8205;&#127979; View Teachers</a>" +
            "  <a href='/all'>&#128203; View All Records</a>" +
            "  <a href='/addform'>&#10133; Add Record</a>" +
            "</div>" +
            "<div class='info'>" +
            "  <h3>Active Servers</h3>" +
            "  <table><tr><th>Protocol</th><th>Port</th><th>Description</th></tr>" +
            "  <tr><td>TCP</td><td>" + TCP_PORT + "</td><td>Connection-oriented, reliable</td></tr>" +
            "  <tr><td>UDP</td><td>" + UDP_PORT + "</td><td>Connectionless, fast</td></tr>" +
            "  <tr><td>HTTP</td><td>" + HTTP_PORT + "</td><td>Browser-accessible (this page)</td></tr>" +
            "  </table>" +
            "</div>"
        );
    }
 
    private static String buildRecordPage(String command, String title) {
        String result = CommandProcessor.process(command);
        return html(title,
            "<h1>" + title + "</h1>" +
            "<a href='/'>&#8592; Back</a>" +
            "<pre class='result'>" + escapeHtml(result) + "</pre>"
        );
    }
 
    private static String buildSearchPage(String query) {
        Map<String, String> params = parseQuery(query);
        String id = params.getOrDefault("id", "").trim();
        String result = "";
        if (!id.isEmpty()) {
            result = CommandProcessor.process("SEARCH\n" + id);
        }
        return html("Search Record",
            "<h1>&#128269; Search Record</h1>" +
            "<a href='/'>&#8592; Back</a>" +
            "<form method='get' action='/search'>" +
            "  <label>Student / Teacher ID:</label>" +
            "  <input type='text' name='id' value='" + escapeHtml(id) + "' placeholder='e.g. S001' required>" +
            "  <button type='submit'>Search</button>" +
            "</form>" +
            (result.isEmpty() ? "" : "<pre class='result'>" + escapeHtml(result) + "</pre>")
        );
    }
 
    private static String buildAddForm() {
        return html("Add Record",
            "<h1>&#10133; Add New Record</h1>" +
            "<a href='/'>&#8592; Back</a>" +
 
            "<h3>Add Student</h3>" +
            "<form method='post' action='/add'>" +
            "  <input type='hidden' name='type' value='student'>" +
            "  <label>ID:</label>         <input type='text' name='id'      required><br>" +
            "  <label>Full Name:</label>  <input type='text' name='name'    required><br>" +
            "  <label>Email:</label>      <input type='email' name='email'  required><br>" +
            "  <label>Contact No.:</label><input type='text' name='contact' required><br>" +
            "  <label>Course:</label>     <input type='text' name='course'  required><br>" +
            "  <label>Year Level:</label> <input type='text' name='year'    required><br>" +
            "  <label>GPA:</label>        <input type='number' name='gpa' step='0.01' min='1' max='5' required><br>" +
            "  <button type='submit'>Add Student</button>" +
            "</form>" +
 
            "<hr>" +
            "<h3>Add Teacher</h3>" +
            "<form method='post' action='/add'>" +
            "  <input type='hidden' name='type' value='teacher'>" +
            "  <label>ID:</label>              <input type='text' name='id'      required><br>" +
            "  <label>Full Name:</label>        <input type='text' name='name'    required><br>" +
            "  <label>Email:</label>            <input type='email' name='email'  required><br>" +
            "  <label>Contact No.:</label>      <input type='text' name='contact' required><br>" +
            "  <label>Department:</label>       <input type='text' name='dept'    required><br>" +
            "  <label>Specialization:</label>   <input type='text' name='spec'    required><br>" +
            "  <label>Type (Full/Part):</label> <input type='text' name='emptype' required><br>" +
            "  <button type='submit'>Add Teacher</button>" +
            "</form>"
        );
    }
 
    private static String handleAddPost(String body) {
        Map<String, String> p = parseQuery(body);
        String type = p.getOrDefault("type", "");
        String result;
        if (type.equals("student")) {
            String data = p.get("id")      + "|" + p.get("name")    + "|" +
                          p.get("email")   + "|" + p.get("contact")  + "|" +
                          p.get("course")  + "|" + p.get("year")     + "|" +
                          p.get("gpa");
            result = CommandProcessor.process("ADD_STUDENT\n" + data);
        } else if (type.equals("teacher")) {
            String data = p.get("id")      + "|" + p.get("name")    + "|" +
                          p.get("email")   + "|" + p.get("contact")  + "|" +
                          p.get("dept")    + "|" + p.get("spec")     + "|" +
                          p.get("emptype");
            result = CommandProcessor.process("ADD_TEACHER\n" + data);
        } else {
            result = "[ERROR] Unknown record type.";
        }
        return html("Add Record — Result",
            "<h1>Add Record</h1>" +
            "<pre class='result'>" + escapeHtml(result) + "</pre>" +
            "<a href='/addform'>&#10133; Add Another</a> &nbsp; <a href='/'>&#8592; Home</a>"
        );
    }
 
    private static String handleDeletePost(String body) {
        Map<String, String> p = parseQuery(body);
        String id = p.getOrDefault("id", "").trim();
        String result = id.isEmpty()
            ? "[ERROR] No ID provided."
            : CommandProcessor.process("DELETE\n" + id);
        return html("Delete Record — Result",
            "<h1>Delete Record</h1>" +
            "<pre class='result'>" + escapeHtml(result) + "</pre>" +
            "<a href='/'>&#8592; Home</a>"
        );
    }
 
    private static String buildErrorPage(String error, String path) {
        return html("Error",
            "<h1>" + escapeHtml(error) + "</h1>" +
            "<p>Path not found: <code>" + escapeHtml(path) + "</code></p>" +
            "<a href='/'>&#8592; Back to Home</a>"
        );
    }
 
    // ── HTML Template ────────────────────────────────────────
    private static String html(String title, String content) {
        return "<!DOCTYPE html><html><head><meta charset='UTF-8'>" +
            "<title>" + escapeHtml(title) + " — SRS</title>" +
            "<style>" +
            "  body{font-family:monospace;max-width:900px;margin:30px auto;padding:0 20px;background:#1e1e2e;color:#cdd6f4}" +
            "  h1{color:#89b4fa} h3{color:#a6e3a1}" +
            "  a{color:#89dceb;text-decoration:none;margin:4px}" +
            "  a:hover{text-decoration:underline}" +
            "  .nav a{display:inline-block;background:#313244;padding:8px 16px;" +
            "         border-radius:6px;margin:4px;color:#89b4fa}" +
            "  .nav a:hover{background:#45475a}" +
            "  .info{background:#313244;padding:16px;border-radius:8px;margin-top:20px}" +
            "  table{border-collapse:collapse;width:100%}" +
            "  th{background:#45475a;padding:8px;text-align:left}" +
            "  td{padding:8px;border-bottom:1px solid #45475a}" +
            "  pre.result{background:#181825;padding:16px;border-radius:8px;" +
            "             overflow-x:auto;color:#a6e3a1;white-space:pre-wrap}" +
            "  form{background:#313244;padding:16px;border-radius:8px;margin:10px 0}" +
            "  label{display:inline-block;width:160px;color:#f38ba8}" +
            "  input{background:#1e1e2e;color:#cdd6f4;border:1px solid #6c7086;" +
            "        padding:4px 8px;border-radius:4px;margin:4px 0 8px 0;width:220px}" +
            "  button{background:#89b4fa;color:#1e1e2e;border:none;padding:8px 20px;" +
            "         border-radius:6px;cursor:pointer;font-weight:bold;margin-top:8px}" +
            "  button:hover{background:#b4befe}" +
            "  hr{border-color:#45475a;margin:20px 0}" +
            "</style></head><body>" +
            content +
            "</body></html>";
    }
 
    // ── Helpers ──────────────────────────────────────────────
 
    private static String escapeHtml(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }
 
    private static Map<String, String> parseQuery(String query) {
        Map<String, String> map = new LinkedHashMap<>();
        if (query == null || query.isEmpty()) return map;
        for (String pair : query.split("&")) {
            int eq = pair.indexOf('=');
            if (eq > 0) {
                String key = urlDecode(pair.substring(0, eq));
                String val = urlDecode(pair.substring(eq + 1));
                map.put(key, val);
            }
        }
        return map;
    }
 
    private static String urlDecode(String s) {
        try { return URLDecoder.decode(s, "UTF-8"); }
        catch (Exception e) { return s; }
    }
}