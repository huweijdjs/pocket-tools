package com.pocketlab.lanflash;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** 极简局域网 HTTP 服务：只识别 /t/<token>/ 前缀，支持网页、上传、发文字、列表与下载。 */
public class LanFlashServer {
    public interface Listener {
        void onEvent(String message);
    }

    private static final long MAX_UPLOAD = 4L * 1024L * 1024L * 1024L;
    private static final int MAX_TEXT = 2 * 1024 * 1024;

    private final File saveDir;
    private final String token;
    private final Listener listener;
    private volatile ServerSocket server;
    private volatile boolean running = false;
    private Thread acceptThread;

    public LanFlashServer(File saveDir, String token, Listener listener) {
        this.saveDir = saveDir;
        this.token = token;
        this.listener = listener;
        if (!saveDir.exists()) saveDir.mkdirs();
    }

    public void start() throws IOException {
        ServerSocket ss = new ServerSocket(0);
        server = ss;
        running = true;
        acceptThread = new Thread(new Runnable() {
            @Override
            public void run() {
                acceptLoop();
            }
        }, "lanflash-accept");
        acceptThread.setDaemon(true);
        acceptThread.start();
    }

    public boolean isRunning() {
        return running;
    }

    public int getPort() {
        ServerSocket ss = server;
        return ss == null ? -1 : ss.getLocalPort();
    }

    public String urlFor(String ip) {
        return "http://" + ip + ":" + getPort() + "/t/" + token + "/";
    }

    public void stop() {
        running = false;
        ServerSocket ss = server;
        if (ss != null) {
            try {
                ss.close();
            } catch (IOException ignored) {
            }
        }
        server = null;
    }

    private void acceptLoop() {
        while (running) {
            try {
                final ServerSocket srv = server;
                if (srv == null) break;
                final Socket s = srv.accept();
                Thread t = new Thread(new Runnable() {
                    @Override
                    public void run() {
                        handle(s);
                    }
                }, "lanflash-conn");
                t.setDaemon(true);
                t.start();
            } catch (IOException e) {
                if (running) {
                    // 单个连接阻塞或关闭不会终止服务，继续等待下一个连接
                    continue;
                }
                break;
            } catch (Exception e) {
                break;
            }
        }
    }

    private void handle(Socket sock) {
        try {
            sock.setSoTimeout(30000);
            InputStream in = sock.getInputStream();
            OutputStream out = sock.getOutputStream();
            String reqLine = readLine(in);
            if (reqLine == null) return;
            String[] rl = LanProtocol.parseRequestLine(reqLine);
            if (rl == null) {
                respond(out, 400, "text/plain; charset=utf-8", "bad request".getBytes(StandardCharsets.UTF_8));
                return;
            }
            String method = rl[0];
            String target = rl[1];
            Map<String, String> headers = new HashMap<>();
            String line;
            while ((line = readLine(in)) != null && !line.isEmpty()) {
                int c = line.indexOf(':');
                if (c > 0) headers.put(line.substring(0, c).trim().toLowerCase(Locale.ROOT), line.substring(c + 1).trim());
            }
            String path = LanProtocol.pathOnly(target);
            String prefix = "/t/" + token;
            if (!path.equals(prefix) && !path.startsWith(prefix + "/")) {
                respond(out, 403, "text/plain; charset=utf-8", "403 forbidden：地址里需要正确的访问令牌".getBytes(StandardCharsets.UTF_8));
                return;
            }
            String sub = path.length() > prefix.length() ? path.substring(prefix.length() + 1) : "";

            if ("GET".equals(method) && (sub.isEmpty() || "index.html".equals(sub))) {
                byte[] page = WebPage.html().getBytes(StandardCharsets.UTF_8);
                respond(out, 200, "text/html; charset=utf-8", page);
            } else if ("GET".equals(method) && "list".equals(sub)) {
                handleList(out);
            } else if ("PUT".equals(method) && "upload".equals(sub)) {
                handleUpload(target, headers, in, out);
            } else if ("POST".equals(method) && "text".equals(sub)) {
                handleText(headers, in, out);
            } else if ("GET".equals(method) && "file".equals(sub)) {
                handleDownload(target, out);
            } else {
                respondJson(out, 404, false, "未知接口");
            }
        } catch (Exception e) {
            // 连接异常直接关闭
        } finally {
            try {
                sock.close();
            } catch (IOException ignored) {
            }
        }
    }

