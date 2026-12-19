import com.pocketlab.lanflash.LanFlashServer;
import com.pocketlab.lanflash.LanProtocol;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

public class TestLanServer {
    static int pass = 0, fail = 0;
    static void check(boolean ok, String name) {
        if (ok) pass++;
        else { fail++; System.out.println("[FAIL] " + name); }
    }

    static String[] http(int port, String method, String path, byte[] body, boolean includeLen) throws Exception {
        try (Socket s = new Socket("127.0.0.1", port)) {
            s.setSoTimeout(4000);
            StringBuilder sb = new StringBuilder();
            sb.append(method).append(' ').append(path).append(" HTTP/1.1\r\n");
            sb.append("Host: 127.0.0.1\r\n");
            if (includeLen && body != null) sb.append("Content-Length: ").append(body.length).append("\r\n");
            sb.append("Connection: close\r\n\r\n");
            OutputStream out = s.getOutputStream();
            out.write(sb.toString().getBytes(StandardCharsets.UTF_8));
            if (body != null) out.write(body);
            out.flush();
            InputStream in = s.getInputStream();
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int r;
            while ((r = in.read(buf)) > 0) bos.write(buf, 0, r);
            byte[] all = bos.toByteArray();
            String text = new String(all, StandardCharsets.UTF_8);
            return new String[]{text};
        }
    }

    public static void main(String[] args) throws Exception {
        // 协议工具单元测试
        check("passwd".equals(LanProtocol.sanitizeFileName("../../etc/passwd")), "sanitize traversal");
        check("file.bin".equals(LanProtocol.sanitizeFileName("   ")), "sanitize blank");
        check("a_b.txt".equals(LanProtocol.sanitizeFileName("a:b.txt")), "sanitize colon");
        check(LanProtocol.sanitizeFileName("x").endsWith("x"), "sanitize short");
        check("image/png".equals(LanProtocol.mime("a.PNG")), "mime png");
        check("application/octet-stream".equals(LanProtocol.mime("noext")), "mime default");
        check("&lt;b&gt;&amp;&quot;".equals(LanProtocol.escapeHtml("<b>&\"")), "escape html");
        check("中文".equals(LanProtocol.queryParam("/x?name=%E4%B8%AD%E6%96%87", "name")), "query utf8");
        String[] rl = LanProtocol.parseRequestLine("put /a HTTP/1.1");
        check(rl != null && "PUT".equals(rl[0]) && "/a".equals(rl[1]), "parse request line");
        check(LanProtocol.parseRequestLine("junk") == null, "parse bad line");

        File dir = Files.createTempDirectory("lanflash-test").toFile();
        final List<String> events = new ArrayList<>();
        String token = "abc123token";
        LanFlashServer server = new LanFlashServer(dir, token, new LanFlashServer.Listener() {
            @Override public void onEvent(String message) { synchronized (events) { events.add(message); } }
        });
        server.start();
        int port = server.getPort();
        check(port > 0 && server.isRunning(), "server started on ephemeral port");
        String base = "/t/" + token + "/";

        String r = http(port, "GET", "/", null, true)[0];
        check(r.startsWith("HTTP/1.1 403"), "no token 403");
        r = http(port, "GET", "/t/wrong/", null, true)[0];
        check(r.startsWith("HTTP/1.1 403"), "wrong token 403");
        r = http(port, "GET", base, null, true)[0];
        check(r.startsWith("HTTP/1.1 200") && r.contains("局域网闪传"), "index page");
        check(r.contains("text/html"), "index content type");

        byte[] up = "hello 局域网".getBytes(StandardCharsets.UTF_8);
        String upName = "测试 文件.txt";
        String enc = URLEncoder.encode(upName, "UTF-8");
        r = http(port, "PUT", base + "upload?name=" + enc, up, true)[0];
        check(r.startsWith("HTTP/1.1 200") && r.contains("\"ok\":true"), "upload ok");
        File saved = new File(dir, upName);
        check(saved.isFile() && saved.length() == up.length, "upload saved on disk");
        synchronized (events) {
            check(events.size() == 1 && events.get(0).contains("收到文件") && events.get(0).contains(upName), "upload event");
        }

        r = http(port, "GET", base + "list", null, true)[0];
        check(r.startsWith("HTTP/1.1 200") && r.contains(upName) && r.contains("\"size\":" + up.length), "list contains uploaded file");

        r = http(port, "GET", base + "file?name=" + enc, null, true)[0];
        check(r.startsWith("HTTP/1.1 200") && r.contains("attachment") && r.contains("hello 局域网"), "download bytes");
        check(r.contains("text/plain"), "download content type");

        byte[] txt = "这是从电脑发来的文字\n第二行".getBytes(StandardCharsets.UTF_8);
        r = http(port, "POST", base + "text", txt, true)[0];
        check(r.startsWith("HTTP/1.1 200") && r.contains("\"ok\":true"), "text post ok");
        File[] clips = dir.listFiles((d, n) -> n.startsWith("clip-") && n.endsWith(".txt"));
        check(clips != null && clips.length == 1, "clip file created");
        if (clips != null && clips.length == 1) {
            String content = new String(Files.readAllBytes(clips[0].toPath()), StandardCharsets.UTF_8);
            check(content.equals("这是从电脑发来的文字\n第二行"), "clip content intact");
        }
        synchronized (events) {
            check(events.size() == 2 && events.get(1).contains("收到文字"), "text event");
        }

        r = http(port, "GET", base + "file?name=..%2F..%2Fetc%2Fpasswd", null, true)[0];
        check(r.startsWith("HTTP/1.1 404"), "traversal download 404");
        r = http(port, "PUT", base + "upload?name=..%2Fevil.txt", up, true)[0];
        check(r.startsWith("HTTP/1.1 200"), "traversal upload gets sanitized name");
        check(new File(dir, "evil.txt").isFile() && !new File(dir.getParentFile(), "evil.txt").exists(), "sanitized stays in dir");

        r = http(port, "PUT", base + "upload?name=x.txt", up, false)[0];
        check(r.startsWith("HTTP/1.1 411"), "missing content-length 411");
        r = http(port, "POST", base + "text", new byte[0], true)[0];
        check(r.startsWith("HTTP/1.1 400"), "empty text 400");
        r = http(port, "GET", base + "unknown", null, true)[0];
        check(r.startsWith("HTTP/1.1 404"), "unknown api 404");

        server.stop();
        check(!server.isRunning(), "stopped");

        System.out.println("TestLanServer: " + pass + "/" + (pass + fail) + (fail == 0 ? " PASS" : " FAIL"));
        if (fail > 0) System.exit(1);
    }
}
