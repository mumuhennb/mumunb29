---
id: OPS-P0-BREAKDOWN-001
title: P0 涓婄嚎闃绘柇浠诲姟鎷嗗垎锛堟寜鏂囦欢/妯″潡锛?layer: L4_operations
module: remediation
status: approved
owner: engineering
updated_at: 2026-04-02
tags: [ops, p0, security, assignment]
refs: [../indexes/backlog.md, ../L4_operations/remediation-iterations-plan.md]
---

# P0 涓婄嚎闃绘柇浠诲姟鎷嗗垎锛堟寜鏂囦欢/妯″潡锛?
## 鎬昏

| 浠诲姟 | 鐘舵€?| 璐熻矗浜哄缓璁?| 涓昏妯″潡 |
|---|---|---|---|
| P0-01 瀵嗙爜鍝堝笇杩佺Щ | review | backend-auth | `auth` `grzy` `dlgl` `install` |
| P0-02 楠岃瘉鐮侀噸鏋?| review | backend-auth + frontend-auth | `auth` `login-ui` |
| P0-03 鐧诲綍/楠岃瘉鐮侀檺娴?| review | backend-platform | `auth` `security` |
| P0-04 XSS 淇 | review | frontend-core | `views/components/utils` |
| P0-05 瀹夎娴佺▼鎵撻€氫笌淇濇姢 | review | backend-install | `install` `web-config` |
| P0-06 璁よ瘉璇箟淇锛?01/403锛?| review | backend-platform + frontend-core | `auth-gate` `http-client` |

## 宸茶惤鍦拌寖鍥达紙鏈锛?
### P0-01锛堝瘑鐮佸搱甯岃縼绉?+ 鐧诲綍鑷姩鍗囩骇锛?
- 鍚庣瀵嗙爜鑳藉姏缁勪欢
  - `backend/java/src/main/java/com/qingka/minimal/security/PasswordCodec.java`
- 鐧诲綍鍏煎鏃у瘑鐮佸苟鑷姩杩佺Щ
  - `backend/java/src/main/java/com/qingka/minimal/service/AuthSvc.java`
  - `backend/java/src/main/java/com/qingka/minimal/dao/UserDao.java`
- 鏂板/閲嶇疆瀵嗙爜鍐欏叆缁熶竴鍝堝笇
  - `backend/java/src/main/java/com/qingka/minimal/service/AuthSvc.java`
  - `backend/java/src/main/java/com/qingka/minimal/grzx/grzy/service/impl/GrzySvcImpl.java`
  - `backend/java/src/main/java/com/qingka/minimal/grzx/dlgl/service/impl/DlglSvcImpl.java`
  - `backend/java/src/main/java/com/qingka/minimal/install/service/InstallSvc.java`
- 渚濊禆琛ュ厖
  - `backend/java/pom.xml`

### P0-02锛堥獙璇佺爜閲嶆瀯锛?
- 鍚庣鍙繑鍥?`captchaId + captchaImage`
  - `backend/java/src/main/java/com/qingka/minimal/service/AuthSvc.java`
- 鍓嶇鏀逛负灞曠ず鏈嶅姟绔浘鐗囷紝涓嶅啀渚濊禆 `captchaCode`
  - `src/views/auth/login/index.vue`
  - `src/types/api/api.d.ts`

## 寰呭垎閰嶄换鍔★紙todo锛?
### P0-03 鐧诲綍/楠岃瘉鐮侀檺娴?
- 鐩爣
  - 瀵圭櫥褰曘€侀獙璇佺爜鑾峰彇銆佸繕璁板瘑鐮侀獙璇佺爜鎺ュ彛澧炲姞 `IP + 璐﹀彿` 鍙岀淮搴﹂檺娴併€?- 寤鸿鏂囦欢褰掑睘
  - `backend/java/src/main/java/com/qingka/minimal/controller/AuthCtl.java`
  - `backend/java/src/main/java/com/qingka/minimal/service/AuthSvc.java`
  - `backend/java/src/main/java/com/qingka/minimal/config/WebCfg.java`
  - `backend/java/src/main/java/com/qingka/minimal/security/*`锛堟柊澧為檺娴佺粍浠讹級
- 楠屾敹
  - 瓒呴槇鍊艰繑鍥為檺娴侀敊璇紙寤鸿 HTTP 429锛夛紝骞惰惤瀹夊叏鏃ュ織銆?
### P0-04 XSS 淇

- 鐩爣
  - 娓呯悊楂橀闄?`v-html` 涓?`dangerouslyUseHTMLString`锛屾敼涓虹櫧鍚嶅崟鍑€鍖栨垨绾枃鏈覆鏌撱€?- 寤鸿浼樺厛鏂囦欢
  - `src/views/zxsc/shop/App.vue`
  - `src/views/grzx/tongzhi/TongzhiReadDialog.vue`
  - `src/views/index/index.vue`
  - `src/components/xtgl/sppz/sppz-main.vue`
  - `src/views/grzx/dlgl/index.vue`
  - `src/views/xtgl/sppz/yjdj/index.vue`
- 楠屾敹
  - 甯歌 payload锛堝 `<script>alert(1)</script>`锛変笉鎵ц锛岄〉闈㈠姛鑳戒笉鍥炲綊銆?
### P0-05 瀹夎娴佺▼鎵撻€氫笌淇濇姢

- 鐩爣
  - 鏈畨瑁呮椂鍏佽璁块棶瀹夎鐘舵€佷笌鎵ц鍏ュ彛锛涘畨瑁呭畬鎴愬悗鑷姩鍏抽棴楂樺嵄瀹夎鎺ュ彛銆?- 寤鸿鏂囦欢褰掑睘
  - `backend/java/src/main/java/com/qingka/minimal/config/WebCfg.java`
  - `backend/java/src/main/java/com/qingka/minimal/install/controller/InstallCtl.java`
  - `backend/java/src/main/java/com/qingka/minimal/install/service/InstallSvc.java`
  - `backend/java/src/main/java/com/qingka/minimal/config/AuthGate.java`锛堟寜闇€璞佸厤锛?- 楠屾敹
  - 鏈畨瑁呭彲瀹屾垚瀹夎锛涘凡瀹夎鍚庢墽琛屽畨瑁呮帴鍙ｆ嫆缁濊闂紙鍙€変竴娆℃€т护鐗?IP 鐧藉悕鍗曪級銆?
### P0-06 璁よ瘉璇箟淇锛?01/403锛?
- 鐩爣
  - 鏈巿鏉?鏃犳潈闄愪笉鍐嶈繑鍥?HTTP 200 鍖呰閿欒锛屾敼涓鸿涔夊寲 401/403銆?- 寤鸿鏂囦欢褰掑睘
  - `backend/java/src/main/java/com/qingka/minimal/config/AuthGate.java`
  - `backend/java/src/main/java/com/qingka/minimal/common/Resp.java`锛堝闇€鎵╁睍锛?  - `src/utils/http/index.ts`
  - `src/utils/http/error.ts`
- 楠屾敹
  - 鍓嶇涓庣綉鍏冲彲鐩存帴鍩轰簬 HTTP 鐘舵€佺爜璇嗗埆閴存潈澶辫触骞惰Е鍙戠粺涓€澶勭悊銆?
