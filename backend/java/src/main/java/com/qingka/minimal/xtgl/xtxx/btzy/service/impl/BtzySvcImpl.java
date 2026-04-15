package com.qingka.minimal.xtgl.xtxx.btzy.service.impl;

import com.qingka.minimal.xtgl.xtxx.btzy.exception.BtzyBizEx;
import com.qingka.minimal.xtgl.xtxx.btzy.service.BtzySvc;
import com.sun.management.OperatingSystemMXBean;
import com.sun.management.UnixOperatingSystemMXBean;
import com.zaxxer.hikari.HikariDataSource;
import com.zaxxer.hikari.HikariPoolMXBean;
import java.io.File;
import java.lang.management.ManagementFactory;
import java.lang.management.ThreadMXBean;
import java.lang.reflect.Method;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Collections;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.sql.DataSource;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service("xtglXtxxBtzySvc")
public class BtzySvcImpl implements BtzySvc {
  private static final Pattern IPV4_PATTERN = Pattern.compile("^(?:\\d{1,3}\\.){3}\\d{1,3}$");
  private static final Pattern DEV_PATTERN = Pattern.compile("\\bdev\\s+([a-zA-Z0-9_.:-]+)");
  private static final Pattern SRC_PATTERN = Pattern.compile("\\bsrc\\s+((?:\\d{1,3}\\.){3}\\d{1,3})");
  private static final Pattern NGINX_PATTERN = Pattern.compile("nginx/([0-9.]+)", Pattern.CASE_INSENSITIVE);

  private static final long PUBLIC_IP_CACHE_MS = 10 * 60 * 1000L;
  private static final long NGINX_CACHE_MS = 10 * 60 * 1000L;
  private static final long STATS_CACHE_MS = 700L;

  private static final List<String> PUBLIC_IP_URLS = List.of(
    "https://api.ipify.org",
    "https://ipv4.icanhazip.com",
    "https://ifconfig.me/ip"
  );

  private final JdbcTemplate jdbcTemplate;
  private final DataSource dataSource;
  private final ObjectProvider<StringRedisTemplate> redisTemplateProvider;
  private final OperatingSystemMXBean osBean;
  private final ThreadMXBean threadMXBean;
  private final HttpClient httpClient;

  private final AtomicReference<RuntimeSample> runtimeSampleRef = new AtomicReference<>();
  private final AtomicReference<CachedStats> statsCacheRef = new AtomicReference<>();
  private final AtomicReference<CachedText> publicIpCacheRef = new AtomicReference<>();
  private final AtomicReference<CachedText> nginxVersionCacheRef = new AtomicReference<>();

  public BtzySvcImpl(
    JdbcTemplate jdbcTemplate,
    DataSource dataSource,
    ObjectProvider<StringRedisTemplate> redisTemplateProvider
  ) {
    this.jdbcTemplate = jdbcTemplate;
    this.dataSource = dataSource;
    this.redisTemplateProvider = redisTemplateProvider;
    this.osBean = ManagementFactory.getPlatformMXBean(OperatingSystemMXBean.class);
    this.threadMXBean = ManagementFactory.getThreadMXBean();
    this.httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();
  }