    private void handleList(OutputStream out) throws IOException {
        File[] files = saveDir.listFiles();
        StringBuilder sb = new StringBuilder("{\"ok\":true,\"files\":[");
        if (files != null) {
            Arrays.sort(files, new Comparator<File>() {
                @Override
                public int compare(File a, File b) {
                    return Long.compare(a.lastModified(), b.lastModified());
                }
            });
            boolean first = true;
            for (File f : files) {
                if (!f.isFile() || f.getName().endsWith(".part")) continue;
                if (!first) sb.append(',');
                first = false;
                sb.append("{\"name\":\"").append(LanProtocol.escapeJson(f.getName()))
                        .append("\",\"size\":").append(f.length()).append('}');
            }
        }
        sb.append("]}");
        respond(out, 200, "application/json; charset=utf-8", sb.toString().getBytes(StandardCharsets.UTF_8));
    }

    private void handleUpload(String target, Map<String, String> headers, InputStream in, OutputStream out) throws IOException {
        String rawName = LanProtocol.queryParam(target, "name");
        String name = LanProtocol.sanitizeFileName(rawName);
        long len;
        try {
            len = Long.parseLong(headers.getOrDefault("content-length", "-1"));
        } catch (NumberFormatException e) {
            len = -1;
        }
        if (len < 0) {
            respondJson(out, 411, false, "缺少 Content-Length");
            return;
        }
        if (len > MAX_UPLOAD) {
            respondJson(out, 413, false, "文件超过 4GB 上限");
            return;
        }
        if ("100-continue".equalsIgnoreCase(headers.get("expect"))) {
            out.write("HTTP/1.1 100 Continue\r\n\r\n".getBytes(StandardCharsets.US_ASCII));
            out.flush();
        }
        File dest = safeChild(name);
        if (dest == null) {
            respondJson(out, 400, false, "文件名不合法");
            return;
        }
        File part = new File(saveDir, name + ".part");
        byte[] buf = new byte[64 * 1024];
        long left = len;
        boolean ok = true;
        try (FileOutputStream fos = new FileOutputStream(part)) {
            while (left > 0) {
                int r = in.read(buf, 0, (int) Math.min(buf.length, left));
                if (r < 0) {
                    ok = false;
                    break;
                }
                fos.write(buf, 0, r);
                left -= r;
            }
        } catch (IOException e) {
            ok = false;
        }
        if (!ok) {
            part.delete();
            respondJson(out, 400, false, "上传中断");
            return;
        }
        if (dest.exists()) dest.delete();
        if (!part.renameTo(dest)) {
            part.delete();
            respondJson(out, 500, false, "保存失败");
            return;
        }
        if (listener != null) listener.onEvent("收到文件：" + name + "（" + LanProtocol.formatSize(len) + "）");
        respondJson(out, 200, true, "ok");
    }

