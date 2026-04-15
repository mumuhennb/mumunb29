package com.qingka.minimal.xtgl.jcpz.dsrw.service;

import com.qingka.minimal.xtgl.jcpz.dsrw.worker.DsrwHytbWorker;
import com.qingka.minimal.xtgl.jcpz.dsrw.worker.DsrwDktbWorker;
import com.qingka.minimal.xtgl.jcpz.dsrw.worker.DsrwJdtbScWorker;
import com.qingka.minimal.xtgl.jcpz.dsrw.worker.DsrwJdtbXfWorker;
import com.qingka.minimal.xtgl.jcpz.dsrw.worker.DsrwPlbsScWorker;
import com.qingka.minimal.xtgl.jcpz.dsrw.worker.DsrwPlbsXfWorker;
import com.qingka.minimal.xtgl.jcpz.dsrw.worker.DsrwPltbScWorker;
import com.qingka.minimal.xtgl.jcpz.dsrw.worker.DsrwPltbXfWorker;
import com.qingka.minimal.xtgl.jcpz.dsrw.worker.DsrwTjddScWorker;
import com.qingka.minimal.xtgl.jcpz.dsrw.worker.DsrwTjddXfWorker;
import org.springframework.stereotype.Service;

@Service("xtglJcpzDsrwManualRunDispatcher")
public class DsrwManualRunDispatcher {
  private final DsrwTjddScWorker tjddScWorker;
  private final DsrwTjddXfWorker tjddXfWorker;
  private final DsrwJdtbScWorker jdtbScWorker;
  private final DsrwJdtbXfWorker jdtbXfWorker;
  private final DsrwPltbScWorker pltbScWorker;
  private final DsrwPltbXfWorker pltbXfWorker;
  private final DsrwPlbsScWorker plbsScWorker;
  private final DsrwPlbsXfWorker plbsXfWorker;
  private final DsrwHytbWorker hytbWorker;
  private final DsrwDktbWorker dktbWorker;

  public DsrwManualRunDispatcher(
    DsrwTjddScWorker tjddScWorker,
    DsrwTjddXfWorker tjddXfWorker,
    DsrwJdtbScWorker jdtbScWorker,
    DsrwJdtbXfWorker jdtbXfWorker,
    DsrwPltbScWorker pltbScWorker,
    DsrwPltbXfWorker pltbXfWorker,
    DsrwPlbsScWorker plbsScWorker,
    DsrwPlbsXfWorker plbsXfWorker,
    DsrwHytbWorker hytbWorker,
    DsrwDktbWorker dktbWorker
  ) {
    this.tjddScWorker = tjddScWorker;
    this.tjddXfWorker = tjddXfWorker;
    this.jdtbScWorker = jdtbScWorker;
    this.jdtbXfWorker = jdtbXfWorker;
    this.pltbScWorker = pltbScWorker;
    this.pltbXfWorker = pltbXfWorker;
    this.plbsScWorker = plbsScWorker;
    this.plbsXfWorker = plbsXfWorker;
    this.hytbWorker = hytbWorker;
    this.dktbWorker = dktbWorker;
  }

  public boolean dispatch(String rwbm) {
    if (rwbm == null || rwbm.isBlank()) {
      return false;
    }
    return switch (rwbm.trim()) {
      case "tjddbm" -> runTjdd();
      case "jdtbbm" -> runJdtb();
      case "pltbbm" -> runPltb();
      case "plbsbm" -> runPlbs();
      case "hytbbm" -> hytbWorker.runManual();
      case "dktbbm" -> dktbWorker.runManual();
      default -> false;
    };
  }

  private boolean runTjdd() {
    boolean triggered = tjddScWorker.runManual();
    triggered = tjddXfWorker.runManual() || triggered;
    return triggered;
  }

  private boolean runJdtb() {
    boolean triggered = jdtbScWorker.runManual();
    triggered = pltbScWorker.runManual() || triggered;
    triggered = plbsScWorker.runManual() || triggered;
    triggered = jdtbXfWorker.runManual() || triggered;
    triggered = pltbXfWorker.runManual() || triggered;
    triggered = plbsXfWorker.runManual() || triggered;
    return triggered;
  }

  private boolean runPltb() {
    boolean triggered = pltbScWorker.runManual();
    triggered = pltbXfWorker.runManual() || triggered;
    return triggered;
  }

  private boolean runPlbs() {
    boolean triggered = plbsScWorker.runManual();
    triggered = plbsXfWorker.runManual() || triggered;
    return triggered;
  }
}