  @Override
  public Map<String, Object> stats(Integer uid, String clientIp) {
    ensureAdmin(uid);
    long now = System.currentTimeMillis();
    CachedStats cached = statsCacheRef.get();
    if (cached != null && now < cached.expireAtMs()) {
      return withClientIp(cached.payload(), clientIp);
    }

    CpuLoadMetrics cpuLoad = readCpuLoad();
    MemoryMetrics memory = readMemory();
    DiskMetrics disk = readDisk();
    NetworkMetrics network = readNetwork();
    RuntimeSample previous = runtimeSampleRef.get();

    double cpuPercent = cpuLoad.cpuPercent();
    if (cpuPercent < 0 && previous != null && cpuLoad.cpuTotal() > 0 && previous.cpuTotal() > 0) {
      long totalDelta = cpuLoad.cpuTotal() - previous.cpuTotal();
      long idleDelta = cpuLoad.cpuIdle() - previous.cpuIdle();
      if (totalDelta > 0) {
        cpuPercent = clampPercent((1D - ((double) idleDelta / (double) totalDelta)) * 100D);
      }
    }
    if (cpuPercent < 0) {
      cpuPercent = 0D;
    }

    double rxSpeed = 0D;
    double txSpeed = 0D;
    if (previous != null) {
      long dtMs = now - previous.timestampMs();
      if (dtMs > 200) {
        long rxDelta = network.rxTotal() - previous.rxTotal();
        long txDelta = network.txTotal() - previous.txTotal();
        rxSpeed = rxDelta > 0 ? ((double) rxDelta * 1000D / (double) dtMs) : 0D;
        txSpeed = txDelta > 0 ? ((double) txDelta * 1000D / (double) dtMs) : 0D;
      }
    }

    runtimeSampleRef.set(
      new RuntimeSample(now, network.rxTotal(), network.txTotal(), cpuLoad.cpuTotal(), cpuLoad.cpuIdle())
    );

    Map<String, Object> mysql = readMysqlMetrics();
    String mysqlVersion = readMysqlVersion();

    Map<String, Object> redis = readRedisMetrics();
    String redisVersion = text(redis.get("version"));
    boolean redisConnected = Boolean.TRUE.equals(redis.get("connected"));

    Map<String, Object> app = readAppMetrics(memory.totalBytes());

    String publicIp = readPublicIpCached();
    String routeSrc = readRouteSourceIpv4();
    String localIp = readLocalIpv4();
    if (!hasText(publicIp)) {
      publicIp = hasText(routeSrc) ? routeSrc : localIp;
    }

    Map<String, Object> result = new LinkedHashMap<>();
    result.put("cpu", round(cpuPercent));
    result.put(
      "load",
      Map.of(
        "load1",
        round(cpuLoad.load1()),
        "load5",
        round(cpuLoad.load5()),
        "load15",
        round(cpuLoad.load15()),
        "cores",
        cpuLoad.cores()
      )
    );
    double fz = cpuLoad.cores() > 0 ? clampPercent((cpuLoad.load1() / (double) cpuLoad.cores()) * 100D) : 0D;
    result.put("fz", round(fz));

    result.put(
      "mem",
      Map.of(
        "total",
        memory.totalBytes(),
        "used",
        memory.usedBytes(),
        "avail",
        memory.availBytes(),
        "percent",
        round(memory.percent())
      )
    );

    result.put(
      "disk",
      Map.of(
        "total",
        disk.totalBytes(),
        "used",
        disk.usedBytes(),
        "free",
        disk.freeBytes(),
        "percent",
        round(disk.percent())
      )
    );

    Map<String, Object> net = new LinkedHashMap<>();
    net.put("iface", network.iface());
    net.put("rx_total", network.rxTotal());
    net.put("tx_total", network.txTotal());
    net.put("rx_speed", rxSpeed);
    net.put("tx_speed", txSpeed);
    net.put("established", network.established());
    net.put("listening", network.listening());
    result.put("net", net);

    result.put("mysql", mysql);
    result.put("redis", redis);
    result.put("app", app);

    Map<String, Object> sys = new LinkedHashMap<>();
    sys.put("cpu_model", readCpuModel());
    sys.put("kernel", System.getProperty("os.version", "未知"));
    sys.put("os", System.getProperty("os.name", "未知"));
    sys.put("arch", System.getProperty("os.arch", "未知"));
    sys.put("java_version", System.getProperty("java.version", "未知"));
    sys.put("mysql_version", mysqlVersion);
    sys.put("redis_version", redisConnected ? (hasText(redisVersion) ? redisVersion : "未知") : "未连接/未安装");
    sys.put("nginx_version", readNginxVersionCached());
    sys.put("mem_total", formatGb(memory.totalBytes()));
    sys.put("hostname", readHostname());
    sys.put("uptime", readSystemUptimeText());
    result.put("sys", sys);

    Map<String, Object> ip = new LinkedHashMap<>();
    ip.put("public", publicIp);
    ip.put("client", "");
    ip.put("route_src", routeSrc);
    ip.put("local", localIp);
    result.put("ip", ip);

    result.put("ts", now / 1000L);
    statsCacheRef.set(new CachedStats(result, now + STATS_CACHE_MS));
    return withClientIp(result, clientIp);
  }

