# Zalith FPS 1.21.11 (Samsung Galaxy A15 5G - 8GB RAM)

Ban fork rieng cua **Zalith Launcher 2 (`2.9.3`)**, da tinh chinh san cho **Samsung Galaxy A15 5G** (**MediaTek Dimensity 6100+ / ARM Mali-G57 MC2 / 8GB RAM / man 90Hz**), khoa cung **Fabric 1.21.11** va uu tien toi da FPS.

---

## 1. Cac chinh sua da ap dung san trong ma nguon

- **Ten app rieng (`ZalithLauncher/gradle.properties`):**
  - `launcher_name=ZalithFPS12111`
  - `launcher_app_name=Zalith FPS 1.21.11`
  - `launcher_short_name=ZFPS`
  - APK build ra ten: `ZalithFPS12111-Debug-2.9.3-arm64-v8a.apk` (khong xung dot goi voi ban goc).
- **Khoa phien ban Minecraft `1.21.11` (`SelectGameVersionScreen.kt`):**
  - Danh sach tai game chi hien duy nhat **`1.21.11`**.
- **Khoa mod loader Fabric-only (`DownloadGameWithAddonScreen.kt`):**
  - Tu dong chon **Fabric Loader** moi nhat (hien tai `0.20.1` stable) + **Fabric API** moi nhat.
  - An va bo goi mang cho OptiFine, Forge, NeoForge, LegacyFabric, Quilt.
- **Toi uu mac dinh cho Samsung A15 5G (`Renderers.kt`, `RendererSettings.kt`, `GameSettings.kt`, `SettingsInitializer.kt`):**
  - Renderer mac dinh: **`MobileGlues`** (dua len vi tri dau tien + gan mac dinh `acaf8100-bbaf-4d68-b30d-38bf42fcd640`).
  - Do phan giai mac dinh: **`80%`** (toi uu man 1080x2340 tren GPU Mali-G57 MC2).
  - RAM mac dinh cho may 8GB: **`2816 MB`**.
  - Bat san `sustainedPerformance = true` (han che tut FPS do nong may) va `requestMaxRefreshRate = true` (giu 90Hz).
  - JVM Flags **G1GC** mac dinh toi uu cho 8GB RAM / Dimensity 6100+:
    `-XX:+UseG1GC -XX:+ParallelRefProcEnabled -XX:MaxGCPauseMillis=50 -XX:+UnlockExperimentalVMOptions -XX:+DisableExplicitGC -XX:G1NewSizePercent=20 -XX:G1ReservePercent=15 -XX:G1HeapRegionSize=16M -XX:G1HeapWastePercent=5 -XX:G1MixedGCCountTarget=4 -XX:InitiatingHeapOccupancyPercent=20 -XX:SurvivorRatio=32 -XX:+PerfDisableSharedMem`
- **Toi uu GitHub Actions (`.github/workflows/build.yml`):**
  - Chi build **`arm64`** (dung CPU cua A15 5G) de rut ngan thoi gian build khoang 5 lan.
  - Dung san keystore debug co trong repo nen khong can tao keystore rieng.

---

## 2. Modpack FPS da dong goi san (`A15_5G_FPS_PACK/ZalithFPS-1.21.11-A15-5G.mrpack`)

Bao gom **13 mod release** da kiem tra du dependency & SHA-1/SHA-512 cho **Fabric `1.21.11`** (`fabric-loader 0.20.1`):
- `fabric-api` `0.141.7+1.21.11`
- `sodium` `mc1.21.11-0.8.15-fabric`
- `lithium` `mc1.21.11-0.21.4-fabric`
- `ferrite-core` `8.2.0-fabric`
- `immediatelyfast` `1.14.5+1.21.11-fabric`
- `entityculling` `1.12.3`
- `moreculling` `1.6.2`
- `dynamic-fps` `3.11.6`
- `badoptimizations` `3.0.1`
- `krypton` `0.2.10`
- `modmenu` `17.0.1`
- `cloth-config` `21.11.169+fabric` (dependency cua MoreCulling)
- `placeholder-api` `2.8.2+1.21.10` (dependency cua Mod Menu)

Kem san `options.txt` toi uu cho Mali-G57 MC2:
- `renderDistance:6`, `simulationDistance:5`, `graphicsMode:0` (Fast)
- `maxFps:90`, `enableVsync:false`, `ao:false`, `entityShadows:false`
- `biomeBlendRadius:0`, `mipmapLevels:0`, `particles:2` (Minimal), `renderClouds:"false"`

*(Luu y: `modernfix` chua co ban Fabric cho `1.21.11` nen khong dua vao.)*

---

## 3. Huong dan build APK tren GitHub Actions

Vi may tinh hien tai chi con ~7.8 GB trong va chua cai Android SDK/NDK/Git, ban can build APK tren GitHub Actions:

### Buoc 1: Tao OAuth Client ID mien phi de dang nhap Microsoft
1. Vao Microsoft Azure Portal -> **App registrations** -> **New registration**.
2. Dat ten tuy y (vi du `ZalithFPS`), muc **Supported account types** chon **Personal Microsoft accounts only** (`/consumers`).
3. Tao xong -> copy **Application (client) ID**.
4. Vao muc **Authentication** -> bat **Allow public client flows** = **Yes** -> **Save**.

### Buoc 2: Dua thu muc `ZalithFPS12111` len repo GitHub ca nhan
1. Tao 1 repo GitHub **Private** (vi du `zalith-fps-12111`).
2. Push toan bo noi dung thu muc `C:\Users\Administrator\.gemini\antigravity\scratch\ZalithFPS12111` len nhanh `main` (dung **GitHub Desktop** hoac cai **Git**).
   - *(Nho co ca thu muc an `.github/` ben trong.)*

### Buoc 3: Them Secret `OAUTH_CLIENT_ID`
1. Trong repo GitHub -> **Settings** -> **Secrets and variables** -> **Actions** -> **New repository secret**.
2. Name: `OAUTH_CLIENT_ID`
3. Value: dan **Application (client) ID** vua lay o Buoc 1 -> **Add secret**.

### Buoc 4: Chay build & tai APK
1. Vao tab **Actions** -> chon **Build CI** -> **Run workflow** -> bam **Run workflow**.
2. Doi khoang **10-20 phut** de runner build xong `arm64`.
3. Tai artifact **`debug apk (arm64)`** -> giai nen lay file `ZalithFPS12111-Debug-2.9.3-arm64-v8a.apk` -> chep vao Samsung A15 5G va cai.

---

## 4. Thiet lap lan dau tren Samsung Galaxy A15 5G

1. Mo app -> **Tai khoan** -> **Them tai khoan Microsoft** -> dang nhap bang device code.
2. Vao **Tai ve** -> chon **`1.21.11`** -> app da tu chon san **Fabric + Fabric API** -> bam Tai.
   - **Cach nhanh hon:** vao muc **Import Modpack** -> chon file `A15_5G_FPS_PACK/ZalithFPS-1.21.11-A15-5G.mrpack` de tu dong tao ban `1.21.11 Fabric` kem du 13 mod FPS + `options.txt` da toi uu.
3. Kiem tra trong **Cai dat -> Do hoa**:
   - Renderer: **MobileGlues** (neu chua co thu vien ngoai thi tai plugin `MobileGlues_2.0.1.1.apk` tu GitHub `MobileGL-Dev/MobileGlues-release`).
   - Ty le do phan giai: **80%** (muon FPS cao hon nua co the ha xuong **70%–75%**).
   - RAM: **2816 MB** (co the thu **3072 MB** neu tat het app nen).
