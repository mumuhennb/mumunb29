
package com.qingka.minimal.install.service;

import com.qingka.minimal.common.ApiHttpException;
import com.qingka.minimal.install.dto.InstallExecuteReq;
import com.qingka.minimal.security.PasswordCodec;
import com.qingka.minimal.service.WangkeLogSvc;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.sql.DataSource;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.SpringVersion;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.EncodedResource;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ScriptException;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class InstallSvc {
  private static final String MODE_FULL = "full";
  private static final String MODE_INCREMENTAL = "incremental";
  private static final String DEFAULT_APP_VERSION = "1.2.1";
  private static final String INSTALL_TOKEN_HEADER = "X-Install-Token";
  private static final int INSTALL_TOKEN_EXPIRE_SECONDS = 600;
  private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
  private static final Pattern VERSION_PATTERN = Pattern.compile("(\\d+)(?:\\.(\\d+))?(?:\\.(\\d+))?");
  private static final Pattern CREATE_TABLE_BLOCK = Pattern.compile("(?is)CREATE\\s+TABLE\\s+`([^`]+)`\\s*\\((.*?)\\)\\s*ENGINE\\s*=");
  private static final Pattern CREATE_TABLE_STATEMENT = Pattern.compile("(?is)CREATE\\s+TABLE\\s+`([^`]+)`\\s*\\(.*?\\)\\s*ENGINE\\s*=.*?;");

  private final DataSource dataSource;
  private final JdbcTemplate jdbcTemplate;
  private final ObjectProvider<StringRedisTemplate> redisTemplateProvider;
  private final PasswordCodec passwordCodec;
  private final WangkeLogSvc wangkeLogSvc;
  private final SecureRandom installTokenRandom = new SecureRandom();
  private final Map<String, InstallTokenTicket> installTokenStore = new ConcurrentHashMap<>();

  @Value("${install.ip-whitelist:}")
  private String installIpWhitelist;

  @Value("${app.version:" + DEFAULT_APP_VERSION + "}")
  private String appVersion;

  public InstallSvc(
    DataSource dataSource,
    JdbcTemplate jdbcTemplate,
    ObjectProvider<StringRedisTemplate> redisTemplateProvider,
    PasswordCodec passwordCodec,
    WangkeLogSvc wangkeLogSvc
  ) {
    this.dataSource = dataSource;
    this.jdbcTemplate = jdbcTemplate;
    this.redisTemplateProvider = redisTemplateProvider;
    this.passwordCodec = passwordCodec;
    this.wangkeLogSvc = wangkeLogSvc;
  }

  public Map<String, Object> installStatus(HttpServletRequest request) {
    Map<String, Object> out = installStatus();
    boolean installed = Boolean.TRUE.equals(out.get("installed"));
    if (installed) {
      return out;
    }

    String clientIp = resolveClientIp(request);
    cleanupInstallTokens();
    out.put("installToken", issueInstallToken(clientIp));
    out.put("installTokenHeader", INSTALL_TOKEN_HEADER);
    out.put("installTokenExpireSec", INSTALL_TOKEN_EXPIRE_SECONDS);
    out.put("ipWhitelistEnabled", hasInstallIpWhitelist());
    return out;
  }

  public Map<String, Object> installStatus() {
    Map<String, Object> out = new LinkedHashMap<>();
    out.put("appVersion", currentVersion());
    out.put("checkedAt", now());
    try (Connection conn = dataSource.getConnection()) {
      boolean configOk = tableExists(conn, "qingka_wangke_config");
      boolean userOk = tableExists(conn, "qingka_wangke_user");
      boolean superAdminExists = false;
      boolean installFlag = false;
      String dbVersion = "";
      String dbAppVersion = currentVersion();
      if (configOk && userOk) {
        superAdminExists = hasAnySuperAdminUser(conn);
      }
      if (configOk) {
        installFlag = "1".equals(text(queryConfig(conn, "install_lock", "")));
        dbAppVersion = queryConfig(conn, "version", currentVersion());
      }
      try {
        dbVersion = querySingleString(conn, "select version()", "");
      } catch (Exception ignore) {
        dbVersion = "";
      }
      boolean dbReady = configOk && userOk && superAdminExists;
      boolean installed = dbReady && installFlag;
      out.put("installed", installed);
      out.put("configTable", configOk);
      out.put("userTable", userOk);
      out.put("superAdmin", superAdminExists);
      out.put("installFlag", installFlag);
      out.put("dbReady", dbReady);
      out.put("mysqlVersion", dbVersion);
      out.put("currentVersion", dbAppVersion);
      out.put("reason", resolveInstallReason(configOk, userOk, superAdminExists, installFlag, ""));
      return out;
    } catch (Exception ex) {
      out.put("installed", false);
      out.put("configTable", false);
      out.put("userTable", false);
      out.put("superAdmin", false);
      out.put("installFlag", false);
      out.put("dbReady", false);
      out.put("mysqlVersion", "");
      out.put("currentVersion", currentVersion());
      out.put("reason", resolveInstallReason(false, false, false, false, safeMsg(ex)));
      return out;
    }
  }

  public List<Map<String, Object>> envCheck() {
    List<Map<String, Object>> list = new ArrayList<>();
    String nodeVersion = readNodeVersion();
    list.add(envItem("node", "Node.js", ">=18", nodeVersion, versionGte(nodeVersion, "18.0.0"), "Node.js >= 18 required"));
    String javaVersion = text(System.getProperty("java.version"));
    list.add(envItem("java", "Java", ">=17", javaVersion, versionGte(javaVersion, "17.0.0"), "Java >= 17 required"));
    String springVersion = text(SpringVersion.getVersion());
    list.add(envItem("spring", "Spring", ">=6.0", springVersion, versionGte(springVersion, "6.0.0"), "Spring >= 6 required"));
    list.add(checkMysqlFromDefaultDs());
    list.add(checkRedisFromDefault());
    return list;
  }

  public void assertInstallOperationAllowed(HttpServletRequest request, boolean consumeToken) {
    Map<String, Object> status = installStatus();
    if (Boolean.TRUE.equals(status.get("installed"))) {
      auditInstallGuard("拒绝安装操作：系统已安装");
      throw new ApiHttpException(HttpStatus.FORBIDDEN.value(), "系统已安装，安装接口已关闭");
    }

    String clientIp = resolveClientIp(request);
    if (isIpWhitelisted(clientIp)) {
      return;
    }

    String token = extractInstallToken(request);
    if (!StringUtils.hasText(token)) {
      auditInstallGuard("拒绝安装操作：安装令牌缺失，ip=" + clientIp);
      throw new ApiHttpException(HttpStatus.UNAUTHORIZED.value(), "安装令牌缺失，请刷新安装页后重试");
    }

    InstallTokenTicket ticket = installTokenStore.get(token);
    if (ticket == null || LocalDateTime.now().isAfter(ticket.expireAt())) {
      installTokenStore.remove(token);
      auditInstallGuard("拒绝安装操作：安装令牌已过期，ip=" + clientIp);
      throw new ApiHttpException(HttpStatus.UNAUTHORIZED.value(), "安装令牌已过期，请刷新安装页后重试");
    }
    if (!safeEquals(ticket.ip(), clientIp)) {
      auditInstallGuard("拒绝安装操作：安装令牌 IP 不匹配，ip=" + clientIp);
      throw new ApiHttpException(HttpStatus.FORBIDDEN.value(), "安装令牌与来源 IP 不匹配");
    }
    if (consumeToken) {
      installTokenStore.remove(token);
    }
  }

  public Map<String, Object> dbCheck(InstallExecuteReq.DbConfig db) {
    DbConnCfg cfg = normalizeDbCfg(db);
    Map<String, Object> out = new LinkedHashMap<>();
    out.put("host", cfg.host());
    out.put("port", cfg.port());
    out.put("dbName", cfg.dbName());
    try (Connection serverConn = DriverManager.getConnection(cfg.serverJdbcUrl(), cfg.user(), cfg.password())) {
      String mysqlVersion = querySingleString(serverConn, "select version()", "");
      boolean dbExists = databaseExists(serverConn, cfg.dbName());
      out.put("mysqlVersion", mysqlVersion);
      out.put("databaseExists", dbExists);
      if (dbExists) {
        try (Connection dbConn = DriverManager.getConnection(cfg.dbJdbcUrl(), cfg.user(), cfg.password())) {
          out.put("dbConnect", true);
          out.put("configTable", tableExists(dbConn, "qingka_wangke_config"));
          out.put("userTable", tableExists(dbConn, "qingka_wangke_user"));
        }
      } else {
        out.put("dbConnect", false);
        out.put("configTable", false);
        out.put("userTable", false);
      }
      return out;
    } catch (Exception ex) {
      throw new RuntimeException("Database check failed: " + safeMsg(ex));
    }
  }

  public Map<String, Object> schemaPreview(InstallExecuteReq req) {
    if (req == null) {
      throw new RuntimeException("Request body is empty");
    }
    String mode = normalizeMode(req.getMode());
    DbConnCfg cfg = normalizeDbCfg(req.getDb());
    String fullSchema = sanitizeSchemaSql(readClasspathText("install/sql/full-schema.sql"));
    String menuSeed = readClasspathText("install/sql/menu-seed.sql");
    Map<String, List<String>> tableColumns = parseCreateTableColumns(fullSchema);
    Map<String, String> tableStatements = parseCreateTableStatements(fullSchema);

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("mode", mode);
    out.put("checkedAt", now());
    out.put("host", cfg.host());
    out.put("port", cfg.port());
    out.put("dbName", cfg.dbName());

    try (Connection serverConn = DriverManager.getConnection(cfg.serverJdbcUrl(), cfg.user(), cfg.password())) {
      boolean dbExists = databaseExists(serverConn, cfg.dbName());
      out.put("databaseExists", dbExists);
      if (!dbExists) {
        out.put("summary", Map.of(
          "missingTables", tableColumns.size(),
          "existingTables", 0,
          "missingColumns", 0,
          "orderDriftTables", 0
        ));
        out.put("tables", List.of());
        return out;
      }

      try (Connection dbConn = DriverManager.getConnection(cfg.dbJdbcUrl(), cfg.user(), cfg.password())) {
        List<Map<String, Object>> tableList = new ArrayList<>();
        int missingTables = 0;
        int existingTables = 0;
        int missingColumns = 0;
        int orderDriftTables = 0;

        for (Map.Entry<String, List<String>> entry : tableColumns.entrySet()) {
          String table = entry.getKey();
          List<String> expectedDefs = entry.getValue();
          boolean exists = tableExists(dbConn, table);

          Map<String, Object> tableItem = new LinkedHashMap<>();
          tableItem.put("table", table);
          tableItem.put("exists", exists);
          tableItem.put("expectedColumnCount", expectedDefs.size());

          if (!exists) {
            missingTables++;
            String createSql = text(tableStatements.get(table));
            tableItem.put("missingTable", true);
            tableItem.put("missingColumnCount", expectedDefs.size());
            tableItem.put("orderDrift", false);
            tableItem.put("orderDriftCount", 0);
            tableItem.put("missingColumns", List.of());
            tableItem.put("orderDriftSamples", List.of());
            tableItem.put("createTableSql", createSql);
            tableItem.put(
              "planSqlPreview",
              StringUtils.hasText(createSql)
                ? List.of(createSql)
                : List.of("CREATE TABLE IF NOT EXISTS `" + table + "` ...")
            );
            tableList.add(tableItem);
            continue;
          }

          existingTables++;
          List<String> currentOrdered = listColumnsOrdered(dbConn, table);
          List<String> currentWorking = new ArrayList<>(currentOrdered);

          List<Map<String, Object>> missingCols = new ArrayList<>();
          int missingForTable = 0;
          for (int i = 0; i < expectedDefs.size(); i++) {
            String colDef = expectedDefs.get(i);
            String colName = parseColumnName(colDef);
            if (!StringUtils.hasText(colName) || containsIgnoreCase(currentWorking, colName)) {
              continue;
            }
            ColumnPatchPlan plan = buildColumnPatchPlan(table, colDef, expectedDefs, currentWorking, i);
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("column", colName);
            item.put("afterColumn", text(plan.afterColumn()));
            item.put("addSql", plan.addSql());
            item.put("fallbackSql", text(plan.fallbackSql()));
            missingCols.add(item);
            insertColumnOrder(currentWorking, colName, plan.afterColumn());
            missingForTable++;
          }

          missingColumns += missingForTable;
          List<Map<String, Object>> driftSamples = detectOrderDrift(currentOrdered, expectedDefs);
          boolean orderDrift = !driftSamples.isEmpty();
          if (orderDrift) {
            orderDriftTables++;
          }

          List<String> planSql = new ArrayList<>();
          for (Map<String, Object> col : missingCols) {
            planSql.add(String.valueOf(col.get("addSql")));
            Object rawFallback = col.get("fallbackSql");
            String fallbackSql = rawFallback == null ? "" : text(String.valueOf(rawFallback));
            if (StringUtils.hasText(fallbackSql) && !fallbackSql.equals(String.valueOf(col.get("addSql")))) {
              planSql.add("-- fallback: " + fallbackSql);
            }
          }

          tableItem.put("missingTable", false);
          tableItem.put("currentColumnCount", currentOrdered.size());
          tableItem.put("missingColumnCount", missingForTable);
          tableItem.put("orderDrift", orderDrift);
          tableItem.put("orderDriftCount", driftSamples.size());
          tableItem.put("missingColumns", missingCols);
          tableItem.put("orderDriftSamples", driftSamples);
          tableItem.put("createTableSql", text(tableStatements.get(table)));
          tableItem.put("planSqlPreview", planSql);
          tableList.add(tableItem);
        }

        MenuSeedDiff menuDiff = analyzeMenuSeedDiff(dbConn, menuSeed);
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("missingTables", missingTables);
        summary.put("existingTables", existingTables);
        summary.put("missingColumns", missingColumns);
        summary.put("orderDriftTables", orderDriftTables);
        summary.put("menuSeedRows", menuDiff.seedRows());
        summary.put("menuDbRows", menuDiff.dbRows());
        summary.put("menuMissingById", menuDiff.missingById());
        summary.put("menuChangedById", menuDiff.changedById());
        summary.put("menuExtraById", menuDiff.extraById());
        out.put("summary", summary);
        out.put("tables", tableList);
        out.put("menuDiff", Map.of(
          "missingIdsSample", menuDiff.missingIdsSample(),
          "changedIdsSample", menuDiff.changedIdsSample(),
          "extraIdsSample", menuDiff.extraIdsSample()
        ));
      }
      return out;
    } catch (Exception ex) {
      throw new RuntimeException("Schema preview failed: " + safeMsg(ex));
    }
  }

  public Map<String, Object> executeInstall(InstallExecuteReq req) {
    return executeInstallInternal(req, false);
  }

  public Map<String, Object> calibrateDatabase(InstallExecuteReq req) {
    return executeInstallInternal(req, true);
  }

  private Map<String, Object> executeInstallInternal(InstallExecuteReq req, boolean calibrateOnly) {
    if (req == null) {
      throw new RuntimeException("Request body is empty");
    }
    String mode = normalizeMode(req.getMode());
    String effectiveMode = calibrateOnly ? MODE_INCREMENTAL : mode;
    DbConnCfg cfg = normalizeDbCfg(req.getDb());
    InstallExecuteReq.SiteConfig site = normalizeSiteCfg(req.getSite());
    String fullSchema = sanitizeSchemaSql(readClasspathText("install/sql/full-schema.sql"));
    String keySeed = readClasspathText("install/sql/key-seed.sql");
    String rwPzSeed = readClasspathText("install/sql/rw-pz-seed.sql");
    String menuSeed = readClasspathText("install/sql/menu-seed.sql");
    String menuLwxdSeed = readClasspathText("install/sql/menu-lwxd-seed.sql");
    Map<String, Object> result = new LinkedHashMap<>();
    Map<String, Object> summary = new LinkedHashMap<>();
    try (Connection serverConn = DriverManager.getConnection(cfg.serverJdbcUrl(), cfg.user(), cfg.password())) {
      createDatabaseIfNotExists(serverConn, cfg.dbName());
      try (Connection dbConn = DriverManager.getConnection(cfg.dbJdbcUrl(), cfg.user(), cfg.password())) {
        dbConn.setAutoCommit(true);
        if (!calibrateOnly && MODE_FULL.equals(effectiveMode)) {
          executeSqlScript(dbConn, fullSchema, "full-schema.sql");
          List<String> fullSeedWarnings = new ArrayList<>();
          int rwPzRows = replaceRwPzRecords(dbConn, rwPzSeed, fullSeedWarnings, "rw-pz-seed.sql");
          int menuRows = upsertMenuRecords(dbConn, menuSeed, fullSeedWarnings);
          executeSqlScript(dbConn, menuLwxdSeed, "menu-lwxd-seed.sql");
          int configKeys = seedConfigDefaults(dbConn, keySeed, fullSeedWarnings);
          summary.put("installMode", MODE_FULL);
          summary.put("schemaAction", "recreate from baseline scripts");
          summary.put("configSeedAction", "insert-missing-only");
          summary.put("rwPzSeedAction", "full-replace");
          summary.put("menuSeedAction", "upsert-by-id");
          summary.put("rwPzReplacedRows", rwPzRows);
          summary.put("menuUpsertRows", menuRows);
          summary.put("configInsertedKeys", configKeys);
          summary.put("seedWarnings", fullSeedWarnings);
        } else {
          IncrementalSyncResult sync = runIncrementalSync(dbConn, fullSchema, keySeed, rwPzSeed, menuSeed, menuLwxdSeed, true);
          summary.put("installMode", MODE_INCREMENTAL);
          summary.put("schemaAction", "create missing tables/records and align columns by baseline");
          summary.put("patchedColumns", sync.missingPatch().patched());
          summary.put("patchedColumnsWithRelaxedRule", sync.missingPatch().relaxedPatched());
          summary.put("failedColumns", sync.missingPatch().failed());
          summary.put("patchWarnings", sync.missingPatch().warnings());
          summary.put("alignedColumns", sync.alignPatch().patched());
          summary.put("alignedColumnsWithRelaxedRule", sync.alignPatch().relaxedPatched());
          summary.put("alignFailedColumns", sync.alignPatch().failed());
          summary.put("alignWarnings", sync.alignPatch().warnings());
          summary.put("rwPzReplacedRows", sync.rwPzRows());
          summary.put("menuUpsertRows", sync.menuRows());
          summary.put("configInsertedKeys", sync.configKeys());
          summary.put("configSeedAction", "insert-missing-only");
          summary.put("rwPzSeedAction", "full-replace");
          summary.put("menuSeedAction", "upsert-by-id");
        }

        if (!calibrateOnly) {
          applySiteSettings(dbConn, site, effectiveMode);
          ensureSuperAdmin(dbConn, site);
          ensureRoleAndMenuAuth(dbConn);
          persistInstallerConfig(cfg, site, effectiveMode);
          summary.put("siteName", site.getSiteName());
          summary.put("adminUser", site.getAdminUser());
          summary.put("version", queryConfig(dbConn, "version", currentVersion()));
        } else {
          ensureRoleAndMenuAuth(dbConn);
          summary.put("mode", "calibrate");
        }
        summary.put("dbName", cfg.dbName());
      }
    } catch (ScriptException ex) {
      throw new RuntimeException((calibrateOnly ? "SQL calibrate failed: " : "SQL install failed: ") + safeMsg(ex));
    } catch (Exception ex) {
      throw new RuntimeException((calibrateOnly ? "Calibrate failed: " : "Install failed: ") + safeMsg(ex));
    }
    result.put("ok", true);
    result.put("mode", calibrateOnly ? "calibrate" : effectiveMode);
    result.put("summary", summary);
    result.put("checkedAt", now());
    return result;
  }

  private IncrementalSyncResult runIncrementalSync(
    Connection conn,
    String fullSchemaSql,
    String keySeedSql,
    String rwPzSeedSql,
    String menuSeedSql,
    String menuLwxdSeedSql,
    boolean deepAlign
  ) {
    String safeSchema = preprocessForIncremental(normalizeSqlText(fullSchemaSql));
    executeSqlScript(conn, safeSchema, "full-schema(incremental).sql");

    PatchReport missingPatch = patchMissingColumnsFromSchema(conn, fullSchemaSql);
    PatchReport alignPatch = alignColumnsFromSchema(conn, fullSchemaSql, deepAlign);
    int rwPzRows = replaceRwPzRecords(conn, rwPzSeedSql, alignPatch.warnings(), "rw-pz-seed.sql");
    int menuRows = upsertMenuRecords(conn, menuSeedSql, alignPatch.warnings());
    executeSqlScript(conn, menuLwxdSeedSql, "menu-lwxd-seed.sql");
    int configKeys = seedConfigDefaults(conn, keySeedSql, alignPatch.warnings());

    return new IncrementalSyncResult(missingPatch, alignPatch, rwPzRows, configKeys, menuRows);
  }

  private String preprocessKeySeedForIncremental(String sql) {
    return stripSpecialSeedInserts(preprocessForIncremental(sql));
  }

  private String stripSpecialSeedInserts(String sql) {
    String[] lines = sql.replace("\r\n", "\n").split("\n");
    List<String> out = new ArrayList<>(lines.length);
    for (String line : lines) {
      String normalized = text(line).toLowerCase(Locale.ROOT);
      boolean isInsertLine = normalized.startsWith("insert ");
      if (isInsertLine && normalized.contains("into `qingka_wangke_config`")) {
        continue;
      }
      if (isInsertLine && normalized.contains("into `qingka_wangke_rw_pz`")) {
        continue;
      }
      out.add(line);
    }
    return String.join("\n", out);
  }

  private int replaceRwPzRecords(Connection conn, String seedSql, List<String> warnings, String seedName) {
    if (!tableExists(conn, "qingka_wangke_rw_pz")) {
      return 0;
    }
    List<String> inserts = extractInsertStatementsForTable(seedSql, "qingka_wangke_rw_pz");
    if (inserts.isEmpty()) {
      warnings.add("qingka_wangke_rw_pz seed rows not found in " + text(seedName));
      return 0;
    }
    try {
      executeSingleSql(conn, "DELETE FROM `qingka_wangke_rw_pz`");
      try {
        executeSingleSql(conn, "ALTER TABLE `qingka_wangke_rw_pz` AUTO_INCREMENT = 1");
      } catch (Exception ignore) {
        // ignore
      }
      int count = 0;
      for (String sql : inserts) {
        executeSingleSql(conn, sql);
        count++;
      }
      return count;
    } catch (Exception ex) {
      warnings.add("qingka_wangke_rw_pz full replace failed: " + safeMsg(ex));
      return 0;
    }
  }

  private int upsertMenuRecords(Connection conn, String seedSql, List<String> warnings) {
    if (!tableExists(conn, "qingka_wangke_menus")) {
      return 0;
    }
    List<String> inserts = extractInsertStatementsForTable(seedSql, "qingka_wangke_menus");
    if (inserts.isEmpty()) {
      warnings.add("qingka_wangke_menus seed rows not found in menu-seed.sql");
      return 0;
    }
    int count = 0;
    try {
      for (String sql : inserts) {
        String upsertSql = sql.replaceFirst("(?i)^\\s*INSERT\\s+INTO\\s+", "REPLACE INTO ");
        executeSingleSql(conn, upsertSql);
        count++;
      }
      return count;
    } catch (Exception ex) {
      warnings.add("qingka_wangke_menus upsert failed: " + safeMsg(ex));
      return 0;
    }
  }

  private MenuSeedDiff analyzeMenuSeedDiff(Connection conn, String menuSeedSql) {
    if (!tableExists(conn, "qingka_wangke_menus")) {
      return new MenuSeedDiff(0, 0, 0, 0, 0, List.of(), List.of(), List.of());
    }
    List<String> inserts = extractInsertStatementsForTable(menuSeedSql, "qingka_wangke_menus");
    if (inserts.isEmpty()) {
      return new MenuSeedDiff(0, 0, 0, 0, 0, List.of(), List.of(), List.of());
    }
    try {
      executeSingleSql(conn, "DROP TEMPORARY TABLE IF EXISTS `tmp_install_menu_seed`");
      executeSingleSql(conn, "CREATE TEMPORARY TABLE `tmp_install_menu_seed` LIKE `qingka_wangke_menus`");
      for (String sql : inserts) {
        String targetSql = sql.replaceFirst("(?i)into\\s+`qingka_wangke_menus`", "into `tmp_install_menu_seed`");
        executeSingleSql(conn, targetSql);
      }

      int seedRows = (int) queryCount(conn, "select count(1) from `tmp_install_menu_seed`");
      int dbRows = (int) queryCount(conn, "select count(1) from `qingka_wangke_menus`");
      int missingById = (int) queryCount(
        conn,
        "select count(1) from `tmp_install_menu_seed` s left join `qingka_wangke_menus` d on d.id=s.id where d.id is null"
      );
      int extraById = (int) queryCount(
        conn,
        "select count(1) from `qingka_wangke_menus` d left join `tmp_install_menu_seed` s on s.id=d.id where s.id is null"
      );

      String sameDataExpr =
        "d.pid <=> s.pid and " +
        "d.name <=> s.name and " +
        "d.type <=> s.type and " +
        "d.path <=> s.path and " +
        "d.component <=> s.component and " +
        "d.redirect <=> s.redirect and " +
        "d.auth_code <=> s.auth_code and " +
        "d.status <=> s.status and " +
        "d.sort <=> s.sort and " +
        "d.meta <=> s.meta and " +
        "d.permission_mode <=> s.permission_mode";
      int changedById = (int) queryCount(
        conn,
        "select count(1) from `tmp_install_menu_seed` s join `qingka_wangke_menus` d on d.id=s.id where not (" + sameDataExpr + ")"
      );

      List<Integer> missingIds = queryIntList(
        conn,
        "select s.id from `tmp_install_menu_seed` s left join `qingka_wangke_menus` d on d.id=s.id where d.id is null order by s.id asc limit 20"
      );
      List<Integer> changedIds = queryIntList(
        conn,
        "select s.id from `tmp_install_menu_seed` s join `qingka_wangke_menus` d on d.id=s.id where not (" + sameDataExpr + ") order by s.id asc limit 20"
      );
      List<Integer> extraIds = queryIntList(
        conn,
        "select d.id from `qingka_wangke_menus` d left join `tmp_install_menu_seed` s on s.id=d.id where s.id is null order by d.id asc limit 20"
      );
      return new MenuSeedDiff(seedRows, dbRows, missingById, changedById, extraById, missingIds, changedIds, extraIds);
    } catch (Exception ex) {
      return new MenuSeedDiff(0, 0, 0, 0, 0, List.of(), List.of(), List.of());
    } finally {
      try {
        executeSingleSql(conn, "DROP TEMPORARY TABLE IF EXISTS `tmp_install_menu_seed`");
      } catch (Exception ignore) {
        // ignore
      }
    }
  }

  private List<Integer> queryIntList(Connection conn, String sql) {
    List<Integer> out = new ArrayList<>();
    try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
      while (rs.next()) {
        out.add(rs.getInt(1));
      }
    } catch (Exception ignore) {
      return List.of();
    }
    return out;
  }

  private int seedConfigDefaults(Connection conn, String keySeedSql, List<String> warnings) {
    if (!tableExists(conn, "qingka_wangke_config")) {
      return 0;
    }
    List<ConfigSeedItem> items = parseConfigSeedItems(keySeedSql);
    if (items.isEmpty()) {
      warnings.add("qingka_wangke_config seed keys not found in key-seed.sql");
      return 0;
    }
    int inserted = 0;
    String sql = "insert ignore into qingka_wangke_config(v, `k`) values(?, ?)";
    try (PreparedStatement ps = conn.prepareStatement(sql)) {
      for (ConfigSeedItem item : items) {
        String key = text(item.key());
        if (!StringUtils.hasText(key)) {
          continue;
        }
        ps.setString(1, key);
        ps.setString(2, resolveConfigSeedValue(key, item.value()));
        inserted += ps.executeUpdate();
      }
    } catch (Exception ex) {
      warnings.add("qingka_wangke_config insert-missing failed: " + safeMsg(ex));
    }
    return inserted;
  }

  private String resolveConfigSeedValue(String key, String seedValue) {
    String keyLower = text(key).toLowerCase(Locale.ROOT);
    if ("epay_api".equals(keyLower) || "epay_key".equals(keyLower) || "epay_pid".equals(keyLower)) {
      return "";
    }
    if ("sitename".equals(keyLower)) {
      return "木木牛逼";
    }
    return text(seedValue);
  }

  private List<ConfigSeedItem> parseConfigSeedItems(String keySeedSql) {
    if (!StringUtils.hasText(keySeedSql)) {
      return List.of();
    }
    List<ConfigSeedItem> out = new ArrayList<>();
    Set<String> dedup = new HashSet<>();
    String[] lines = keySeedSql.replace("\r\n", "\n").split("\n");
    for (String rawLine : lines) {
      String line = text(rawLine);
      String lower = line.toLowerCase(Locale.ROOT);
      if (!lower.startsWith("insert into `qingka_wangke_config` values")) {
        continue;
      }
      List<String> vals = parseSqlStringValues(line, 2);
      if (vals.isEmpty()) {
        continue;
      }
      String key = text(vals.get(0));
      if (!StringUtils.hasText(key)) {
        continue;
      }
      String dedupKey = key.toLowerCase(Locale.ROOT);
      if (!dedup.add(dedupKey)) {
        continue;
      }
      String value = vals.size() >= 2 ? vals.get(1) : "";
      out.add(new ConfigSeedItem(key, value));
    }
    return out;
  }

  private List<String> parseSqlStringValues(String sqlLine, int maxCount) {
    if (!StringUtils.hasText(sqlLine) || maxCount <= 0) {
      return List.of();
    }
    List<String> out = new ArrayList<>(maxCount);
    int idx = sqlLine.indexOf('(');
    if (idx < 0) {
      return out;
    }
    int len = sqlLine.length();
    while (idx < len && out.size() < maxCount) {
      int quote = sqlLine.indexOf('\'', idx);
      if (quote < 0) {
        break;
      }
      StringBuilder sb = new StringBuilder();
      int i = quote + 1;
      while (i < len) {
        char ch = sqlLine.charAt(i);
        if (ch == '\\') {
          if (i + 1 < len) {
            sb.append(sqlLine.charAt(i + 1));
            i += 2;
            continue;
          }
          i++;
          continue;
        }
        if (ch == '\'') {
          i++;
          break;
        }
        sb.append(ch);
        i++;
      }
      out.add(sb.toString());
      idx = i;
    }
    return out;
  }

  private List<String> extractInsertStatementsForTable(String sql, String tableName) {
    if (!StringUtils.hasText(sql) || !StringUtils.hasText(tableName)) {
      return List.of();
    }
    String target = "insert into `" + tableName.toLowerCase(Locale.ROOT) + "`";
    List<String> out = new ArrayList<>();
    String[] lines = sql.replace("\r\n", "\n").split("\n");
    for (String line : lines) {
      String trimmed = text(line);
      if (!trimmed.toLowerCase(Locale.ROOT).startsWith(target)) {
        continue;
      }
      if (!trimmed.endsWith(";")) {
        trimmed = trimmed + ";";
      }
      out.add(trimmed);
    }
    return out;
  }

  private PatchReport alignColumnsFromSchema(Connection conn, String fullSchemaSql, boolean allTables) {
    Map<String, List<String>> tableColumns = parseCreateTableColumns(fullSchemaSql);
    int patched = 0;
    int failed = 0;
    int relaxedPatched = 0;
    List<String> warnings = new ArrayList<>();
    Set<String> focusTables = Set.of("qingka_wangke_class_config", "qingka_wangke_rw_pz");

    for (Map.Entry<String, List<String>> entry : tableColumns.entrySet()) {
      String table = entry.getKey();
      if (!tableExists(conn, table)) {
        continue;
      }
      boolean focusTable = focusTables.contains(table.toLowerCase(Locale.ROOT));
      if (!allTables && !focusTable) {
        continue;
      }

      List<String> expectedDefs = entry.getValue();
      List<String> currentOrdered = listColumnsOrdered(conn, table);
      if (currentOrdered.isEmpty()) {
        continue;
      }

      boolean forceDefinitionAlign = "qingka_wangke_class_config".equalsIgnoreCase(table);
      boolean hasOrderDrift = !detectOrderDrift(currentOrdered, expectedDefs).isEmpty();
      if (!forceDefinitionAlign && !hasOrderDrift) {
        continue;
      }
      if (!forceDefinitionAlign && hasCustomColumns(currentOrdered, expectedDefs)) {
        warnings.add(table + " skipped order align because custom columns exist");
        continue;
      }

      for (int i = 0; i < expectedDefs.size(); i++) {
        String colDef = expectedDefs.get(i);
        String col = parseColumnName(colDef);
        if (!StringUtils.hasText(col) || !containsIgnoreCase(currentOrdered, col)) {
          continue;
        }

        String after = resolveAfterColumn(expectedDefs, currentOrdered, i);
        if (!forceDefinitionAlign && isColumnAtExpectedPosition(currentOrdered, col, after)) {
          continue;
        }

        ColumnPatchPlan plan = buildColumnModifyPlan(table, colDef, after);
        try {
          executeSingleSql(conn, plan.addSql());
          patched++;
          repositionColumnOrder(currentOrdered, col, after);
        } catch (Exception ex) {
          boolean fallbackOk = false;
          String fallbackSql = plan.fallbackSql();
          if (StringUtils.hasText(fallbackSql) && !fallbackSql.equals(plan.addSql())) {
            try {
              executeSingleSql(conn, fallbackSql);
              patched++;
              relaxedPatched++;
              fallbackOk = true;
              repositionColumnOrder(currentOrdered, col, after);
              warnings.add(table + "." + col + " aligned by relaxed rule");
            } catch (Exception secondEx) {
              warnings.add(table + "." + col + " align failed: " + safeMsg(secondEx));
            }
          }
          if (!fallbackOk) {
            failed++;
            warnings.add(table + "." + col + " align failed: " + safeMsg(ex));
          }
        }
      }
    }
    return new PatchReport(patched, failed, relaxedPatched, warnings);
  }

  private boolean hasCustomColumns(List<String> currentOrdered, List<String> expectedDefs) {
    Set<String> expected = new HashSet<>();
    for (String def : expectedDefs) {
      String col = parseColumnName(def);
      if (StringUtils.hasText(col)) {
        expected.add(col.toLowerCase(Locale.ROOT));
      }
    }
    for (String col : currentOrdered) {
      if (!expected.contains(text(col).toLowerCase(Locale.ROOT))) {
        return true;
      }
    }
    return false;
  }

  private boolean isColumnAtExpectedPosition(List<String> currentOrdered, String column, String afterColumn) {
    int idx = indexOfIgnoreCase(currentOrdered, column);
    if (idx < 0) {
      return false;
    }
    if (!StringUtils.hasText(afterColumn)) {
      return idx == 0;
    }
    int prevIdx = indexOfIgnoreCase(currentOrdered, afterColumn);
    return prevIdx >= 0 && idx > prevIdx;
  }

  private int indexOfIgnoreCase(List<String> values, String target) {
    if (values == null || !StringUtils.hasText(target)) {
      return -1;
    }
    for (int i = 0; i < values.size(); i++) {
      if (target.equalsIgnoreCase(values.get(i))) {
        return i;
      }
    }
    return -1;
  }

  private String resolveAfterColumn(List<String> expectedDefs, List<String> currentOrdered, int expectedIndex) {
    String afterColumn = "";
    for (int i = expectedIndex - 1; i >= 0; i--) {
      String previousColumn = parseColumnName(expectedDefs.get(i));
      if (!StringUtils.hasText(previousColumn)) {
        continue;
      }
      String matched = findIgnoreCase(currentOrdered, previousColumn);
      if (matched != null) {
        afterColumn = matched;
        break;
      }
    }
    return afterColumn;
  }

  private ColumnPatchPlan buildColumnModifyPlan(String table, String colDefLine, String afterColumn) {
    String modifySql = buildModifyColumnSql(table, colDefLine, afterColumn);
    String relaxedDef = relaxColumnDefinitionForIncremental(colDefLine);
    String fallbackSql = buildModifyColumnSql(table, relaxedDef, afterColumn);
    return new ColumnPatchPlan(afterColumn, modifySql, fallbackSql);
  }

  private String buildModifyColumnSql(String table, String colDefLine, String afterColumn) {
    StringBuilder sql = new StringBuilder("ALTER TABLE `")
      .append(table)
      .append("` MODIFY COLUMN ")
      .append(colDefLine);
    if (StringUtils.hasText(afterColumn)) {
      sql.append(" AFTER `").append(afterColumn).append("`");
    } else {
      sql.append(" FIRST");
    }
    return sql.toString();
  }
  private Map<String, Object> checkMysqlFromDefaultDs() {
    try (Connection conn = dataSource.getConnection()) {
      String now = querySingleString(conn, "select version()", "");
      boolean ok = versionGte(now, "5.7.0");
      return envItem("mysql", "MySQL", ">=5.7", now, ok, "MySQL >= 5.7 required");
    } catch (Exception ex) {
      return envItem("mysql", "MySQL", ">=5.7", "", false, safeMsg(ex));
    }
  }

  private Map<String, Object> checkRedisFromDefault() {
    StringRedisTemplate redisTemplate = redisTemplateProvider.getIfAvailable();
    if (redisTemplate == null) {
      return envItem("redis", "Redis", ">=6.0", "", false, "Redis is not configured");
    }
    try {
      String pong = redisTemplate.execute((RedisCallback<String>) RedisConnection::ping);
      if (!"PONG".equalsIgnoreCase(text(pong))) {
        return envItem("redis", "Redis", ">=6.0", "", false, "Redis ping failed");
      }
      Properties info = redisTemplate.execute((RedisCallback<Properties>) connection -> {
        if (connection == null) {
          return new Properties();
        }
        return connection.serverCommands().info("server");
      });
      String version = text(info == null ? null : info.getProperty("redis_version"));
      boolean ok = versionGte(version, "6.0.0");
      return envItem("redis", "Redis", ">=6.0", version, ok, "Redis >= 6.0 required");
    } catch (DataAccessException ex) {
      return envItem("redis", "Redis", ">=6.0", "", false, safeMsg(ex));
    }
  }

  private Map<String, Object> envItem(String type, String name, String need, String now, boolean ok, String failMsg) {
    Map<String, Object> item = new LinkedHashMap<>();
    item.put("type", type);
    item.put("name", name);
    item.put("need", need);
    item.put("now", text(now));
    item.put("ok", ok);
    item.put("msg", ok ? "" : text(failMsg));
    return item;
  }

  private String readNodeVersion() {
    return readCommandVersion("node -v");
  }

  private String readCommandVersion(String cmd) {
    Process process = null;
    try {
      ProcessBuilder pb = isWindows() ? new ProcessBuilder("cmd", "/c", cmd) : new ProcessBuilder("sh", "-c", cmd);
      pb.redirectErrorStream(true);
      process = pb.start();
      boolean finished = process.waitFor(2, TimeUnit.SECONDS);
      if (!finished) {
        process.destroyForcibly();
        return "";
      }
      byte[] bytes = process.getInputStream().readAllBytes();
      Charset cs = isWindows() ? Charset.defaultCharset() : StandardCharsets.UTF_8;
      String out = new String(bytes, cs).trim();
      return firstLine(out);
    } catch (Exception ignore) {
      return "";
    } finally {
      if (process != null) {
        process.destroy();
      }
    }
  }

  private String firstLine(String text) {
    if (!StringUtils.hasText(text)) {
      return "";
    }
    String[] lines = text.split("\\R");
    for (String line : lines) {
      if (StringUtils.hasText(line)) {
        return line.trim();
      }
    }
    return "";
  }

  private boolean versionGte(String rawNow, String rawNeed) {
    int[] now = parseVersion(rawNow);
    int[] need = parseVersion(rawNeed);
    for (int i = 0; i < 3; i++) {
      if (now[i] > need[i]) {
        return true;
      }
      if (now[i] < need[i]) {
        return false;
      }
    }
    return true;
  }

  private int[] parseVersion(String raw) {
    int[] out = new int[] {0, 0, 0};
    if (!StringUtils.hasText(raw)) {
      return out;
    }
    Matcher matcher = VERSION_PATTERN.matcher(raw);
    if (!matcher.find()) {
      return out;
    }
    out[0] = toInt(matcher.group(1));
    out[1] = toInt(matcher.group(2));
    out[2] = toInt(matcher.group(3));
    return out;
  }

  private int toInt(String text) {
    if (!StringUtils.hasText(text)) {
      return 0;
    }
    try {
      return Integer.parseInt(text.trim());
    } catch (Exception ignore) {
      return 0;
    }
  }

  private String normalizeMode(String mode) {
    String v = text(mode).toLowerCase(Locale.ROOT);
    if ("fg".equals(v) || "full".equals(v) || "all".equals(v) || "\u5168\u65b0".equals(v)) {
      return MODE_FULL;
    }
    if ("xz".equals(v) || "incremental".equals(v) || "inc".equals(v) || "\u589e\u91cf".equals(v)) {
      return MODE_INCREMENTAL;
    }
    return MODE_INCREMENTAL;
  }

  private DbConnCfg normalizeDbCfg(InstallExecuteReq.DbConfig db) {
    if (db == null) {
      throw new RuntimeException("db config is required");
    }
    String host = text(db.getHost());
    int port = db.getPort() == null || db.getPort() <= 0 ? 3306 : db.getPort();
    String dbName = text(db.getDbName());
    String user = text(db.getUser());
    String password = db.getPassword() == null ? "" : db.getPassword();
    if (!StringUtils.hasText(host) || !StringUtils.hasText(dbName) || !StringUtils.hasText(user)) {
      throw new RuntimeException("db host/port/dbName/user are required");
    }
    String tail = "useUnicode=true&characterEncoding=UTF-8&connectionCollation=utf8mb4_unicode_ci&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true";
    String serverUrl = "jdbc:mysql://" + host + ":" + port + "/?" + tail;
    String dbUrl = "jdbc:mysql://" + host + ":" + port + "/" + dbName + "?" + tail;
    return new DbConnCfg(host, port, dbName, user, password, serverUrl, dbUrl);
  }

  private InstallExecuteReq.SiteConfig normalizeSiteCfg(InstallExecuteReq.SiteConfig site) {
    InstallExecuteReq.SiteConfig out = site == null ? new InstallExecuteReq.SiteConfig() : site;
    if (!StringUtils.hasText(out.getSiteName())) {
      out.setSiteName("木木牛逼");
    }
    if (!StringUtils.hasText(out.getAdminUser())) {
      out.setAdminUser("admin");
    }
    if (!StringUtils.hasText(out.getAdminPassword())) {
      out.setAdminPassword("123456");
    }
    return out;
  }

  private void createDatabaseIfNotExists(Connection conn, String dbName) throws SQLException {
    try (Statement st = conn.createStatement()) {
      st.execute("CREATE DATABASE IF NOT EXISTS `" + dbName + "` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci");
    }
  }

  private boolean databaseExists(Connection conn, String dbName) throws SQLException {
    String sql = "select count(1) from information_schema.schemata where schema_name = ?";
    try (PreparedStatement ps = conn.prepareStatement(sql)) {
      ps.setString(1, dbName);
      try (ResultSet rs = ps.executeQuery()) {
        if (rs.next()) {
          return rs.getInt(1) > 0;
        }
      }
    }
    return false;
  }

  private String preprocessForIncremental(String sql) {
    String normalized = sanitizeSchemaSql(sql).replace("\r\n", "\n");
    String[] lines = normalized.split("\n");
    List<String> out = new ArrayList<>(lines.length);
    for (String line : lines) {
      String trimmed = line == null ? "" : line.trim();
      String upper = trimmed.toUpperCase(Locale.ROOT);
      if (upper.startsWith("DROP TABLE") || upper.startsWith("TRUNCATE TABLE")) {
        continue;
      }
      String replaced = line;
      if (upper.startsWith("CREATE TABLE ")) {
        replaced = line.replaceFirst("(?i)CREATE\\s+TABLE\\s+", "CREATE TABLE IF NOT EXISTS ");
      } else if (upper.startsWith("INSERT INTO ")) {
        replaced = line.replaceFirst("(?i)INSERT\\s+INTO\\s+", "INSERT IGNORE INTO ");
      }
      out.add(replaced);
    }
    return String.join("\n", out);
  }

  /**
   * full-schema.sql from legacy exports may contain malformed COMMENT quotes
   * (garbled text drops the closing quote). Strip COMMENT clause to keep DDL executable.
   */
  private String sanitizeSchemaSql(String sql) {
    String normalized = normalizeSqlText(sql);
    if (!StringUtils.hasText(normalized)) {
      return "";
    }
    String[] lines = normalized.replace("\r\n", "\n").split("\n", -1);
    List<String> out = new ArrayList<>(lines.length);
    for (String line : lines) {
      out.add(stripCommentClause(line));
    }
    return String.join("\n", out);
  }

  private String stripCommentClause(String line) {
    if (!StringUtils.hasText(line)) {
      return line;
    }
    String upper = line.toUpperCase(Locale.ROOT);
    int idxCommentAssign = upper.indexOf(" COMMENT =");
    if (idxCommentAssign < 0) {
      idxCommentAssign = upper.indexOf(" COMMENT=");
    }
    if (idxCommentAssign >= 0) {
      int idxRowFormat = upper.indexOf(" ROW_FORMAT", idxCommentAssign);
      if (idxRowFormat >= 0) {
        return line.substring(0, idxCommentAssign) + line.substring(idxRowFormat);
      }
      int idxSemicolon = line.lastIndexOf(';');
      if (idxSemicolon > idxCommentAssign) {
        return line.substring(0, idxCommentAssign).replaceAll("\\s+$", "") + ";";
      }
      return line.substring(0, idxCommentAssign);
    }

    int idxComment = upper.indexOf(" COMMENT ");
    if (idxComment < 0) {
      return line;
    }

    int idxTailComma = line.lastIndexOf(',');
    if (idxTailComma >= idxComment) {
      return line.substring(0, idxComment) + line.substring(idxTailComma);
    }
    return line.substring(0, idxComment);
  }

  private PatchReport patchMissingColumnsFromSchema(Connection conn, String fullSchemaSql) {
    Map<String, List<String>> tableColumns = parseCreateTableColumns(fullSchemaSql);
    int patched = 0;
    int failed = 0;
    int relaxedPatched = 0;
    List<String> warnings = new ArrayList<>();
    for (Map.Entry<String, List<String>> entry : tableColumns.entrySet()) {
      String table = entry.getKey();
      if (!tableExists(conn, table)) {
        continue;
      }
      List<String> expectedDefs = entry.getValue();
      List<String> currentOrdered = listColumnsOrdered(conn, table);
      for (int i = 0; i < expectedDefs.size(); i++) {
        String colDefLine = expectedDefs.get(i);
        String col = parseColumnName(colDefLine);
        if (!StringUtils.hasText(col) || containsIgnoreCase(currentOrdered, col)) {
          continue;
        }

        ColumnPatchPlan plan = buildColumnPatchPlan(table, colDefLine, expectedDefs, currentOrdered, i);
        try {
          executeSingleSql(conn, plan.addSql());
          patched++;
          insertColumnOrder(currentOrdered, col, plan.afterColumn());
        } catch (Exception ex) {
          boolean fallbackOk = false;
          String fallbackSql = plan.fallbackSql();
          if (StringUtils.hasText(fallbackSql) && !fallbackSql.equals(plan.addSql())) {
            try {
              executeSingleSql(conn, fallbackSql);
              patched++;
              relaxedPatched++;
              fallbackOk = true;
              insertColumnOrder(currentOrdered, col, plan.afterColumn());
              warnings.add(table + "." + col + " patched by relaxed rule");
            } catch (Exception secondEx) {
              warnings.add(table + "." + col + " failed: " + safeMsg(secondEx));
            }
          }
          if (!fallbackOk) {
            failed++;
            warnings.add(table + "." + col + " failed: " + safeMsg(ex));
          }
        }
      }
    }
    return new PatchReport(patched, failed, relaxedPatched, warnings);
  }

  private Map<String, List<String>> parseCreateTableColumns(String sql) {
    if (!StringUtils.hasText(sql)) {
      return Collections.emptyMap();
    }
    Map<String, List<String>> out = new LinkedHashMap<>();
    Matcher m = CREATE_TABLE_BLOCK.matcher(sql);
    while (m.find()) {
      String table = text(m.group(1));
      String body = m.group(2);
      if (!StringUtils.hasText(table) || !StringUtils.hasText(body)) {
        continue;
      }
      List<String> colDefs = new ArrayList<>();
      for (String rawLine : body.split("\\R")) {
        String line = rawLine == null ? "" : rawLine.trim();
        if (!line.startsWith("`")) {
          continue;
        }
        if (line.endsWith(",")) {
          line = line.substring(0, line.length() - 1).trim();
        }
        if (line.startsWith("`")) {
          colDefs.add(line);
        }
      }
      out.put(table, colDefs);
    }
    return out;
  }

  private Map<String, String> parseCreateTableStatements(String sql) {
    if (!StringUtils.hasText(sql)) {
      return Collections.emptyMap();
    }
    Map<String, String> out = new LinkedHashMap<>();
    Matcher matcher = CREATE_TABLE_STATEMENT.matcher(sql);
    while (matcher.find()) {
      String table = text(matcher.group(1));
      String ddl = text(matcher.group());
      if (StringUtils.hasText(table) && StringUtils.hasText(ddl)) {
        out.put(table, ddl);
      }
    }
    return out;
  }

  private String parseColumnName(String colDefLine) {
    if (!StringUtils.hasText(colDefLine) || !colDefLine.startsWith("`")) {
      return "";
    }
    int secondTick = colDefLine.indexOf('`', 1);
    if (secondTick <= 1) {
      return "";
    }
    return colDefLine.substring(1, secondTick);
  }

  private List<String> listColumnsOrdered(Connection conn, String table) {
    List<String> out = new ArrayList<>();
    String sql = "SHOW COLUMNS FROM `" + table + "`";
    try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
      while (rs.next()) {
        String column = text(rs.getString("Field"));
        if (StringUtils.hasText(column)) {
          out.add(column);
        }
      }
    } catch (Exception ignore) {
      // ignore
    }
    return out;
  }

  private ColumnPatchPlan buildColumnPatchPlan(
    String table,
    String colDefLine,
    List<String> expectedDefs,
    List<String> currentOrdered,
    int expectedIndex
  ) {
    String afterColumn = resolveAfterColumn(expectedDefs, currentOrdered, expectedIndex);
    String addSql = buildAddColumnSql(table, colDefLine, afterColumn);
    String relaxedDef = relaxColumnDefinitionForIncremental(colDefLine);
    String fallbackSql = buildAddColumnSql(table, relaxedDef, afterColumn);
    return new ColumnPatchPlan(afterColumn, addSql, fallbackSql);
  }

  private String buildAddColumnSql(String table, String colDefLine, String afterColumn) {
    StringBuilder sql = new StringBuilder("ALTER TABLE `")
      .append(table)
      .append("` ADD COLUMN ")
      .append(colDefLine);
    if (StringUtils.hasText(afterColumn)) {
      sql.append(" AFTER `").append(afterColumn).append("`");
    } else {
      sql.append(" FIRST");
    }
    return sql.toString();
  }

  private String relaxColumnDefinitionForIncremental(String colDefLine) {
    if (!StringUtils.hasText(colDefLine)) {
      return colDefLine;
    }
    String lower = colDefLine.toLowerCase(Locale.ROOT);
    boolean hasNotNull = lower.contains(" not null");
    boolean hasDefault = lower.contains(" default ");
    boolean autoIncrement = lower.contains(" auto_increment");
    boolean generated = lower.contains(" generated ");
    if (hasNotNull && !hasDefault && !autoIncrement && !generated) {
      return colDefLine.replaceFirst("(?i)\\s+NOT\\s+NULL", " NULL");
    }
    return colDefLine;
  }

  private void executeSingleSql(Connection conn, String sql) throws SQLException {
    try (Statement st = conn.createStatement()) {
      st.execute(sql);
    }
  }

  private boolean containsIgnoreCase(List<String> values, String target) {
    return findIgnoreCase(values, target) != null;
  }

  private String findIgnoreCase(List<String> values, String target) {
    if (values == null || values.isEmpty() || !StringUtils.hasText(target)) {
      return null;
    }
    for (String value : values) {
      if (target.equalsIgnoreCase(value)) {
        return value;
      }
    }
    return null;
  }

  private void insertColumnOrder(List<String> currentOrdered, String column, String afterColumn) {
    if (!StringUtils.hasText(column) || containsIgnoreCase(currentOrdered, column)) {
      return;
    }
    if (!StringUtils.hasText(afterColumn)) {
      currentOrdered.add(0, column);
      return;
    }
    int idx = -1;
    for (int i = 0; i < currentOrdered.size(); i++) {
      if (afterColumn.equalsIgnoreCase(currentOrdered.get(i))) {
        idx = i;
        break;
      }
    }
    if (idx < 0 || idx >= currentOrdered.size() - 1) {
      currentOrdered.add(column);
    } else {
      currentOrdered.add(idx + 1, column);
    }
  }

  private void repositionColumnOrder(List<String> currentOrdered, String column, String afterColumn) {
    if (!StringUtils.hasText(column) || currentOrdered == null) {
      return;
    }
    for (int i = currentOrdered.size() - 1; i >= 0; i--) {
      if (column.equalsIgnoreCase(currentOrdered.get(i))) {
        currentOrdered.remove(i);
      }
    }
    insertColumnOrder(currentOrdered, column, afterColumn);
  }

  private List<Map<String, Object>> detectOrderDrift(List<String> currentOrdered, List<String> expectedDefs) {
    if (currentOrdered == null || currentOrdered.isEmpty() || expectedDefs == null || expectedDefs.isEmpty()) {
      return List.of();
    }
    List<String> expectedCols = new ArrayList<>();
    Set<String> expectedSet = new HashSet<>();
    for (String def : expectedDefs) {
      String col = parseColumnName(def);
      if (!StringUtils.hasText(col)) {
        continue;
      }
      expectedCols.add(col);
      expectedSet.add(col.toLowerCase(Locale.ROOT));
    }

    List<String> currentCommon = new ArrayList<>();
    for (String col : currentOrdered) {
      if (expectedSet.contains(col.toLowerCase(Locale.ROOT))) {
        currentCommon.add(col);
      }
    }

    List<String> expectedCommon = new ArrayList<>();
    for (String col : expectedCols) {
      if (containsIgnoreCase(currentCommon, col)) {
        expectedCommon.add(col);
      }
    }

    int len = Math.min(currentCommon.size(), expectedCommon.size());
    List<Map<String, Object>> samples = new ArrayList<>();
    for (int i = 0; i < len; i++) {
      String expected = expectedCommon.get(i);
      String current = currentCommon.get(i);
      if (!expected.equalsIgnoreCase(current)) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("position", i + 1);
        item.put("expected", expected);
        item.put("current", current);
        samples.add(item);
      }
      if (samples.size() >= 12) {
        break;
      }
    }
    return samples;
  }

  private void insertSuperAdminCompat(
    Connection conn,
    String adminUser,
    String adminPass,
    String inviteCode,
    String now
  ) throws SQLException {
    List<InstallColumnMeta> metas = listTableColumnMeta(conn, "qingka_wangke_user");
    if (metas.isEmpty()) {
      throw new SQLException("cannot read qingka_wangke_user columns");
    }

    LinkedHashMap<String, Object> values = new LinkedHashMap<>();
    putIfColumnPresent(values, metas, "uid", 1);
    putIfColumnPresent(values, metas, "uuid", 1);
    putIfColumnPresent(values, metas, "user", adminUser);
    putIfColumnPresent(values, metas, "pass", adminPass);
    putIfColumnPresent(values, metas, "name", "admin");
    putIfColumnPresent(values, metas, "money", java.math.BigDecimal.ZERO);
    putIfColumnPresent(values, metas, "zcz", "0");
    putIfColumnPresent(values, metas, "addprice", new java.math.BigDecimal("1.00"));
    putIfColumnPresent(values, metas, "key", "0");
    putIfColumnPresent(values, metas, "yqm", inviteCode);
    putIfColumnPresent(values, metas, "yqprice", "1.00");
    putIfColumnPresent(values, metas, "addtime", now);
    putIfColumnPresent(values, metas, "endtime", now);
    putIfColumnPresent(values, metas, "ip", "");
    putIfColumnPresent(values, metas, "active", "1");
    putIfColumnPresent(values, metas, "qq", adminUser);
    putIfColumnPresent(values, metas, "wx", "");
    putIfColumnPresent(values, metas, "dd", 0);
    putIfColumnPresent(values, metas, "kuahu", "0");
    putIfColumnPresent(values, metas, "czAuth", "1");
    putIfColumnPresent(values, metas, "email", "");
    putIfColumnPresent(values, metas, "favorite", "");
    putIfColumnPresent(values, metas, "wxpush", "");
    putIfColumnPresent(values, metas, "feishukey", "");

    for (InstallColumnMeta meta : metas) {
      if (values.containsKey(meta.name())) {
        continue;
      }
      if (meta.autoIncrement() || meta.generated() || meta.nullable() || meta.hasDefault()) {
        continue;
      }
      values.put(meta.name(), defaultValueForType(meta, now));
    }

    StringBuilder columns = new StringBuilder();
    StringBuilder placeholders = new StringBuilder();
    List<Object> args = new ArrayList<>();
    for (Map.Entry<String, Object> entry : values.entrySet()) {
      if (columns.length() > 0) {
        columns.append(",");
        placeholders.append(",");
      }
      columns.append("`").append(entry.getKey().replace("`", "``")).append("`");
      placeholders.append("?");
      args.add(entry.getValue());
    }
    String sql = "insert into qingka_wangke_user(" + columns + ") values(" + placeholders + ")";
    try (PreparedStatement ps = conn.prepareStatement(sql)) {
      for (int i = 0; i < args.size(); i++) {
        ps.setObject(i + 1, args.get(i));
      }
      ps.executeUpdate();
    }
  }

  private List<InstallColumnMeta> listTableColumnMeta(Connection conn, String table) {
    List<InstallColumnMeta> out = new ArrayList<>();
    String sql = "SHOW COLUMNS FROM `" + table + "`";
    try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
      while (rs.next()) {
        String name = text(rs.getString("Field"));
        String typeExpr = text(rs.getString("Type")).toLowerCase(Locale.ROOT);
        String dataType = typeExpr;
        int bracket = dataType.indexOf('(');
        if (bracket >= 0) {
          dataType = dataType.substring(0, bracket);
        }
        int space = dataType.indexOf(' ');
        if (space >= 0) {
          dataType = dataType.substring(0, space);
        }
        String nullable = text(rs.getString("Null"));
        String extra = text(rs.getString("Extra")).toLowerCase(Locale.ROOT);
        String defaultValue = rs.getString("Default");
        out.add(
          new InstallColumnMeta(
            name,
            name.toLowerCase(Locale.ROOT),
            dataType,
            "yes".equalsIgnoreCase(nullable),
            defaultValue != null,
            extra.contains("auto_increment"),
            extra.contains("generated")
          )
        );
      }
    } catch (Exception ignore) {
      return List.of();
    }
    return out;
  }

  private void putIfColumnPresent(
    LinkedHashMap<String, Object> target,
    List<InstallColumnMeta> metas,
    String expectName,
    Object value
  ) {
    for (InstallColumnMeta meta : metas) {
      if (meta.name().equalsIgnoreCase(expectName)) {
        target.put(meta.name(), value);
        return;
      }
    }
  }

  private Object defaultValueForType(InstallColumnMeta meta, String now) {
    if ("addtime".equals(meta.lowerName())) {
      return now;
    }
    if ("active".equals(meta.lowerName())) {
      return "1";
    }
    if ("dd".equals(meta.lowerName())) {
      return 0;
    }
    if ("kuahu".equals(meta.lowerName()) || "czauth".equals(meta.lowerName())) {
      return "0";
    }
    if ("key".equals(meta.lowerName())) {
      return "0";
    }
    if ("wxpush".equals(meta.lowerName()) || "favorite".equals(meta.lowerName())) {
      return "";
    }

    return switch (meta.dataType()) {
      case "tinyint", "smallint", "mediumint", "int", "integer", "bigint", "bit" -> 0;
      case "decimal", "numeric", "float", "double", "real" -> java.math.BigDecimal.ZERO;
      case "datetime", "timestamp" -> now;
      case "date" -> now.length() >= 10 ? now.substring(0, 10) : "1970-01-01";
      case "time" -> "00:00:00";
      case "json" -> "{}";
      case "char", "varchar", "text", "tinytext", "mediumtext", "longtext", "enum", "set" -> "";
      default -> "";
    };
  }

  private boolean tableExists(Connection conn, String tableName) {
    String sql = "select count(1) from information_schema.tables where table_schema = database() and table_name = ?";
    try (PreparedStatement ps = conn.prepareStatement(sql)) {
      ps.setString(1, tableName);
      try (ResultSet rs = ps.executeQuery()) {
        if (rs.next()) {
          return rs.getLong(1) > 0;
        }
      }
      return false;
    } catch (Exception ex) {
      return false;
    }
  }

  private long queryCount(Connection conn, String sql) throws SQLException {
    try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
      if (rs.next()) {
        return rs.getLong(1);
      }
      return 0L;
    }
  }

  private String querySingleString(Connection conn, String sql, String fallback) throws SQLException {
    try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
      if (rs.next()) {
        String value = rs.getString(1);
        return StringUtils.hasText(value) ? value : fallback;
      }
      return fallback;
    }
  }

  private String queryConfig(Connection conn, String key, String fallback) {
    String sql = "select `k` from qingka_wangke_config where v = ? limit 1";
    try (PreparedStatement ps = conn.prepareStatement(sql)) {
      ps.setString(1, key);
      try (ResultSet rs = ps.executeQuery()) {
        if (rs.next()) {
          String val = rs.getString(1);
          return StringUtils.hasText(val) ? val : fallback;
        }
      }
    } catch (Exception ignore) {
      // ignore
    }
    return fallback;
  }

  private void executeSqlScript(Connection conn, String sql, String name) {
    String normalized = normalizeSqlText(sql);
    if (!StringUtils.hasText(normalized)) {
      return;
    }
    ByteArrayResource resource = new ByteArrayResource(normalized.getBytes(StandardCharsets.UTF_8), name);
    EncodedResource encoded = new EncodedResource(resource, StandardCharsets.UTF_8);
    ScriptUtils.executeSqlScript(conn, encoded);
  }

  private void applySiteSettings(Connection conn, InstallExecuteReq.SiteConfig site, String mode) throws SQLException {
    if (!tableExists(conn, "qingka_wangke_config")) {
      return;
    }
    upsertConfig(conn, "sitename", site.getSiteName());
    upsertConfig(conn, "version", currentVersion());
    upsertConfig(conn, "install_mode", mode);
    upsertConfig(conn, "install_time", now());
    upsertConfig(conn, "install_lock", "1");
  }

  private void ensureSuperAdmin(Connection conn, InstallExecuteReq.SiteConfig site) throws SQLException {
    if (!tableExists(conn, "qingka_wangke_user")) {
      return;
    }
    if (hasAnySuperAdminUser(conn)) {
      return;
    }
    String adminUser = text(site.getAdminUser());
    String rawAdminPass = site.getAdminPassword() == null ? "" : site.getAdminPassword().trim();
    if (!StringUtils.hasText(rawAdminPass)) {
      throw new RuntimeException("admin password cannot be empty");
    }
    String adminPass = passwordCodec.hash(rawAdminPass);
    String now = now();

    Integer accountUid = findUserUidByAccount(conn, adminUser);
    if (accountUid != null && accountUid > 0) {
      try (PreparedStatement ps = conn.prepareStatement("update qingka_wangke_user set `pass`=?, `name`='admin', active='1', endtime=? where uid=?")) {
        ps.setString(1, adminPass);
        ps.setString(2, now);
        ps.setInt(3, accountUid);
        ps.executeUpdate();
      }
      return;
    }

    int updated;
    try (PreparedStatement ps = conn.prepareStatement("update qingka_wangke_user set `user`=?, `pass`=?, `name`='admin', active='1', endtime=? where uid=1")) {
      ps.setString(1, adminUser);
      ps.setString(2, adminPass);
      ps.setString(3, now);
      updated = ps.executeUpdate();
    }
    if (updated > 0) {
      return;
    }

    String inviteCode = generateInviteCode(conn);
    String sql = "insert into qingka_wangke_user(uid,uuid,`user`,`pass`,`name`,money,zcz,addprice,`key`,yqm,yqprice,addtime,endtime,ip,active,qq,wx,dd,kuahu,czAuth,email,favorite) values(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)";
    try (PreparedStatement ps = conn.prepareStatement(sql)) {
      ps.setInt(1, 1);
      ps.setInt(2, 1);
      ps.setString(3, adminUser);
      ps.setString(4, adminPass);
      ps.setString(5, "admin");
      ps.setBigDecimal(6, java.math.BigDecimal.ZERO);
      ps.setString(7, "0");
      ps.setBigDecimal(8, new java.math.BigDecimal("1.00"));
      ps.setString(9, "0");
      ps.setString(10, inviteCode);
      ps.setString(11, "1.00");
      ps.setString(12, now);
      ps.setString(13, now);
      ps.setString(14, "");
      ps.setString(15, "1");
      ps.setString(16, adminUser);
      ps.setString(17, "");
      ps.setInt(18, 0);
      ps.setString(19, "0");
      ps.setString(20, "1");
      ps.setString(21, "");
      ps.setString(22, "");
      ps.executeUpdate();
    } catch (SQLException ex) {
      insertSuperAdminCompat(conn, adminUser, adminPass, inviteCode, now);
    }
  }

  private String generateInviteCode(Connection conn) {
    for (int i = 0; i < 10; i++) {
      String code = String.valueOf(10000 + (int) (Math.random() * 89999));
      if (!inviteCodeExists(conn, code)) {
        return code;
      }
    }
    return "10000";
  }

  private boolean inviteCodeExists(Connection conn, String code) {
    String sql = "select count(1) from qingka_wangke_user where yqm = ?";
    try (PreparedStatement ps = conn.prepareStatement(sql)) {
      ps.setString(1, code);
      try (ResultSet rs = ps.executeQuery()) {
        if (rs.next()) {
          return rs.getLong(1) > 0;
        }
      }
    } catch (Exception ignore) {
      return false;
    }
    return false;
  }

  private void ensureRoleAndMenuAuth(Connection conn) throws SQLException {
    if (!tableExists(conn, "qingka_wangke_role")) {
      return;
    }
    Integer superRole = ensureRole(conn, "R_SUPER", "Super Admin", "default super admin role");
    ensureRole(conn, "R_ADMIN", "Admin", "default admin role");
    Integer userRole = ensureRole(conn, "R_USER", "User", "default normal user role");
    if (tableExists(conn, "qingka_wangke_user_role") && superRole != null) {
      List<Integer> superAdminUids = listSuperAdminUids(conn);
      if (superAdminUids.isEmpty()) {
        Integer fallbackUid = findAnyUserUid(conn);
        if (fallbackUid != null && fallbackUid > 0) {
          upsertUserRole(conn, fallbackUid, superRole);
        }
      }
    }
    ensureUpdateCenterMenu(conn);
    if (tableExists(conn, "qingka_wangke_role_menu_auth") && tableExists(conn, "qingka_wangke_menus")) {
      List<Integer> allMenuIds = listMenuIds(conn);
      if (superRole != null) {
        grantVisibleBatch(conn, superRole, allMenuIds);
      }
      if (userRole != null) {
        grantUserDefaultVisible(conn, userRole);
      }
    }
  }
  private Integer ensureRole(Connection conn, String key, String name, String desc) throws SQLException {
    if (!tableExists(conn, "qingka_wangke_role")) {
      return null;
    }
    Integer roleId = findRoleIdByKey(conn, key);
    if (roleId != null) {
      return roleId;
    }
    String sql = "insert into qingka_wangke_role(role_key, role_name, description, status, enabled, create_time, update_time, create_by, update_by) values(?,?,?,?,?,now(),now(),'system','system')";
    try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
      ps.setString(1, key);
      ps.setString(2, name);
      ps.setString(3, desc);
      ps.setInt(4, 1);
      ps.setInt(5, 1);
      ps.executeUpdate();
      try (ResultSet rs = ps.getGeneratedKeys()) {
        if (rs.next()) {
          return rs.getInt(1);
        }
      }
    } catch (Exception ignore) {
      // ignore and query again
    }
    return findRoleIdByKey(conn, key);
  }

  private Integer findRoleIdByKey(Connection conn, String roleKey) {
    String sql = "select id from qingka_wangke_role where role_key = ? limit 1";
    try (PreparedStatement ps = conn.prepareStatement(sql)) {
      ps.setString(1, roleKey);
      try (ResultSet rs = ps.executeQuery()) {
        if (rs.next()) {
          return rs.getInt(1);
        }
      }
    } catch (Exception ignore) {
      return null;
    }
    return null;
  }

  private void upsertUserRole(Connection conn, int uid, int roleId) throws SQLException {
    String sql = "insert ignore into qingka_wangke_user_role(uid, role_id, created_at) values(?,?,now())";
    try (PreparedStatement ps = conn.prepareStatement(sql)) {
      ps.setInt(1, uid);
      ps.setInt(2, roleId);
      ps.executeUpdate();
    }
  }

  private boolean hasAnySuperAdminUser(Connection conn) {
    if (
      !tableExists(conn, "qingka_wangke_user")
        || !tableExists(conn, "qingka_wangke_role")
        || !tableExists(conn, "qingka_wangke_user_role")
    ) {
      return false;
    }
    String sql = """
      SELECT COUNT(1)
      FROM qingka_wangke_user_role ur
      JOIN qingka_wangke_role r ON r.id = ur.role_id
      JOIN qingka_wangke_user u ON u.uid = ur.uid
      WHERE r.status = 1
        AND r.enabled = 1
        AND UPPER(TRIM(IFNULL(r.role_key, ''))) IN ('R_SUPER', 'SUPER')
      """;
    try (PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
      if (rs.next()) {
        return rs.getLong(1) > 0;
      }
    } catch (Exception ignore) {
      return false;
    }
    return false;
  }

  private List<Integer> listSuperAdminUids(Connection conn) {
    if (
      !tableExists(conn, "qingka_wangke_user")
        || !tableExists(conn, "qingka_wangke_role")
        || !tableExists(conn, "qingka_wangke_user_role")
    ) {
      return List.of();
    }
    List<Integer> out = new ArrayList<>();
    String sql = """
      SELECT DISTINCT ur.uid
      FROM qingka_wangke_user_role ur
      JOIN qingka_wangke_role r ON r.id = ur.role_id
      JOIN qingka_wangke_user u ON u.uid = ur.uid
      WHERE r.status = 1
        AND r.enabled = 1
        AND UPPER(TRIM(IFNULL(r.role_key, ''))) IN ('R_SUPER', 'SUPER')
      ORDER BY ur.uid ASC
      """;
    try (PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
      while (rs.next()) {
        int uid = rs.getInt(1);
        if (uid > 0) {
          out.add(uid);
        }
      }
    } catch (Exception ignore) {
      return List.of();
    }
    return out;
  }

  private Integer findUserUidByAccount(Connection conn, String account) {
    String user = text(account);
    if (!StringUtils.hasText(user) || !tableExists(conn, "qingka_wangke_user")) {
      return null;
    }
    String sql = "select uid from qingka_wangke_user where `user` = ? limit 1";
    try (PreparedStatement ps = conn.prepareStatement(sql)) {
      ps.setString(1, user);
      try (ResultSet rs = ps.executeQuery()) {
        if (rs.next()) {
          int uid = rs.getInt(1);
          return uid > 0 ? uid : null;
        }
      }
    } catch (Exception ignore) {
      return null;
    }
    return null;
  }

  private Integer findAnyUserUid(Connection conn) {
    if (!tableExists(conn, "qingka_wangke_user")) {
      return null;
    }
    String sql = "select uid from qingka_wangke_user where uid > 0 order by uid asc limit 1";
    try (PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
      if (rs.next()) {
        int uid = rs.getInt(1);
        return uid > 0 ? uid : null;
      }
    } catch (Exception ignore) {
      return null;
    }
    return null;
  }

  private List<Integer> listMenuIds(Connection conn) {
    List<Integer> ids = new ArrayList<>();
    String sql = "select id from qingka_wangke_menus where status = 1";
    try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
      while (rs.next()) {
        ids.add(rs.getInt(1));
      }
    } catch (Exception ignore) {
      return List.of();
    }
    return ids;
  }

  private void grantVisibleBatch(Connection conn, int roleId, List<Integer> menuIds) throws SQLException {
    for (Integer menuId : menuIds) {
      if (menuId == null || menuId <= 0) {
        continue;
      }
      grantVisible(conn, roleId, menuId);
    }
  }

  private void grantVisible(Connection conn, int roleId, int menuId) throws SQLException {
    String sql = "insert ignore into qingka_wangke_role_menu_auth(role_id, menu_id, grant_type, auth_mark, grant_value, status, created_at, updated_at) values(?,?,?,?,?,?,now(),now())";
    try (PreparedStatement ps = conn.prepareStatement(sql)) {
      ps.setInt(1, roleId);
      ps.setInt(2, menuId);
      ps.setString(3, "menu");
      ps.setString(4, "visible");
      ps.setString(5, "1");
      ps.setInt(6, 1);
      ps.executeUpdate();
    }
  }

  private void grantUserDefaultVisible(Connection conn, int userRoleId) throws SQLException {
    List<MenuNode> menus = readMenuTree(conn);
    if (menus.isEmpty()) {
      return;
    }
    Set<Integer> xtglRoots = new HashSet<>();
    for (MenuNode node : menus) {
      if ("/xtgl".equals(node.path()) || "Xtgl".equals(node.authCode())) {
        xtglRoots.add(node.id());
      }
    }
    Set<Integer> exclude = new HashSet<>();
    if (!xtglRoots.isEmpty()) {
      Map<Integer, List<Integer>> children = new HashMap<>();
      for (MenuNode node : menus) {
        children.computeIfAbsent(node.pid(), k -> new ArrayList<>()).add(node.id());
      }
      ArrayDeque<Integer> deque = new ArrayDeque<>(xtglRoots);
      while (!deque.isEmpty()) {
        Integer id = deque.removeFirst();
        if (id == null || !exclude.add(id)) {
          continue;
        }
        deque.addAll(children.getOrDefault(id, List.of()));
      }
    }
    for (MenuNode node : menus) {
      if (node.status() != 1 || exclude.contains(node.id())) {
        continue;
      }
      grantVisible(conn, userRoleId, node.id());
    }
  }

  private List<MenuNode> readMenuTree(Connection conn) {
    String sql = "select id, pid, status, path, ifnull(auth_code,'') as auth_code from qingka_wangke_menus";
    List<MenuNode> list = new ArrayList<>();
    try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
      while (rs.next()) {
        list.add(new MenuNode(rs.getInt("id"), rs.getInt("pid"), rs.getInt("status"), text(rs.getString("path")), text(rs.getString("auth_code"))));
      }
    } catch (Exception ignore) {
      return List.of();
    }
    return list;
  }

  private Integer ensureUpdateCenterMenu(Connection conn) throws SQLException {
    if (!tableExists(conn, "qingka_wangke_menus")) {
      return null;
    }
    Integer existing = findMenuIdByPath(conn, "/xtgl/xtxx/update-center");
    if (existing != null) {
      return existing;
    }
    Integer xtglId = findRootXtglId(conn);
    if (xtglId == null) {
      xtglId = insertMenu(conn, 0, "System Management", "catalog", "/xtgl", "/index/index", "Xtgl", 99, "{\"title\":\"System Management\",\"icon\":\"ri:settings-3-line\",\"keepAlive\":false}");
    }
    Integer xtxxId = findMenuChild(conn, xtglId, "xtxx");
    if (xtxxId == null) {
      xtxxId = insertMenu(conn, xtglId, "System Info", "catalog", "xtxx", "/index/index", "Xtxx", 90, "{\"title\":\"System Info\",\"icon\":\"ri:server-line\",\"keepAlive\":false}");
    }
    Integer updateCenter = findMenuChildByFullPath(conn, xtxxId, "update-center", "/xtgl/xtxx/update-center");
    if (updateCenter != null) {
      return updateCenter;
    }
    return insertMenu(conn, xtxxId, "Update Center", "menu", "update-center", "/xtgl/xtxx/update-center/index", "UpdateCenter", 91, "{\"title\":\"Update Center\",\"icon\":\"ri:refresh-line\",\"keepAlive\":false,\"showTextBadge\":\"NEW\"}");
  }

  private Integer findRootXtglId(Connection conn) {
    String sql = "select id from qingka_wangke_menus where pid = 0 and (path = '/xtgl' or auth_code = 'Xtgl') order by id asc limit 1";
    try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
      if (rs.next()) {
        return rs.getInt(1);
      }
    } catch (Exception ignore) {
      return null;
    }
    return null;
  }

  private Integer findMenuIdByPath(Connection conn, String fullPath) {
    String sql = "select id from qingka_wangke_menus where path = ? order by id asc limit 1";
    try (PreparedStatement ps = conn.prepareStatement(sql)) {
      ps.setString(1, fullPath);
      try (ResultSet rs = ps.executeQuery()) {
        if (rs.next()) {
          return rs.getInt(1);
        }
      }
    } catch (Exception ignore) {
      return null;
    }
    return null;
  }

  private Integer findMenuChild(Connection conn, int pid, String path) {
    String sql = "select id from qingka_wangke_menus where pid = ? and path = ? limit 1";
    try (PreparedStatement ps = conn.prepareStatement(sql)) {
      ps.setInt(1, pid);
      ps.setString(2, path);
      try (ResultSet rs = ps.executeQuery()) {
        if (rs.next()) {
          return rs.getInt(1);
        }
      }
    } catch (Exception ignore) {
      return null;
    }
    return null;
  }

  private Integer findMenuChildByFullPath(Connection conn, int pid, String localPath, String fullPath) {
    String sql = "select id from qingka_wangke_menus where pid = ? and (path = ? or path = ?) limit 1";
    try (PreparedStatement ps = conn.prepareStatement(sql)) {
      ps.setInt(1, pid);
      ps.setString(2, localPath);
      ps.setString(3, fullPath);
      try (ResultSet rs = ps.executeQuery()) {
        if (rs.next()) {
          return rs.getInt(1);
        }
      }
    } catch (Exception ignore) {
      return null;
    }
    return null;
  }
  private Integer insertMenu(Connection conn, int pid, String name, String type, String path, String component, String authCode, int sort, String meta) throws SQLException {
    String sql = "insert into qingka_wangke_menus(pid, name, type, path, component, redirect, auth_code, status, sort, meta, permission_mode, created_at, updated_at) values(?,?,?,?,?,null,?,?,?,?,'none',now(),now())";
    try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
      ps.setInt(1, pid);
      ps.setString(2, name);
      ps.setString(3, type);
      ps.setString(4, path);
      ps.setString(5, component);
      ps.setString(6, authCode);
      ps.setInt(7, 1);
      ps.setInt(8, sort);
      ps.setString(9, meta);
      ps.executeUpdate();
      try (ResultSet rs = ps.getGeneratedKeys()) {
        if (rs.next()) {
          return rs.getInt(1);
        }
      }
    }
    return findMenuChild(conn, pid, path);
  }

  private void upsertConfig(Connection conn, String key, String value) throws SQLException {
    String sql = "insert into qingka_wangke_config(v, `k`) values(?, ?) on duplicate key update `k` = values(`k`)";
    try (PreparedStatement ps = conn.prepareStatement(sql)) {
      ps.setString(1, key);
      ps.setString(2, value == null ? "" : value);
      ps.executeUpdate();
    }
  }

  private void persistInstallerConfig(DbConnCfg db, InstallExecuteReq.SiteConfig site, String mode) {
    try {
      Path cfgDir = Paths.get(System.getProperty("user.dir"), "config");
      Files.createDirectories(cfgDir);
      Path cfgFile = cfgDir.resolve("installer-db.properties");
      Properties props = new Properties();
      props.setProperty("db.host", db.host());
      props.setProperty("db.port", String.valueOf(db.port()));
      props.setProperty("db.name", db.dbName());
      props.setProperty("db.user", db.user());
      props.setProperty("db.password", db.password());
      props.setProperty("site.name", text(site.getSiteName()));
      props.setProperty("site.admin", text(site.getAdminUser()));
      props.setProperty("install.mode", mode);
      props.setProperty("install.time", now());
      props.setProperty("app.version", currentVersion());
      try (java.io.OutputStream out = Files.newOutputStream(cfgFile)) {
        props.store(out, "Generated by installer API");
      }
    } catch (Exception ignore) {
      // ignore: runtime may be read-only in some deployments.
    }
  }

  private String resolveClientIp(HttpServletRequest request) {
    String ip = wangkeLogSvc.resolveClientIp(request);
    if (!StringUtils.hasText(ip)) {
      return "0.0.0.0";
    }
    return ip.trim();
  }

  private String extractInstallToken(HttpServletRequest request) {
    if (request == null) {
      return "";
    }
    String token = request.getHeader(INSTALL_TOKEN_HEADER);
    if (!StringUtils.hasText(token)) {
      token = request.getHeader(INSTALL_TOKEN_HEADER.toLowerCase(Locale.ROOT));
    }
    return text(token);
  }

  private String issueInstallToken(String ip) {
    byte[] bytes = new byte[24];
    installTokenRandom.nextBytes(bytes);
    String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    InstallTokenTicket ticket = new InstallTokenTicket(ip, LocalDateTime.now().plusSeconds(INSTALL_TOKEN_EXPIRE_SECONDS));
    installTokenStore.put(token, ticket);
    return token;
  }

  private void cleanupInstallTokens() {
    LocalDateTime now = LocalDateTime.now();
    installTokenStore.entrySet().removeIf(entry -> now.isAfter(entry.getValue().expireAt()));
  }

  private boolean hasInstallIpWhitelist() {
    return !parseInstallIpWhitelist().isEmpty();
  }

  private boolean isIpWhitelisted(String ip) {
    Set<String> whitelist = parseInstallIpWhitelist();
    if (whitelist.isEmpty()) {
      return false;
    }
    return whitelist.contains(ip);
  }

  private Set<String> parseInstallIpWhitelist() {
    String raw = text(installIpWhitelist);
    if (!StringUtils.hasText(raw)) {
      return Set.of();
    }
    String[] parts = raw.split("[,;\\s]+");
    Set<String> out = new HashSet<>();
    for (String part : parts) {
      String item = text(part);
      if (StringUtils.hasText(item)) {
        out.add(item);
      }
    }
    return out;
  }

  private boolean safeEquals(String a, String b) {
    return text(a).equals(text(b));
  }

  private void auditInstallGuard(String message) {
    try {
      wangkeLogSvc.recordAction(0, "安装安全", message, "0");
    } catch (Exception ignore) {
      // no-op
    }
  }

  private String resolveInstallReason(
    boolean configOk,
    boolean userOk,
    boolean superUserExists,
    boolean installFlag,
    String errorMsg
  ) {
    if (!configOk || !userOk || !superUserExists) {
      return StringUtils.hasText(errorMsg) ? errorMsg : "database not initialized";
    }
    if (!installFlag) {
      return "database ready, install flag missing";
    }
    return "";
  }

  private String readClasspathText(String classpath) {
    Resource resource = new ClassPathResource(classpath);
    if (!resource.exists()) {
      throw new RuntimeException("Missing install SQL resource: " + classpath);
    }
    try (InputStream in = resource.getInputStream()) {
      return normalizeSqlText(new String(in.readAllBytes(), StandardCharsets.UTF_8));
    } catch (IOException ex) {
      throw new RuntimeException("Failed to read resource: " + classpath + ", " + safeMsg(ex));
    }
  }

  private String normalizeSqlText(String sql) {
    if (sql == null) {
      return "";
    }
    return sql.replace("\uFEFF", "");
  }

  private String currentVersion() {
    if (StringUtils.hasText(appVersion)) {
      return appVersion.trim();
    }
    return DEFAULT_APP_VERSION;
  }

  private String now() {
    return LocalDateTime.now().format(DT);
  }

  private String text(String value) {
    return value == null ? "" : value.trim();
  }

  private String safeMsg(Throwable ex) {
    if (ex == null || !StringUtils.hasText(ex.getMessage())) {
      return "unknown error";
    }
    String msg = ex.getMessage().replace("\r", " ").replace("\n", " ").trim();
    return msg.length() > 240 ? msg.substring(0, 240) : msg;
  }

  private boolean isWindows() {
    String os = System.getProperty("os.name", "");
    return os.toLowerCase(Locale.ROOT).contains("windows");
  }

  private record InstallTokenTicket(String ip, LocalDateTime expireAt) {}

  private record DbConnCfg(String host, int port, String dbName, String user, String password, String serverJdbcUrl, String dbJdbcUrl) {}

  private record ColumnPatchPlan(String afterColumn, String addSql, String fallbackSql) {}

  private record PatchReport(int patched, int failed, int relaxedPatched, List<String> warnings) {}

  private record IncrementalSyncResult(PatchReport missingPatch, PatchReport alignPatch, int rwPzRows, int configKeys, int menuRows) {}

  private record ConfigSeedItem(String key, String value) {}

  private record MenuSeedDiff(
    int seedRows,
    int dbRows,
    int missingById,
    int changedById,
    int extraById,
    List<Integer> missingIdsSample,
    List<Integer> changedIdsSample,
    List<Integer> extraIdsSample
  ) {}

  private record InstallColumnMeta(
    String name,
    String lowerName,
    String dataType,
    boolean nullable,
    boolean hasDefault,
    boolean autoIncrement,
    boolean generated
  ) {}

  private record MenuNode(int id, int pid, int status, String path, String authCode) {}
}