  private Map<String, Object> withClientIp(Map<String, Object> source, String clientIp) {
    Map<String, Object> out = new LinkedHashMap<>(source);
    Map<String, Object> ip = new LinkedHashMap<>();
    Object sourceIp = source.get("ip");
    if (sourceIp instanceof Map<?, ?> sourceIpMap) {
      sourceIpMap.forEach((key, value) -> ip.put(String.valueOf(key), value));
    } else {
      ip.put("public", "");
      ip.put("route_src", "");
      ip.put("local", "");
    }
    ip.put("client", hasText(clientIp) ? clientIp : "");
    out.put("ip", ip);
    return out;
  }

  private void ensureAdmin(Integer uid) {
    if (uid == null || uid <= 0) {
      throw new BtzyBizEx(401, "Unauthorized");
    }
    Long matched =
      jdbcTemplate.queryForObject(
        """
        SELECT COUNT(*)
        FROM qingka_wangke_user_role ur
        INNER JOIN qingka_wangke_role r ON r.id = ur.role_id
        WHERE ur.uid = ?
          AND r.status = 1
          AND r.enabled = 1
          AND UPPER(TRIM(IFNULL(r.role_key, ''))) IN ('R_SUPER', 'SUPER')
        """,
        Long.class,
        uid
      );
    if (matched == null || matched <= 0L) {
      throw new BtzyBizEx(403, "No permission");
    }
  }

  private CpuLoadMetrics readCpuLoad() {
    int cores = osBean == null ? Runtime.getRuntime().availableProcessors() : osBean.getAvailableProcessors();
    double cpuPercent = -1D;
    if (osBean != null) {
      double cpuLoad = osBean.getCpuLoad();
      if (cpuLoad >= 0) {
        cpuPercent = clampPercent(cpuLoad * 100D);
      }
    }

    double load1 = 0D;
    double load5 = 0D;
    double load15 = 0D;
    if (isLinux()) {
      String loadAvg = readFile("/proc/loadavg");
      if (hasText(loadAvg)) {
        String[] parts = loadAvg.trim().split("\\s+");
        load1 = toDouble(parts.length > 0 ? parts[0] : "0");
        load5 = toDouble(parts.length > 1 ? parts[1] : "0");
        load15 = toDouble(parts.length > 2 ? parts[2] : "0");
      }
    }
    if (load1 <= 0D && osBean != null && osBean.getSystemLoadAverage() >= 0D) {
      load1 = osBean.getSystemLoadAverage();
    }

    CpuTicks ticks = readCpuTicks();
    return new CpuLoadMetrics(cpuPercent, load1, load5, load15, Math.max(1, cores), ticks.total(), ticks.idle());
  }

