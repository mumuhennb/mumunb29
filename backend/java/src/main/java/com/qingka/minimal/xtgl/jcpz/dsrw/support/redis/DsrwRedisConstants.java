package com.qingka.minimal.xtgl.jcpz.dsrw.support.redis;

public final class DsrwRedisConstants {
  private DsrwRedisConstants() {}

  // 同步进度队列（沿用历史 key，避免迁移成本）
  public static final String JDTB_DUILIE_KEY = "oidsjxz";
  public static final String JDTB_QUCHONG_KEY = "oidsjxz:set";
  public static final String JDTB_YANCHI_KEY = "oidsjxz:delay";
  public static final String JDTB_CISHU_KEY = "oidsjxz:retry";
  public static final String JDTB_SIXIN_KEY = "oidsjxz:dead";
  public static final String JDTB_SC_LOCK_KEY = "oidsjxz:producer_lock";

  // 批量同步队列（沿用历史 key）
  public static final String PLTB_DUILIE_KEY = "plztoid";
  public static final String PLTB_QUCHONG_KEY = "plztoid:enqset";
  public static final String PLTB_YANCHI_KEY = "plztoid:delay";
  public static final String PLTB_CISHU_KEY = "plztoid:retry";
  public static final String PLTB_SIXIN_KEY = "plztoid:dead";
  public static final String PLTB_SC_LOCK_KEY = "plztoid:producer_lock";

  // 批量补刷队列（沿用历史 key）
  public static final String PLBS_DUILIE_KEY = "plbsoid";
  public static final String PLBS_QUCHONG_KEY = "plbsoid:enqset";
  public static final String PLBS_YANCHI_KEY = "plbsoid:delay";
  public static final String PLBS_CISHU_KEY = "plbsoid:retry";
  public static final String PLBS_SIXIN_KEY = "plbsoid:dead";
  public static final String PLBS_SC_LOCK_KEY = "plbsoid:producer_lock";

  // 货源同步锁
  public static final String HYTB_SC_LOCK_KEY = "rwzx:hytb:lock";

  // 提交订单队列
  public static final String TJDD_DUILIE_KEY = "rwzx:tjdd:queue";
  public static final String TJDD_QUCHONG_KEY = "rwzx:tjdd:set";
  public static final String TJDD_YANCHI_KEY = "rwzx:tjdd:delay";
  public static final String TJDD_CISHU_KEY = "rwzx:tjdd:retry";
  public static final String TJDD_SIXIN_KEY = "rwzx:tjdd:dead";
  public static final String TJDD_SC_LOCK_KEY = "rwzx:tjdd:producer_lock";

  public static final int QUEUE_MIN_THRESHOLD = 20;
  public static final int QUEUE_TARGET_SIZE = 1000;
  public static final int FETCH_LIMIT_CAP = 2000;

  public static final int PRODUCER_LOCK_TTL_SEC = 55;
  public static final int MAX_RETRY_PER_OID = 5;

  public static final int BASE_DELAY_ERROR = 10;
  public static final int BASE_DELAY_BUSY = 60;
  public static final int MAX_REQUEUE_DELAY = 1800;
  public static final double JITTER_RATIO = 0.20D;
  public static final int DUE_BATCH = 200;
}