    private void handleText(Map<String, String> headers, InputStream in, OutputStream out) throws IOException {
        long len;
        try {
            len = Long.parseLong(headers.getOrDefault("content-length", "-1"));
        } catch (NumberFormatException e) {
            len = -1;
        }
        if (len < 0) {
            respondJson(out, 411, false, "缺少 Content-Length");
            return;
        }
        if (len > MAX_TEXT) {
            respondJson(out, 413, false, "文字超过 2MB 上限");
            return;
        }
        if ("100-continue".equalsIgnoreCase(headers.get("expect"))) {
            out.write("HTTP/1.1 100 Continue\r\n\r\n".getBytes(StandardCharsets.US_ASCII));
            out.flush();
        }
        byte[] data = new byte[(int) len];
        int off = 0;
        while (off < len) {
            int r = in.read(data, off, (int) len - off);
            if (r < 0) break;
            off += r;
        }
        String text = new String(data, 0, off, StandardCharsets.UTF_8);
        if (text.trim().isEmpty()) {
            respondJson(out, 400, false, "文字内容为空");
            return;
        }
        String base = "clip-" + new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(new Date());
        File dest = new File(saveDir, base + ".txt");
        int n = 1;
        while (dest.exists()) {
            dest = new File(saveDir, base + "-" + n + ".txt");
            n++;
        }
        try (FileOutputStream fos = new FileOutputStream(dest)) {
            fos.write(text.getBytes(StandardCharsets.UTF_8));
        }
        String preview = text.replace('\n', ' ').trim();
        if (preview.length() > 40) preview = preview.substring(0, 40) + "…";
        if (listener != null) listener.onEvent("收到文字：" + preview);
        respondJson(out, 200, true, "ok");
    }

    private void handleDownload(String target, OutputStream out) throws IOException {
        String raw = LanProtocol.queryParam(target, "name");
        String name = LanProtocol.sanitizeFileName(raw);
        File f = raw == null ? null : safeChild(name);
        if (f == null || !f.isFile()) {
            respondJson(out, 404, false, "文件不存在");
            return;
        }
        String encoded = URLEncoder.encode(f.getName(), "UTF-8").replace("+", "%20");
        String head = "HTTP/1.1 200 OK\r\n"
                + "Content-Type: " + LanProtocol.mime(f.getName()) + "\r\n"
                + "Content-Length: " + f.length() + "\r\n"
                + "Content-Disposition: attachment; filename*=UTF-8''" + encoded + "\r\n"
                + "Connection: close\r\n\r\n";
        out.write(head.getBytes(StandardCharsets.US_ASCII));
        try (FileInputStream fis = new FileInputStream(f)) {
            byte[] buf = new byte[64 * 1024];
            int r;
            while ((r = fis.read(buf)) > 0) out.write(buf, 0, r);
        }
        out.flush();
    }

    private File safeChild(String name) throws IOException {
        if (name == null || name.isEmpty()) return null;
        String base = saveDir.getCanonicalPath();
        File f = new File(saveDir, name);
        if (!f.getCanonicalPath().startsWith(base + File.separator)) return null;
        return f;
    }

    private static void respondJson(OutputStream out, int code, boolean ok, String msg) throws IOException {
        String body = "{\"ok\":" + ok + ",\"message\":\"" + LanProtocol.escapeJson(msg) + "\"}";
        respond(out, code, "application/json; charset=utf-8", body.getBytes(StandardCharsets.UTF_8));
    }

    private static void respond(OutputStream out, int code, String type, byte[] body) throws IOException {
        String reason;
        switch (code) {
            case 200: reason = "OK"; break;
            case 400: reason = "Bad Request"; break;
            case 403: reason = "Forbidden"; break;
            case 404: reason = "Not Found"; break;
            case 411: reason = "Length Required"; break;
            case 413: reason = "Payload Too Large"; break;
            default: reason = "Error"; break;
        }
        String head = "HTTP/1.1 " + code + " " + reason + "\r\n"
                + "Content-Type: " + type + "\r\n"
                + "Content-Length: " + body.length + "\r\n"
                + "Cache-Control: no-store\r\n"
                + "Connection: close\r\n\r\n";
        out.write(head.getBytes(StandardCharsets.US_ASCII));
        out.write(body);
        out.flush();
    }

    private static String readLine(InputStream in) throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        int b;
        boolean any = false;
        while ((b = in.read()) >= 0) {
            any = true;
            if (b == '\n') break;
            if (b != '\r') {
                bos.write(b);
                if (bos.size() > 8192) break;
            }
        }
        if (!any) return null;
        return new String(bos.toByteArray(), StandardCharsets.UTF_8);
    }
}