  private CpuTicks readCpuTicks() {
    if (!isLinux()) {
      return new CpuTicks(0L, 0L);
    }
    String stat = readFile("/proc/stat");
    if (!hasText(stat)) {
      return new CpuTicks(0L, 0L);
    }
    String first = stat.lines().findFirst().orElse("");
    String[] parts = first.trim().split("\\s+");
    if (parts.length < 5 || !"cpu".equals(parts[0])) {
      return new CpuTicks(0L, 0L);
    }
    long user = toLong(parts[1]);
    long nice = toLong(parts[2]);
    long system = toLong(parts[3]);
    long idle = toLong(parts[4]);
    long iowait = toLong(parts.length > 5 ? parts[5] : "0");
    long irq = toLong(parts.length > 6 ? parts[6] : "0");
    long softIrq = toLong(parts.length > 7 ? parts[7] : "0");
    long steal = toLong(parts.length > 8 ? parts[8] : "0");
    long idleAll = idle + iowait;
    long nonIdle = user + nice + system + irq + softIrq + steal;
    return new CpuTicks(idleAll + nonIdle, idleAll);
  }

  private MemoryMetrics readMemory() {
    if (osBean == null) {
      return new MemoryMetrics(0L, 0L, 0L, 0D);
    }
    long total = Math.max(0L, osBean.getTotalMemorySize());
    long free = Math.max(0L, osBean.getFreeMemorySize());
    long used = Math.max(0L, total - free);
    double percent = total > 0 ? clampPercent((double) used * 100D / (double) total) : 0D;
    return new MemoryMetrics(total, used, free, percent);
  }

  private DiskMetrics readDisk() {
    File[] roots = File.listRoots();
    if (roots == null || roots.length == 0) {
      return new DiskMetrics(0L, 0L, 0L, 0D);
    }
    File root = roots[0];
    long total = Math.max(0L, root.getTotalSpace());
    long free = Math.max(0L, root.getUsableSpace());
    long used = Math.max(0L, total - free);
    double percent = total > 0 ? clampPercent((double) used * 100D / (double) total) : 0D;
    return new DiskMetrics(total, used, free, percent);
  }

  private NetworkMetrics readNetwork() {
    String iface = readMainIface();
    NetBytes bytes = readNetBytes(iface);
    long established = readConnectionCount(true);
    long listening = readConnectionCount(false);
    return new NetworkMetrics(iface, bytes.rx(), bytes.tx(), established, listening);
  }

  private String readMainIface() {
    if (isLinux()) {
      String route = runShell("ip route get 1.1.1.1 2>/dev/null", 1200);
      Matcher matcher = DEV_PATTERN.matcher(route);
      if (matcher.find()) {
        return matcher.group(1);
      }
    }

    try {
      Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
      if (interfaces == null) {
        return "lo";
      }
      for (NetworkInterface ni : Collections.list(interfaces)) {
        if (ni == null || !ni.isUp() || ni.isLoopback()) {
          continue;
        }
        return ni.getName();
      }
    } catch (Exception ignore) {
      // ignore
    }
    return "lo";
  }

  private NetBytes readNetBytes(String iface) {
    if (isLinux()) {
      String netDev = readFile("/proc/net/dev");
      if (hasText(netDev)) {
        for (String line : netDev.split("\\R")) {
          if (!line.contains(":")) {
            continue;
          }
          String[] parts = line.split(":", 2);
          if (parts.length < 2) {
            continue;
          }
          String currentIface = parts[0].trim();
          if (!currentIface.equals(iface)) {
            continue;
          }
          String[] cols = parts[1].trim().split("\\s+");
          long rx = cols.length > 0 ? toLong(cols[0]) : 0L;
          long tx = cols.length > 8 ? toLong(cols[8]) : 0L;
          return new NetBytes(Math.max(0L, rx), Math.max(0L, tx));
        }
      }
    }
    return new NetBytes(0L, 0L);
  }

  private long readConnectionCount(boolean established) {
    String target = established ? "ESTABLISHED" : "LISTEN";
    if (isLinux()) {
      String cmd = established
        ? "ss -Htan state established 2>/dev/null | wc -l"
        : "ss -Htan state listen 2>/dev/null | wc -l";
      long count = toLong(runShell(cmd, 1200).trim());
      if (count > 0) {
        return count;
      }
    }

    String netstat = runShell("netstat -an", 2000);
    if (!hasText(netstat)) {
      return 0L;
    }
    long count = 0L;
    for (String line : netstat.split("\\R")) {
      String upper = line.toUpperCase(Locale.ROOT);
      if (upper.contains(target)) {
        count++;
      }
    }
    return count;
  }

  private Map<String, Object> readMysqlMetrics() {
    Map<String, Object> out = new LinkedHashMap<>();
    out.put("healthy", false);
    out.put("pool", 0);
    out.put("idle", 0);
    out.put("used", 0);
    out.put("overflow", 0);
    out.put("threads_running", 0);
    out.put("threads_connected", 0);
    out.put("aborted_connects", 0);
    out.put("note", "展示为应用连接池 + MySQL全局连接指标");

    try {
      Integer one = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
      out.put("healthy", one != null && one == 1);
    } catch (Exception ignore) {
      out.put("healthy", false);
    }

    HikariDataSource hikari = unwrapHikari(dataSource);
    if (hikari != null) {
      int pool = Math.max(0, hikari.getMaximumPoolSize());
      int idle = 0;
      int used = 0;
      HikariPoolMXBean poolBean = hikari.getHikariPoolMXBean();
      if (poolBean != null) {
        idle = Math.max(0, poolBean.getIdleConnections());
        used = Math.max(0, poolBean.getActiveConnections());
      }
      int overflow = Math.max(0, used + idle - pool);
      out.put("pool", pool);
      out.put("idle", idle);
      out.put("used", used);
      out.put("overflow", overflow);
    }

    try {
      List<Map<String, Object>> rows = jdbcTemplate.queryForList(
        "SHOW GLOBAL STATUS WHERE Variable_name IN ('Threads_running','Threads_connected','Aborted_connects')"
      );
      long running = 0;
      long connected = 0;
      long aborted = 0;
      for (Map<String, Object> row : rows) {
        String name = text(row.get("Variable_name"));
        long value = toLong(row.get("Value"));
        if ("Threads_running".equalsIgnoreCase(name)) {
          running = value;
        } else if ("Threads_connected".equalsIgnoreCase(name)) {
          connected = value;
        } else if ("Aborted_connects".equalsIgnoreCase(name)) {
          aborted = value;
        }
      }
      out.put("threads_running", running);
      out.put("threads_connected", connected);
      out.put("aborted_connects", aborted);
    } catch (Exception ignore) {
      // ignore
    }

    return out;
  }

  private String readMysqlVersion() {
    try {
      String version = jdbcTemplate.queryForObject("SELECT VERSION()", String.class);
      return hasText(version) ? version : "未知";
    } catch (Exception ignore) {
      return "未知";
    }
  }

  private Map<String, Object> readRedisMetrics() {
    Map<String, Object> out = new LinkedHashMap<>();
    out.put("connected", false);
    out.put("keys", 0L);
    out.put("used_memory", 0L);
    out.put("hit_rate", 0D);
    out.put("clients", 0L);
    out.put("version", "");

    StringRedisTemplate redisTemplate = redisTemplateProvider.getIfAvailable();
    if (redisTemplate == null) {
      return out;
    }

    try {
      String pong = redisTemplate.execute((RedisCallback<String>) RedisConnection::ping);
      if (!"PONG".equalsIgnoreCase(text(pong))) {
        return out;
      }

      Long keys = redisTemplate.execute((RedisCallback<Long>) connection -> {
        if (connection == null || connection.serverCommands() == null) {
          return 0L;
        }
        return connection.serverCommands().dbSize();
      });
      Properties info = redisTemplate.execute((RedisCallback<Properties>) this::readRedisInfoProperties);

      long usedMemory = toLong(info.getProperty("used_memory"));
      long clients = toLong(info.getProperty("connected_clients"));
      long hits = toLong(info.getProperty("keyspace_hits"));
      long misses = toLong(info.getProperty("keyspace_misses"));
      double hitRate = (hits + misses) > 0 ? clampPercent(((double) hits * 100D) / (double) (hits + misses)) : 0D;

      out.put("connected", true);
      out.put("keys", keys == null ? 0L : Math.max(0L, keys));
      out.put("used_memory", Math.max(0L, usedMemory));
      out.put("hit_rate", round(hitRate));
      out.put("clients", Math.max(0L, clients));
      out.put("version", text(info.getProperty("redis_version")));
      return out;
    } catch (DataAccessException ex) {
      return out;
    }
  }

  private Properties readRedisInfoProperties(RedisConnection connection) {
    if (connection == null) {
      return new Properties();
    }
    try {
      Method infoNoArg = RedisConnection.class.getMethod("info");
      Object val = infoNoArg.invoke(connection);
      if (val instanceof Properties props) {
        return props;
      }
    } catch (Exception ignore) {
      // ignore
    }
    try {
      Method infoSection = RedisConnection.class.getMethod("info", String.class);
      Object val = infoSection.invoke(connection, "all");
      if (val instanceof Properties props) {
        return props;
      }
    } catch (Exception ignore) {
      // ignore
    }
    return new Properties();
  }

  private Map<String, Object> readAppMetrics(long totalMemoryBytes) {
    Map<String, Object> out = new LinkedHashMap<>();
    long pid = ProcessHandle.current().pid();
    out.put("pid", pid);
    out.put("threads", threadMXBean.getThreadCount());
    out.put("connections", null);

    Long files = null;
    if (osBean instanceof UnixOperatingSystemMXBean unixBean) {
      files = unixBean.getOpenFileDescriptorCount();
    }
    out.put("files", files);

    Runtime rt = Runtime.getRuntime();
    long jvmUsed = rt.totalMemory() - rt.freeMemory();
    double memPercent = totalMemoryBytes > 0
      ? clampPercent(((double) jvmUsed * 100D) / (double) totalMemoryBytes)
      : 0D;
    out.put("mem_percent", round(memPercent));
    return out;
  }

  private String readCpuModel() {
    if (isLinux()) {
      String cpuInfo = readFile("/proc/cpuinfo");
      if (hasText(cpuInfo)) {
        for (String line : cpuInfo.split("\\R")) {
          String lower = line.toLowerCase(Locale.ROOT);
          if (lower.startsWith("model name")) {
            int idx = line.indexOf(':');
            if (idx >= 0 && idx + 1 < line.length()) {
              return line.substring(idx + 1).trim();
            }
          }
        }
      }
    }
    if (isWindows()) {
      String out = runShell(
        "powershell -NoProfile -Command \"(Get-CimInstance Win32_Processor | Select-Object -First 1 -ExpandProperty Name)\"",
        2200
      );
      String first = firstMeaningfulLine(out);
      if (hasText(first) && !containsCommandNotFound(first)) {
        return first;
      }
    }
    return System.getProperty("os.arch", "未知");
  }

  private String readNginxVersionCached() {
    long now = System.currentTimeMillis();
    CachedText cached = nginxVersionCacheRef.get();
    if (cached != null && now < cached.expireAtMs() && hasText(cached.value())) {
      return cached.value();
    }
    String output = runShell("nginx -v 2>&1", 1200);
    String version = isWindows() ? "未安装" : "未知";
    Matcher matcher = NGINX_PATTERN.matcher(output);
    if (matcher.find()) {
      version = matcher.group(1);
    }
    nginxVersionCacheRef.set(new CachedText(version, now + NGINX_CACHE_MS));
    return version;
  }

  private String readPublicIpCached() {
    long now = System.currentTimeMillis();
    CachedText cache = publicIpCacheRef.get();
    if (cache != null && now < cache.expireAtMs() && hasText(cache.value())) {
      return cache.value();
    }
    String ip = "";
    for (String url : PUBLIC_IP_URLS) {
      String text = httpGet(url, Duration.ofMillis(1500)).trim();
      if (isIpv4(text)) {
        ip = text;
        break;
      }
    }
    if (hasText(ip)) {
      publicIpCacheRef.set(new CachedText(ip, now + PUBLIC_IP_CACHE_MS));
    }
    return ip;
  }

  private String httpGet(String url, Duration timeout) {
    try {
      HttpRequest req = HttpRequest.newBuilder()
        .uri(URI.create(url))
        .timeout(timeout)
        .header("User-Agent", "btzy-monitor")
        .GET()
        .build();
      HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
      return resp.statusCode() >= 200 && resp.statusCode() < 300 ? text(resp.body()) : "";
    } catch (Exception ignore) {
      return "";
    }
  }

  private String readRouteSourceIpv4() {
    if (!isLinux()) {
      return "";
    }
    String route = runShell("ip -4 route get 1.1.1.1 2>/dev/null", 1200);
    Matcher matcher = SRC_PATTERN.matcher(route);
    if (matcher.find()) {
      return matcher.group(1);
    }
    return "";
  }

  private String readLocalIpv4() {
    try {
      Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
      if (interfaces == null) {
        return "";
      }
      for (NetworkInterface ni : Collections.list(interfaces)) {
        if (ni == null || !ni.isUp() || ni.isLoopback() || ni.isVirtual()) {
          continue;
        }
        for (InetAddress addr : Collections.list(ni.getInetAddresses())) {
          if (addr instanceof Inet4Address ipv4 && !ipv4.isLoopbackAddress()) {
            return ipv4.getHostAddress();
          }
        }
      }
    } catch (Exception ignore) {
      // ignore
    }
    return "";
  }

  private String readHostname() {
    try {
      String name = InetAddress.getLocalHost().getHostName();
      return hasText(name) ? name : "未知";
    } catch (Exception ignore) {
      return "未知";
    }
  }

  private String readSystemUptimeText() {
    if (isLinux()) {
      String uptime = readFile("/proc/uptime");
      if (hasText(uptime)) {
        String[] parts = uptime.trim().split("\\s+");
        if (parts.length > 0) {
          long sec = (long) toDouble(parts[0]);
          return formatDuration(sec);
        }
      }
    }
    long ms = ManagementFactory.getRuntimeMXBean().getUptime();
    return formatDuration(ms / 1000L);
  }

  private String formatDuration(long totalSec) {
    if (totalSec < 0) {
      totalSec = 0;
    }
    long days = totalSec / 86400L;
    long hours = (totalSec % 86400L) / 3600L;
    long minutes = (totalSec % 3600L) / 60L;
    return days + "天 " + hours + "小时 " + minutes + "分钟";
  }

  private String formatGb(long bytes) {
    if (bytes <= 0) {
      return "0G";
    }
    return String.format(Locale.ROOT, "%.2fG", bytes / 1024D / 1024D / 1024D);
  }

  private String runShell(String cmd, long timeoutMs) {
    if (!hasText(cmd)) {
      return "";
    }
    Process process = null;
    try {
      ProcessBuilder pb = isWindows()
        ? new ProcessBuilder("cmd", "/c", cmd)
        : new ProcessBuilder("sh", "-c", cmd);
      pb.redirectErrorStream(true);
      process = pb.start();
      boolean done = process.waitFor(timeoutMs, TimeUnit.MILLISECONDS);
      if (!done) {
        process.destroyForcibly();
        return "";
      }
      byte[] out = process.getInputStream().readAllBytes();
      Charset cs = isWindows() ? Charset.defaultCharset() : StandardCharsets.UTF_8;
      return new String(out, cs).trim();
    } catch (Exception ignore) {
      return "";
    } finally {
      if (process != null) {
        process.destroy();
      }
    }
  }

  private String readFile(String path) {
    try {
      return java.nio.file.Files.readString(java.nio.file.Path.of(path), StandardCharsets.UTF_8);
    } catch (Exception ignore) {
      return "";
    }
  }

  private boolean isLinux() {
    String os = System.getProperty("os.name", "");
    return os.toLowerCase(Locale.ROOT).contains("linux");
  }

  private boolean isWindows() {
    String os = System.getProperty("os.name", "");
    return os.toLowerCase(Locale.ROOT).contains("windows");
  }

  private boolean containsCommandNotFound(String text) {
    if (!hasText(text)) {
      return false;
    }
    String lower = text.toLowerCase(Locale.ROOT);
    return lower.contains("not recognized as an internal or external command")
      || lower.contains("不是内部或外部命令")
      || lower.contains("could not be found")
      || lower.contains("无法将");
  }

  private String firstMeaningfulLine(String text) {
    if (!hasText(text)) {
      return "";
    }
    for (String line : text.split("\\R")) {
      String x = line == null ? "" : line.trim();
      if (!hasText(x)) {
        continue;
      }
      if ("name".equalsIgnoreCase(x)) {
        continue;
      }
      return x;
    }
    return "";
  }

  private HikariDataSource unwrapHikari(DataSource source) {
    if (source == null) {
      return null;
    }
    if (source instanceof HikariDataSource hikari) {
      return hikari;
    }
    try {
      return source.unwrap(HikariDataSource.class);
    } catch (Exception ignore) {
      return null;
    }
  }

  private boolean hasText(String text) {
    return text != null && !text.trim().isEmpty();
  }

  private String text(Object value) {
    return value == null ? "" : String.valueOf(value).trim();
  }

  private long toLong(Object value) {
    if (value == null) {
      return 0L;
    }
    if (value instanceof Number num) {
      return num.longValue();
    }
    try {
      String text = String.valueOf(value).trim();
      if (text.isEmpty()) {
        return 0L;
      }
      return Long.parseLong(text);
    } catch (Exception ignore) {
      return 0L;
    }
  }

  private double toDouble(Object value) {
    if (value == null) {
      return 0D;
    }
    if (value instanceof Number num) {
      return num.doubleValue();
    }
    try {
      String text = String.valueOf(value).trim();
      if (text.isEmpty()) {
        return 0D;
      }
      return Double.parseDouble(text);
    } catch (Exception ignore) {
      return 0D;
    }
  }

  private boolean isIpv4(String text) {
    if (!hasText(text)) {
      return false;
    }
    String trimmed = text.trim();
    if (!IPV4_PATTERN.matcher(trimmed).matches()) {
      return false;
    }
    String[] parts = trimmed.split("\\.");
    for (String part : parts) {
      int n = (int) toLong(part);
      if (n < 0 || n > 255) {
        return false;
      }
    }
    return true;
  }

  private double clampPercent(double value) {
    if (Double.isNaN(value) || Double.isInfinite(value)) {
      return 0D;
    }
    if (value < 0D) {
      return 0D;
    }
    return Math.min(100D, value);
  }

  private double round(double value) {
    return Math.round(value * 1000D) / 1000D;
  }

  private record CpuLoadMetrics(
    double cpuPercent,
    double load1,
    double load5,
    double load15,
    int cores,
    long cpuTotal,
    long cpuIdle
  ) {}

  private record CpuTicks(long total, long idle) {}

  private record MemoryMetrics(long totalBytes, long usedBytes, long availBytes, double percent) {}

  private record DiskMetrics(long totalBytes, long usedBytes, long freeBytes, double percent) {}

  private record NetBytes(long rx, long tx) {}

  private record NetworkMetrics(String iface, long rxTotal, long txTotal, long established, long listening) {}

  private record RuntimeSample(long timestampMs, long rxTotal, long txTotal, long cpuTotal, long cpuIdle) {}

  private record CachedStats(Map<String, Object> payload, long expireAtMs) {}

  private record CachedText(String value, long expireAtMs) {}
}
